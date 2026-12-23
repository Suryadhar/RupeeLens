package com.rupeelens.tracker.parser

import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.data.model.ParsedExpense

object SmsExpenseParser {

    private val PHONEPE_SENDER_HINTS = listOf("phonpe", "phonepe", "phnpay", "phexpn")
    private val ICICI_SENDER_HINTS = listOf("icici", "icicib", "icicic")
    private val AXIS_SENDER_HINTS = listOf("axis", "axisbk", "axiscc")

    private val MERCHANT_PATTERNS = listOf(
        // ICICI Credit Card: "Info: AMAZON RETAIL."
        Regex("""Info\s*:\s*([^.;\n]+)""", RegexOption.IGNORE_CASE),
        // ICICI UPI: "; Uber India credited."
        Regex(""";\s*([^.;\n]+?)\s+credited""", RegexOption.IGNORE_CASE),
        // PhonePe: "Paid Rs.450 to SWIGGY via PhonePe"
        Regex("""\bpaid\s+(?:INR|Rs\.?|₹)?\s*[0-9,.]+\s+to\s+([^.\n]+?)(?:\s+via|\s+using|\s+from|\s+on|\s+ref|\s+upi|$)""", RegexOption.IGNORE_CASE),
        // Generic UPI / Bank: "sent Rs.X from ... to VPA/Name on ..."
        Regex("""\bto\s+(?:VPA\s+)?([A-Za-z0-9@._&\-\s]+?)(?:\s+on\s+\d|\s*\(UPI|\s+UPI|\s+via|\s+Ref|\s+from|[.;\n]|$)""", RegexOption.IGNORE_CASE),
        // Axis / ICICI Card: "at BIGBASKET on" / "at FLIPKART."
        Regex("""\bat\s+([A-Za-z0-9@._*&/\-\s]+?)(?:\s+on\s+[A-Za-z0-9]|\s+via|\s+using|\s+Avl|\s+Avail|\s+Not\s+you|\s+If\s+not|[.;\n]|$)""", RegexOption.IGNORE_CASE),
        // "Merchant: Zomato"
        Regex("""Merchant\s*[:\-]\s*([^.;\n]+)""", RegexOption.IGNORE_CASE),
        // "UPI/P2M/123456789/Netflix"
        Regex("""UPI/P2[MA]/\d+/([A-Za-z0-9._\-\s]+?)(?:\s+via|\s+on|/|[.;\n]|$)""", RegexOption.IGNORE_CASE)
    )

    fun parse(
        sender: String,
        body: String,
        receivedMillis: Long,
        channel: IngestionChannel = IngestionChannel.SMS
    ): ParsedExpense? {
        val cleanBody = body.replace(Regex("""\s+"""), " ").trim()
        if (cleanBody.length < 15) return null

        val source = detectSource(sender, cleanBody) ?: return null
        if (ParserHelpers.shouldIgnore(cleanBody)) return null

        val amountPaise = ParserHelpers.extractAmountPaise(cleanBody) ?: return null
        val isRefund = ParserHelpers.isRefundOrCredit(cleanBody)
        val accountLast4 = ParserHelpers.extractCardLast4(cleanBody)
        val refId = ParserHelpers.extractReferenceId(cleanBody)
        val timestamp = ParserHelpers.extractTimestampMillis(cleanBody, receivedMillis)
        val vpa = ParserHelpers.extractVpa(cleanBody)

        val rawMerchant = extractMerchant(cleanBody, vpa, source)
        val merchant = MerchantCategorizer.cleanMerchantName(rawMerchant)
        val isUpiP2P = (source == ExpenseSource.PHONEPE_UPI || source == ExpenseSource.OTHER_UPI) &&
            vpa != null && (vpa.endsWith("@ybl") || vpa.endsWith("@ibl") || vpa.endsWith("@axl") ||
            vpa.endsWith("@okaxis") || vpa.endsWith("@okicici") || vpa.endsWith("@oksbi") ||
            vpa.endsWith("@okhdfcbank"))
        val category = MerchantCategorizer.categorize(merchant, cleanBody, isUpiP2P)

        val fingerprint = ParserHelpers.buildFingerprint(
            source = source,
            amountPaise = amountPaise,
            timestampMillis = timestamp,
            merchant = merchant,
            referenceId = refId,
            accountLast4 = accountLast4
        )

        return ParsedExpense(
            amountPaise = amountPaise,
            merchant = merchant,
            category = category,
            source = source,
            channel = channel,
            accountLast4 = accountLast4,
            referenceId = refId,
            timestampMillis = timestamp,
            isRefundOrCredit = isRefund,
            rawSnippet = cleanBody.take(260),
            sourceFingerprint = fingerprint
        )
    }

    fun detectSource(sender: String, body: String): ExpenseSource? {
        val s = sender.lowercase()
        val b = body.lowercase()

        val mentionsCreditCard = b.contains("credit card") ||
            (b.contains("card") && (b.contains("avl lmt") || b.contains("available limit") || b.contains("limit:") || b.contains("spent on")))
        val mentionsPhonePe = b.contains("phonepe") || b.contains("phone pe") ||
            PHONEPE_SENDER_HINTS.any { s.contains(it) } ||
            b.contains("@ybl") || b.contains("@ibl") || b.contains("@axl")
        val mentionsUpi = b.contains("upi") || ParserHelpers.extractVpa(body) != null
        val mentionsIcici = ICICI_SENDER_HINTS.any { s.contains(it) } || b.contains("icici")
        val mentionsAxis = AXIS_SENDER_HINTS.any { s.contains(it) } || b.contains("axis bank") || b.contains("axis card")

        return when {
            mentionsPhonePe && !mentionsCreditCard -> ExpenseSource.PHONEPE_UPI
            mentionsIcici && mentionsCreditCard -> ExpenseSource.ICICI_CARD
            mentionsAxis && mentionsCreditCard -> ExpenseSource.AXIS_CARD
            mentionsPhonePe -> ExpenseSource.PHONEPE_UPI
            mentionsUpi -> {
                // In India, PhonePe is explicitly requested; route bank UPI SMS with PhonePe handles above,
                // and general UPI alerts under OTHER_UPI so they are still captured seamlessly.
                if (b.contains("phonepe")) ExpenseSource.PHONEPE_UPI else ExpenseSource.OTHER_UPI
            }
            mentionsIcici && (b.contains("spent") || b.contains("used for") || b.contains("card")) -> ExpenseSource.ICICI_CARD
            mentionsAxis && (b.contains("spent") || b.contains("used for") || b.contains("card")) -> ExpenseSource.AXIS_CARD
            else -> null
        }
    }

    private fun extractMerchant(body: String, vpa: String?, source: ExpenseSource): String {
        for (pattern in MERCHANT_PATTERNS) {
            val candidate = ParserHelpers.extractByRegex(body, pattern)
            if (!candidate.isNullOrBlank() && candidate.length >= 2) {
                val lower = candidate.lowercase()
                if (lower != "upi" && lower != "phonepe" && lower != "icici bank" && lower != "axis bank") {
                    return candidate
                }
            }
        }
        if (!vpa.isNullOrBlank()) return vpa
        return when (source) {
            ExpenseSource.PHONEPE_UPI -> "PhonePe Payment"
            ExpenseSource.OTHER_UPI -> "UPI Payment"
            ExpenseSource.ICICI_CARD -> "ICICI Card Spend"
            ExpenseSource.AXIS_CARD -> "Axis Card Spend"
            ExpenseSource.MANUAL -> "Manual Expense"
        }
    }
}
