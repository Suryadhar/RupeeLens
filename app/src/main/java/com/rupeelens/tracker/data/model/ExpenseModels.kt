package com.rupeelens.tracker.data.model

enum class ExpenseSource(
    val displayName: String,
    val shortName: String,
    val isCreditCard: Boolean
) {
    ICICI_CARD("ICICI Credit Card", "ICICI", true),
    AXIS_CARD("Axis Credit Card", "Axis", true),
    PHONEPE_UPI("PhonePe UPI", "PhonePe", false),
    OTHER_UPI("Other UPI", "UPI", false),
    MANUAL("Manual Entry", "Manual", false)
}

enum class IngestionChannel(val displayName: String) {
    SMS("SMS"),
    GMAIL("Gmail"),
    NOTIFICATION("Notification"),
    MANUAL("Manual"),
    DEMO("Sample")
}

enum class ExpenseCategory(val displayName: String) {
    FOOD("Food & Dining"),
    GROCERIES("Groceries"),
    SHOPPING("Shopping"),
    TRAVEL("Transport & Travel"),
    BILLS("Bills & Utilities"),
    ENTERTAINMENT("Entertainment"),
    HEALTH("Health & Pharmacy"),
    TRANSFERS("UPI Transfers"),
    OTHER("Other")
}

data class ParsedExpense(
    val amountPaise: Long,
    val merchant: String,
    val category: ExpenseCategory,
    val source: ExpenseSource,
    val channel: IngestionChannel,
    val accountLast4: String?,
    val referenceId: String?,
    val timestampMillis: Long,
    val isRefundOrCredit: Boolean,
    val rawSnippet: String,
    val sourceFingerprint: String
)

data class SourceTotal(
    val source: ExpenseSource,
    val totalPaise: Long,
    val count: Int
)

data class CategoryTotal(
    val category: ExpenseCategory,
    val totalPaise: Long,
    val count: Int
)

data class DailyTotal(
    val dayEpoch: Long,
    val label: String,
    val totalPaise: Long
)

data class MonthlyTotal(
    val monthKey: String,
    val label: String,
    val totalPaise: Long,
    val creditCardPaise: Long,
    val upiPaise: Long
)

data class MerchantTotal(
    val merchant: String,
    val totalPaise: Long,
    val count: Int,
    val category: ExpenseCategory
)

data class SyncResult(
    val channel: IngestionChannel,
    val scannedCount: Int,
    val importedCount: Int,
    val duplicateCount: Int,
    val errorMessage: String? = null
)
