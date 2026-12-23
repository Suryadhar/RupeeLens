package com.rupeelens.tracker.data

import com.rupeelens.tracker.data.db.ExpenseDao
import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.data.db.SyncLogEntity
import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.data.model.ParsedExpense
import com.rupeelens.tracker.data.model.SyncResult
import com.rupeelens.tracker.parser.DateUtils
import com.rupeelens.tracker.parser.ParserHelpers
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(private val dao: ExpenseDao) {

    fun observeAll(): Flow<List<ExpenseEntity>> = dao.observeAll()

    fun observeByMonth(monthKey: String): Flow<List<ExpenseEntity>> = dao.observeByMonth(monthKey)

    fun observeRecentSyncLogs(): Flow<List<SyncLogEntity>> = dao.observeRecentSyncLogs()

    suspend fun getAll(): List<ExpenseEntity> = dao.getAll()

    suspend fun getByMonth(monthKey: String): List<ExpenseEntity> = dao.getByMonth(monthKey)

    suspend fun getRecent(limit: Int): List<ExpenseEntity> = dao.getRecent(limit)

    suspend fun getById(id: Long): ExpenseEntity? = dao.getById(id)

    suspend fun countAll(): Int = dao.countAll()

    suspend fun countDemo(): Int = dao.countDemo()

    suspend fun saveParsed(parsed: ParsedExpense): Boolean {
        val entity = parsed.toEntity()
        return dao.insertIgnore(entity) != -1L
    }

    suspend fun saveParsedBatch(items: List<ParsedExpense>, channel: IngestionChannel, scannedCount: Int): SyncResult {
        if (items.isEmpty()) {
            val result = SyncResult(channel, scannedCount, 0, 0)
            dao.insertSyncLog(result.toLog())
            return result
        }
        val entities = items.map { it.toEntity() }
        val rowIds = dao.insertAllIgnore(entities)
        val imported = rowIds.count { it != -1L }
        val duplicates = rowIds.size - imported
        val result = SyncResult(channel, scannedCount, imported, duplicates)
        dao.insertSyncLog(result.toLog())
        return result
    }

    suspend fun logSyncError(channel: IngestionChannel, error: String) {
        dao.insertSyncLog(
            SyncLogEntity(
                channel = channel.name,
                timestampMillis = System.currentTimeMillis(),
                scannedCount = 0,
                importedCount = 0,
                duplicateCount = 0,
                errorMessage = error
            )
        )
    }

    suspend fun addManualExpense(
        amountPaise: Long,
        merchant: String,
        category: ExpenseCategory,
        source: ExpenseSource,
        timestampMillis: Long,
        notes: String = "",
        isRefundOrCredit: Boolean = false
    ): Long {
        val fp = ParserHelpers.buildFingerprint(
            source = source,
            amountPaise = amountPaise,
            timestampMillis = timestampMillis,
            merchant = merchant,
            referenceId = "MAN${System.nanoTime()}",
            accountLast4 = null
        )
        val entity = ExpenseEntity(
            amountPaise = amountPaise,
            merchant = merchant.trim().ifBlank { "Manual Expense" },
            category = category.name,
            source = source.name,
            channel = IngestionChannel.MANUAL.name,
            timestampMillis = timestampMillis,
            isRefundOrCredit = isRefundOrCredit,
            monthKey = DateUtils.monthKeyFor(timestampMillis),
            notes = notes.trim(),
            sourceFingerprint = fp
        )
        return dao.insertIgnore(entity)
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        val normalized = expense.copy(monthKey = DateUtils.monthKeyFor(expense.timestampMillis))
        dao.update(normalized)
    }

    suspend fun deleteExpense(expense: ExpenseEntity) = dao.delete(expense)

    suspend fun seedDemoData(): Int {
        val demoItems = SampleDataSeeder.buildRealisticDemoExpenses()
        val ids = dao.insertAllIgnore(demoItems)
        return ids.count { it != -1L }
    }

    suspend fun clearDemoData(): Int = dao.deleteDemo()

    suspend fun clearAllData() = dao.deleteAll()

    private fun ParsedExpense.toEntity(): ExpenseEntity = ExpenseEntity(
        amountPaise = amountPaise,
        merchant = merchant,
        category = category.name,
        source = source.name,
        channel = channel.name,
        accountLast4 = accountLast4,
        referenceId = referenceId,
        rawSnippet = rawSnippet,
        timestampMillis = timestampMillis,
        isRefundOrCredit = isRefundOrCredit,
        monthKey = DateUtils.monthKeyFor(timestampMillis),
        notes = "",
        sourceFingerprint = sourceFingerprint
    )

    private fun SyncResult.toLog(): SyncLogEntity = SyncLogEntity(
        channel = channel.name,
        timestampMillis = System.currentTimeMillis(),
        scannedCount = scannedCount,
        importedCount = importedCount,
        duplicateCount = duplicateCount,
        errorMessage = errorMessage
    )
}
