package com.rupeelens.tracker.parser

import com.rupeelens.tracker.data.model.ExpenseSource
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale
import java.util.regex.Pattern

internal object ParserHelpers {

    // Matches INR / Rs / Rs. / ₹ followed by Indian or standard formatted numbers (e.g., 1,45,230.50 or 450)
    private val AMOUNT_REGEX = Regex(
        """(?:INR|Rs\.?|₹)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val ALT_AMOUNT_REGEX = Regex(
        """(?:amount|amt|for|of|debited\s+(?:by|for|with)|spent|paid|sent)\s*[:\-]?\s*(?:INR|Rs\.?|₹)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val CARD_LAST4_REGEX = Regex(
        """(?:credit\s+card|debit\s+card|card\s+no\.?|card\s+ending(?:\s+with)?|card|a/c\s*no\.?|acct\.?|account|a/c)\s*[:\-]?\s*(?:xx+|x+|\*+|\.\.\.)?(\d{4})\b""",
        RegexOption.IGNORE_CASE
    )

    private val REF_ID_REGEX = Regex(
        """(?:UPI\s*(?:transaction\s*)?(?:Ref(?:erence)?\s*(?:No\.?|Number)?)|Ref(?:erence)?\s*(?:No\.?|Number)?|UTR(?:\s*(?:No\.?|Number))?|UPI\s*[:/]|TXN\s*(?:ID|No\.?)|Transaction\s*ID)\s*(?:is|[:#\-])?\s*([A-Z0-9]{8,22})""",
        RegexOption.IGNORE_CASE
    )

    private val UPI_P2P_VPA_REGEX = Regex(
        """\b([a-zA-Z0-9._-]{3,})@(ybl|ibl|axl|okaxis|okicici|okhdfcbank|oksbi|paytm|upi|apl|kotak|icici|hdfcbank|sbi|federal|indus)\b""",
        RegexOption.IGNORE_CASE
    )

    private val IGNORE_KEYWORDS = listOf(
        "otp", "one time password", "verification code", "do not share",
        "stmt", "statement is generated", "statement for your", "e-statement",
        "bill is due", "minimum amount due", "min amt due", "total amount due",
        "payment due date", "due on", "pre-approved", "upgrade your",
        "instant loan", "personal loan", "cashback offer", "reward points",
        "failed", "declined", "unsuccessful", "could not be processed",
        "insufficient balance", "incorrect pin", "exceeded limit",
        "mandate created", "autopay request", "collect request", "has requested",
        "request of rs", "pin change", "card blocked", "dispute"
    )

    // Credit card bill payment confirmations should NOT be double-counted as expenses
    private val CC_BILL_PAYMENT_KEYWORDS = listOf(
        "payment received towards your",
        "payment of inr", "payment of rs",
        "received payment for your credit card",
        "thank you for the payment towards",
        "credit card payment received",
        "credited towards your credit card",
        "credited to your icici bank credit card",
        "credited to your axis bank credit card"
    )

    private val REFUND_KEYWORDS = listOf(
        "refund", "reversed", "reversal", "cashback credited", "has been credited",
        "amount credited", "money received", "received rs", "received inr",
        "received ₹", "credited to your a/c", "credited to your acct",
        "credited to a/c"
    )

    private val DEBIT_KEYWORDS = listOf(
        "debited", "spent", "paid", "sent", "used for", "used at",
        "transaction of", "purchase of", "charged", "deducted", "withdrawn", "txn of"
    )

    private val datePatterns = listOf(
        "dd-MM-yy HH:mm:ss",
        "dd-MM-yyyy HH:mm:ss",
        "dd-MMM-yy HH:mm:ss",
        "dd-MMM-yyyy HH:mm:ss",
        "dd/MM/yy HH:mm:ss",
        "dd/MM/yyyy HH:mm:ss",
        "dd-MM-yy",
        "dd-MM-yyyy",
        "dd/MM/yy",
        "dd/MM/yyyy",
        "dd-MMM-yy",
        "dd-MMM-yyyy",
        "dd MMM yy",
        "dd MMM yyyy",
        "MMM dd, yyyy",
        "MMM d, yyyy",
        "yyyy-MM-dd"
    ).map { pattern ->
        DateTimeFormatterBuilder()
            .parseCaseInsensitive()
            .appendPattern(pattern)
            .toFormatter(Locale.ENGLISH)
    }

    private val DATE_EXTRACT_REGEX = Regex(
        """(\b\d{1,2}[-/](?:[A-Za-z]{3}|\d{1,2})[-/]\d{2,4}(?:\s+\d{1,2}:\d{2}(?::\d{2})?)?\b|\b\d{1,2}\s+[A-Za-z]{3}\s+\d{2,4}\b|\b[A-Za-z]{3}\s+\d{1,2},\s*\d{4}\b|\b\d{4}-\d{2}-\d{2}\b)"""
    )

    fun shouldIgnore(text: String): Boolean {
        val lower = text.lowercase()
        if (IGNORE_KEYWORDS.any { lower.contains(it) }) return true
        // Ignore credit card bill payments (already tracked as individual card spends)
        if (CC_BILL_PAYMENT_KEYWORDS.any { lower.contains(it) }) return true
        // Avoid ignoring real spends that also say "credited" (like "; Uber India credited.")
        val hasStrongDebit = lower.contains("debited") || lower.contains("spent") ||
            lower.contains("paid rs") || lower.contains("paid inr") || lower.contains("paid ₹") ||
            lower.contains("sent rs") || lower.contains("sent inr") || lower.contains("sent ₹") ||
            lower.contains("used for a transaction") || lower.contains("transaction of")
        if (!hasStrongDebit && !REFUND_KEYWORDS.any { lower.contains(it) }) {
            return !DEBIT_KEYWORDS.any { lower.contains(it) }
        }
        return false
    }

    fun isRefundOrCredit(text: String): Boolean {
        val lower = text.lowercase()
        // "Acct XX1234 is debited with Rs 320; Uber India credited." is a DEBIT, not a refund!
        if (lower.contains("debited") || lower.contains("spent") || lower.contains("paid ") ||
            lower.contains("sent rs") || lower.contains("sent inr") || lower.contains("sent ₹") ||
            lower.contains("transaction of") || lower.contains("used for a transaction")
        ) {
            return lower.contains("refund") || lower.contains("reversal") || lower.contains("reversed")
        }
        return REFUND_KEYWORDS.any { lower.contains(it) }
    }

    fun extractAmountPaise(text: String): Long? {
        // Avoid picking "Avl Lmt: INR 1,45,000" by checking primary match before "avl" / "limit" / "bal"
        val primaryMatches = AMOUNT_REGEX.findAll(text).toList()
        for (match in primaryMatches) {
            val start = match.range.first
            val prefix = text.substring(maxOf(0, start - 20), start).lowercase()
            if (prefix.contains("avl") || prefix.contains("avail") || prefix.contains("limit") ||
                prefix.contains("lmt") || prefix.contains("bal") || prefix.contains("balance") ||
                prefix.contains("due")
            ) {
                continue
            }
            val paise = CurrencyFormatter.parseRupeesToPaise(match.groupValues[1])
            if (paise != null && paise in 100L..500_000_000L) return paise
        }
        val alt = ALT_AMOUNT_REGEX.find(text)?.groupValues?.get(1) ?: return null
        val paise = CurrencyFormatter.parseRupeesToPaise(alt)
        return if (paise != null && paise in 100L..500_000_000L) paise else null
    }

    fun extractCardLast4(text: String): String? =
        CARD_LAST4_REGEX.find(text)?.groupValues?.get(1)

    fun extractReferenceId(text: String): String? =
        REF_ID_REGEX.find(text)?.groupValues?.get(1)

    fun extractVpa(text: String): String? =
        UPI_P2P_VPA_REGEX.find(text)?.value

    fun extractTimestampMillis(text: String, fallbackMillis: Long): Long {
        val candidates = DATE_EXTRACT_REGEX.findAll(text).map { it.value }.toList()
        for (raw in candidates) {
            val normalized = raw.trim().replace(Regex("""\s+"""), " ")
            for (formatter in datePatterns) {
                val hasTime = normalized.contains(":")
                val parsed = runCatching {
                    if (hasTime) {
                        LocalDateTime.parse(normalized, formatter)
                            .atZone(DateUtils.indiaZone).toInstant().toEpochMilli()
                    } else {
                        val date = LocalDate.parse(normalized, formatter)
                        val fallbackTime = runCatching {
                            DateUtils.localDateFor(fallbackMillis)
                            java.time.Instant.ofEpochMilli(fallbackMillis)
                                .atZone(DateUtils.indiaZone).toLocalTime()
                        }.getOrDefault(LocalTime.NOON)
                        LocalDateTime.of(date, fallbackTime)
                            .atZone(DateUtils.indiaZone).toInstant().toEpochMilli()
                    }
                }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        return fallbackMillis
    }

    fun stripHtml(html: String): String {
        return html
            .replace(Regex("""<style[^>]*>.*?</style>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("""<script[^>]*>.*?</script>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("""<br\s*/?>|</p>|</div>|</tr>|</li>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<[^>]+>"""), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#8377;", "₹")
            .replace("&rs;", "Rs.")
            .replace(Regex("""[ \t]+"""), " ")
            .replace(Regex("""\n{2,}"""), "\n")
            .trim()
    }

    fun buildFingerprint(
        source: ExpenseSource,
        amountPaise: Long,
        timestampMillis: Long,
        merchant: String,
        referenceId: String?,
        accountLast4: String?
    ): String {
        val dateKey = DateUtils.localDateFor(timestampMillis).toString()
        // Use reference ID when available so SMS & Gmail with same ref deduplicate cleanly.
        // Otherwise use source + date + amount + last4 + normalized merchant prefix.
        val canonical = if (!referenceId.isNullOrBlank()) {
            "REF|$dateKey|$amountPaise|${referenceId.uppercase().take(16)}"
        } else {
            val normMerchant = merchant.lowercase().replace(Regex("""[^a-z0-9]"""), "").take(12)
            "TXN|${source.name}|$dateKey|$amountPaise|${accountLast4 ?: "XXXX"}|$normMerchant"
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun extractByRegex(text: String, regex: Regex, group: Int = 1): String? {
        return regex.find(text)?.groupValues?.getOrNull(group)?.trim()?.takeIf { it.isNotBlank() }
    }

    @Suppress("unused")
    fun compileCaseInsensitive(pattern: String): Pattern = Pattern.compile(pattern, Pattern.CASE_INSENSITIVE)
}
