package com.rupeelens.tracker.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.IngestionChannel

@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["sourceFingerprint"], unique = true),
        Index(value = ["monthKey"]),
        Index(value = ["timestampMillis"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountPaise: Long,
    val merchant: String,
    val category: String,
    val source: String,
    val channel: String,
    val accountLast4: String? = null,
    val referenceId: String? = null,
    val rawSnippet: String = "",
    val timestampMillis: Long,
    val isRefundOrCredit: Boolean = false,
    val monthKey: String,
    val notes: String = "",
    val sourceFingerprint: String
) {
    val sourceEnum: ExpenseSource
        get() = runCatching { ExpenseSource.valueOf(source) }.getOrDefault(ExpenseSource.MANUAL)

    val channelEnum: IngestionChannel
        get() = runCatching { IngestionChannel.valueOf(channel) }.getOrDefault(IngestionChannel.MANUAL)

    val categoryEnum: ExpenseCategory
        get() = runCatching { ExpenseCategory.valueOf(category) }.getOrDefault(ExpenseCategory.OTHER)
}

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channel: String,
    val timestampMillis: Long,
    val scannedCount: Int,
    val importedCount: Int,
    val duplicateCount: Int,
    val errorMessage: String? = null
)
