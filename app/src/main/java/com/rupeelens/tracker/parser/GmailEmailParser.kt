package com.rupeelens.tracker.parser

import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.data.model.ParsedExpense

object GmailEmailParser {

    private val EMAIL_MERCHANT_PATTERNS = listOf(
        Regex("""Info\s*:\s*([^.;\n<]+)""", RegexOption.IGNORE_CASE),
        Regex("""Merchant\s*(?:Name)?\s*[:\-]\s*([^.;\n<]+)""", RegexOption.IGNORE_CASE),
        Regex("""Paid\s+to\s*[:\-]?\s*([^.;\n<]+?)(?:\s+on|\s+via|\s+from|\s+using|\s+UTR|\s+Txn|$)""", RegexOption.IGNORE_CASE),
        Regex("""\bat\s+([A-Za-z0-9@._*&/\-\s]+?)(?:\s+on\s+[A-Za-z0-9]|\s+for|\s+has|\s+if\s+not|[.;\n]|$)""", RegexOption.IGNORE_CASE),
        Regex("""\bto\s+([A-Za-z0-9@._&\-\s]+?)(?:\s+on\s+\d|\s+via|\s+from|\s+UPI|\s+Ref|[.;\n]|$)""", RegexOption.IGNORE_CASE)
    )

    fun parse(
        fromHeader: String,
        subject: String,
        rawBody: String,
        receivedMillis: Long
    ): ParsedExpense? {
        val plainBody = if (rawBody.contains("<") && rawBody.contains(">")) {
            ParserHelpers.stripHtml(rawBody)
        } else {
            rawBody
        }
        val combined = "$subject\n$plainBody".replace(Regex("""[ \t]+"""), " ").trim()
        if (combined.length < 20) return null

        val source = detectEmailSource(fromHeader, subject, plainBody) ?: return null

        // Skip statements, payment confirmations, promos, OTPs
        val lowerSubj = subject.lowercase()
        if (lowerSubj.contains("statement") || lowerSubj.contains("e-statement") ||
            lowerSubj.contains("bill alert") || lowerSubj.contains("payment received") ||
            lowerSubj.contains("welcome") || lowerSubj.contains("offer") ||
            lowerSubj.contains("otp") || lowerSubj.contains("reward") ||
            lowerSubj.contains("declined") || lowerSubj.contains("failed")
        ) {
            return null
        }

        if (ParserHelpers.shouldIgnore(combined)) return null

        val amountPaise = ParserHelpers.extractAmountPaise(combined) ?: return null
        val isRefund = ParserHelpers.isRefundOrCredit(combined)
        val accountLast4 = ParserHelpers.extractCardLast4(combined)
        val refId = ParserHelpers.extractReferenceId(combined)
        val timestamp = ParserHelpers.extractTimestampMillis(combined, receivedMillis)
        val vpa = ParserHelpers.extractVpa(combined)

        val rawMerchant = extractMerchant(combined, vpa, source)
        val merchant = MerchantCategorizer.cleanMerchantName(rawMerchant)
        val category = MerchantCategorizer.categorize(
            merchant = merchant,
            rawText = combined,
            isUpiP2P = source == ExpenseSource.PHONEPE_UPI && vpa != null
        )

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
            channel = IngestionChannel.GMAIL,
            accountLast4 = accountLast4,
            referenceId = refId,
            timestampMillis = timestamp,
            isRefundOrCredit = isRefund,
            rawSnippet = "$subject — ${plainBody.replace('\n', ' ')}".take(260),
            sourceFingerprint = fingerprint
        )
    }

    private fun detectEmailSource(from: String, subject: String, body: String): ExpenseSource? {
        val f = from.lowercase()
        val s = subject.lowercase()
        val b = body.lowercase()
        val isCard = s.contains("credit card") || b.contains("credit card") || b.contains("card ending") || b.contains("card no")

        return when {
            f.contains("icicibank") || f.contains("icici") || s.contains("icici bank") || b.contains("icici bank credit card") -> {
                if (isCard) ExpenseSource.ICICI_CARD
                else if (b.contains("upi") || b.contains("phonepe")) {
                    if (b.contains("phonepe")) ExpenseSource.PHONEPE_UPI else ExpenseSource.OTHER_UPI
                } else null
            }
            f.contains("axisbank") || f.contains("axis") || s.contains("axis bank") || b.contains("axis bank credit card") -> {
                if (isCard) ExpenseSource.AXIS_CARD
                else if (b.contains("upi") || b.contains("phonepe")) {
                    if (b.contains("phonepe")) ExpenseSource.PHONEPE_UPI else ExpenseSource.OTHER_UPI
                } else null
            }
            f.contains("phonepe") || s.contains("phonepe") || b.contains("via phonepe") ||
                b.contains("@ybl") || b.contains("@ibl") || b.contains("@axl") -> {
                ExpenseSource.PHONEPE_UPI
            }
            s.contains("upi") || b.contains("upi ref") || b.contains("vpa") || b.contains("upi txn") ||
                f.contains("hdfcbank") || f.contains("sbi.co.in") || f.contains("kotak") -> {
                if (b.contains("phonepe")) ExpenseSource.PHONEPE_UPI
                else if (b.contains("upi") || s.contains("upi") || ParserHelpers.extractVpa(b) != null) ExpenseSource.OTHER_UPI
                else null
            }
            else -> null
        }
    }

    private fun extractMerchant(text: String, vpa: String?, source: ExpenseSource): String {
        for (regex in EMAIL_MERCHANT_PATTERNS) {
            val candidate = ParserHelpers.extractByRegex(text, regex)
            if (!candidate.isNullOrBlank() && candidate.length >= 2) {
                val lower = candidate.lowercase()
                if (!lower.startsWith("your ") && lower != "phonepe" && lower != "upi") {
                    return candidate
                }
            }
        }
        if (!vpa.isNullOrBlank()) return vpa
        return when (source) {
            ExpenseSource.ICICI_CARD -> "ICICI Card Transaction"
            ExpenseSource.AXIS_CARD -> "Axis Card Transaction"
            ExpenseSource.PHONEPE_UPI -> "PhonePe Payment"
            else -> "Bank Transaction"
        }
    }
}
