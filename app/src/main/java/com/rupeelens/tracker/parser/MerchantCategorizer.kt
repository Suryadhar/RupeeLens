package com.rupeelens.tracker.parser

import com.rupeelens.tracker.data.model.ExpenseCategory

object MerchantCategorizer {

    private val rules: List<Pair<ExpenseCategory, List<String>>> = listOf(
        ExpenseCategory.GROCERIES to listOf(
            "blinkit", "zepto", "bigbasket", "bbinstant", "bbdaily", "instamart",
            "dmart", "d-mart", "jiomart", "reliance fresh", "reliance smart",
            "more supermarket", "spencer", "nature's basket", "milkbasket", "country delight",
            "supermarket", "grocer", "kirana", "vegetables", "fruits", "dairy"
        ),
        ExpenseCategory.FOOD to listOf(
            "swiggy", "zomato", "starbucks", "domino", "pizza", "mcdonald", "kfc",
            "burger king", "subway", "haldiram", "chai point", "third wave", "blue tokai",
            "barbeque", "restaurant", "cafe", "bakery", "eats", "dining", "biryani",
            "behrouz", "eatfit", "freshmenu", "box8", "krispy kreme", "dunkin", "chai", "tea"
        ),
        ExpenseCategory.SHOPPING to listOf(
            "amazon", "amzn", "flipkart", "myntra", "ajio", "nykaa", "meesho", "tatacliq",
            "tata cliq", "croma", "reliance digital", "vijay sales", "decathlon", "ikea",
            "zara", "h&m", "uniqlo", "westside", "pantaloons", "shoppers stop", "lenskart",
            "firstcry", "pepperfry", "urban ladder", "apple", "samsung", "retail"
        ),
        ExpenseCategory.TRAVEL to listOf(
            "uber", "ola", "rapido", "namma yatri", "blusmart", "indigo", "air india",
            "vistara", "spicejet", "akasa", "irctc", "makemytrip", "mmt", "goibibo",
            "cleartrip", "yatra", "redbus", "abhibus", "metro", "fastag", "hpcl", "bpcl",
            "iocl", "indian oil", "shell", "petrol", "fuel", "diesel", "parking", "toll",
            "oyo", "airbnb", "booking.com", "expedia"
        ),
        ExpenseCategory.BILLS to listOf(
            "jio", "airtel", "vodafone", "bsnl", "act fibernet", "hathway",
            "broadband", "bescom", "tata power", "adani electricity", "msedcl", "tneb",
            "electricity", "water bill", "piped gas", "indane",
            "hp gas", "bharat gas", "recharge", "postpaid", "prepaid", "dth", "tata play",
            "insurance", "nobroker", "society"
        ),
        ExpenseCategory.ENTERTAINMENT to listOf(
            "bookmyshow", "bms", "netflix", "hotstar", "disney", "prime video", "spotify",
            "youtube", "apple music", "jiocinema", "sonyliv", "zee5", "pvr", "inox",
            "cinepolis", "district", "steam", "playstation", "xbox", "gaming", "movie", "ticket"
        ),
        ExpenseCategory.HEALTH to listOf(
            "apollo", "pharmeasy", "1mg", "tata 1mg", "netmeds", "medplus", "practo",
            "cult.fit", "cultfit", "gym", "hospital", "clinic", "diagnostic", "lal path",
            "thyrocare", "pharmacy", "medical", "chemist", "dental", "doctor"
        )
    )

    private val shortKeywordRules: List<Pair<ExpenseCategory, Regex>> = listOf(
        ExpenseCategory.BILLS to Regex("""\b(cred|rent|vi|lic|mgl|igl|power)\b""", RegexOption.IGNORE_CASE)
    )

    fun categorize(merchant: String, rawText: String = "", isUpiP2P: Boolean = false): ExpenseCategory {
        val m = merchant.lowercase()
        for ((category, keywords) in rules) {
            if (keywords.any { m.contains(it) }) return category
        }
        for ((category, regex) in shortKeywordRules) {
            if (regex.containsMatchIn(m)) return category
        }

        // Only inspect raw body when merchant alone didn't match a known category
        val r = rawText.lowercase()
        for ((category, keywords) in rules) {
            if (keywords.any { r.contains(it) }) return category
        }
        return if (isUpiP2P) ExpenseCategory.TRANSFERS else ExpenseCategory.OTHER
    }

    fun cleanMerchantName(raw: String): String {
        var cleaned = raw
            .replace(Regex("""^(VPA|UPI/P2[MA]/\d+/|UPI/\d+/|POS\s+|ECOM\s+|AT\s+|TO\s+|INFO:\s*)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(ON|VIA|USING|FROM|REF|UTR|UPI|AVL|AVAIL|NOT\s+YOU|IF\s+NOT).*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\(UPI.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+credited\.?$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[.;:,]+$"""), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()

        // Strip trailing VPA handle for readability if preceded by a proper name, else format handle
        if (cleaned.contains("@") && !cleaned.contains(" ")) {
            val userPart = cleaned.substringBefore("@")
                .replace(Regex("""[._-]+"""), " ")
                .trim()
            if (userPart.length >= 3 && !userPart.all { it.isDigit() }) {
                cleaned = userPart
            }
        }

        if (cleaned.length > 40) {
            cleaned = cleaned.take(40).trim()
        }

        if (cleaned.isBlank()) return "Unknown Merchant"

        // Title-case all-caps merchant strings like "AMAZON RETAIL INDIA"
        return if (cleaned == cleaned.uppercase() && cleaned.length > 3) {
            cleaned.lowercase().split(" ").joinToString(" ") { word ->
                if (word.length <= 2) word.uppercase()
                else word.replaceFirstChar { it.titlecase() }
            }
        } else {
            cleaned.replaceFirstChar { it.titlecase() }
        }
    }
}
