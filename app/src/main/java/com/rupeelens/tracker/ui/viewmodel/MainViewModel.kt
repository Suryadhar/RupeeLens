package com.rupeelens.tracker.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rupeelens.tracker.RupeeLensApp
import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.data.db.SyncLogEntity
import com.rupeelens.tracker.data.export.CsvExporter
import com.rupeelens.tracker.data.export.CsvStatementImporter
import com.rupeelens.tracker.data.model.CategoryTotal
import com.rupeelens.tracker.data.model.DailyTotal
import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.IngestionChannel
import com.rupeelens.tracker.data.model.MerchantTotal
import com.rupeelens.tracker.data.model.MonthlyTotal
import com.rupeelens.tracker.data.model.ParsedExpense
import com.rupeelens.tracker.data.model.SourceTotal
import com.rupeelens.tracker.data.prefs.UserPreferences
import com.rupeelens.tracker.parser.DateUtils
import com.rupeelens.tracker.parser.GmailEmailParser
import com.rupeelens.tracker.parser.SmsExpenseParser
import com.rupeelens.tracker.widget.WidgetUpdater
import com.rupeelens.tracker.worker.ExpenseSyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DashboardUiState(
    val selectedMonthKey: String = DateUtils.currentMonthKey(),
    val allExpenses: List<ExpenseEntity> = emptyList(),
    val monthExpenses: List<ExpenseEntity> = emptyList(),
    val monthNetSpendPaise: Long = 0L,
    val monthGrossSpendPaise: Long = 0L,
    val monthRefundPaise: Long = 0L,
    val prevMonthSpendPaise: Long = 0L,
    val todaySpendPaise: Long = 0L,
    val dailyAveragePaise: Long = 0L,
    val sourceTotals: List<SourceTotal> = emptyList(),
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val dailyTotals: List<DailyTotal> = emptyList(),
    val monthlyTrend: List<MonthlyTotal> = emptyList(),
    val topMerchants: List<MerchantTotal> = emptyList(),
    val demoCount: Int = 0,
    val preferences: UserPreferences = UserPreferences(),
    val syncLogs: List<SyncLogEntity> = emptyList(),
    val isSyncingSms: Boolean = false,
    val isSyncingGmail: Boolean = false,
    val statusBanner: String? = null,
    val searchQuery: String = "",
    val selectedSourceFilter: ExpenseSource? = null,
    val selectedCategoryFilter: ExpenseCategory? = null
)

private data class FilterState(
    val monthKey: String,
    val search: String,
    val source: ExpenseSource?,
    val category: ExpenseCategory?
)

private data class UiMeta(
    val isSyncingSms: Boolean,
    val isSyncingGmail: Boolean,
    val banner: String?
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RupeeLensApp
    private val repository = app.repository
    private val prefsRepo = app.preferences

    private val selectedMonth = MutableStateFlow(DateUtils.currentMonthKey())
    private val searchQuery = MutableStateFlow("")
    private val selectedSource = MutableStateFlow<ExpenseSource?>(null)
    private val selectedCategory = MutableStateFlow<ExpenseCategory?>(null)
    private val isSyncingSms = MutableStateFlow(false)
    private val isSyncingGmail = MutableStateFlow(false)
    private val statusBanner = MutableStateFlow<String?>(null)

    private val filterFlow = combine(selectedMonth, searchQuery, selectedSource, selectedCategory) { m, q, s, c ->
        FilterState(m, q, s, c)
    }
    private val metaFlow = combine(isSyncingSms, isSyncingGmail, statusBanner) { s, g, b ->
        UiMeta(s, g, b)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeAll(),
        prefsRepo.state,
        repository.observeRecentSyncLogs(),
        filterFlow,
        metaFlow
    ) { allExpenses, prefs, logs, filter, meta ->
        buildState(allExpenses, prefs, logs, filter, meta)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    private fun buildState(
        allExpenses: List<ExpenseEntity>,
        prefs: UserPreferences,
        logs: List<SyncLogEntity>,
        filter: FilterState,
        meta: UiMeta
    ): DashboardUiState {
        val monthItems = allExpenses.filter { it.monthKey == filter.monthKey }
        val prevKey = DateUtils.shiftMonth(filter.monthKey, -1)
        val prevItems = allExpenses.filter { it.monthKey == prevKey }

        val monthDebits = monthItems.filterNot { it.isRefundOrCredit }
        val gross = monthDebits.sumOf { it.amountPaise }
        val refunds = monthItems.filter { it.isRefundOrCredit }.sumOf { it.amountPaise }
        val net = (gross - refunds).coerceAtLeast(0L)

        val prevNet = (prevItems.filterNot { it.isRefundOrCredit }.sumOf { it.amountPaise } -
            prevItems.filter { it.isRefundOrCredit }.sumOf { it.amountPaise }).coerceAtLeast(0L)

        val todayStart = DateUtils.startOfTodayMillis()
        val todaySpend = allExpenses
            .filter { !it.isRefundOrCredit && it.timestampMillis >= todayStart }
            .sumOf { it.amountPaise }

        val ym = runCatching { YearMonth.parse(filter.monthKey) }.getOrDefault(YearMonth.now(DateUtils.indiaZone))
        val today = LocalDate.now(DateUtils.indiaZone)
        val elapsedDays = if (ym == YearMonth.from(today)) today.dayOfMonth.coerceAtLeast(1) else ym.lengthOfMonth()
        val dailyAvg = net / elapsedDays

        val sourceTotals = listOf(
            ExpenseSource.ICICI_CARD,
            ExpenseSource.AXIS_CARD,
            ExpenseSource.PHONEPE_UPI,
            ExpenseSource.OTHER_UPI,
            ExpenseSource.MANUAL
        ).map { src ->
            val items = monthDebits.filter { it.sourceEnum == src }
            SourceTotal(src, items.sumOf { it.amountPaise }, items.size)
        }.filter {
            it.source in setOf(ExpenseSource.ICICI_CARD, ExpenseSource.AXIS_CARD, ExpenseSource.PHONEPE_UPI) || it.totalPaise > 0
        }

        val categoryTotals = monthDebits
            .groupBy { it.categoryEnum }
            .map { (cat, list) -> CategoryTotal(cat, list.sumOf { it.amountPaise }, list.size) }
            .sortedByDescending { it.totalPaise }

        // Last 14 days daily trend (anchored to end of selected month or today)
        val anchorDate = if (ym == YearMonth.from(today)) today else ym.atEndOfMonth()
        val shortDayFmt = DateTimeFormatter.ofPattern("d", Locale.US)
        val dailyTotals = (13 downTo 0).map { offset ->
            val day = anchorDate.minusDays(offset.toLong())
            val sum = allExpenses
                .filter { !it.isRefundOrCredit && DateUtils.localDateFor(it.timestampMillis) == day }
                .sumOf { it.amountPaise }
            DailyTotal(day.toEpochDay(), day.format(shortDayFmt), sum)
        }

        // Last 6 months trend
        val monthlyTrend = (5 downTo 0).map { offset ->
            val key = DateUtils.shiftMonth(filter.monthKey, -offset.toLong())
            val items = allExpenses.filter { it.monthKey == key && !it.isRefundOrCredit }
            val cc = items.filter { it.sourceEnum.isCreditCard }.sumOf { it.amountPaise }
            val upi = items.filter {
                it.sourceEnum == ExpenseSource.PHONEPE_UPI || it.sourceEnum == ExpenseSource.OTHER_UPI
            }.sumOf { it.amountPaise }
            MonthlyTotal(key, DateUtils.formatMonthOnly(key), items.sumOf { it.amountPaise }, cc, upi)
        }

        val topMerchants = monthDebits
            .groupBy { it.merchant }
            .map { (merchant, list) ->
                MerchantTotal(
                    merchant = merchant,
                    totalPaise = list.sumOf { it.amountPaise },
                    count = list.size,
                    category = list.first().categoryEnum
                )
            }
            .sortedByDescending { it.totalPaise }
            .take(6)

        return DashboardUiState(
            selectedMonthKey = filter.monthKey,
            allExpenses = allExpenses,
            monthExpenses = monthItems,
            monthNetSpendPaise = net,
            monthGrossSpendPaise = gross,
            monthRefundPaise = refunds,
            prevMonthSpendPaise = prevNet,
            todaySpendPaise = todaySpend,
            dailyAveragePaise = dailyAvg,
            sourceTotals = sourceTotals,
            categoryTotals = categoryTotals,
            dailyTotals = dailyTotals,
            monthlyTrend = monthlyTrend,
            topMerchants = topMerchants,
            demoCount = allExpenses.count { it.channelEnum == IngestionChannel.DEMO },
            preferences = prefs,
            syncLogs = logs,
            isSyncingSms = meta.isSyncingSms,
            isSyncingGmail = meta.isSyncingGmail,
            statusBanner = meta.banner,
            searchQuery = filter.search,
            selectedSourceFilter = filter.source,
            selectedCategoryFilter = filter.category
        )
    }

    fun shiftMonth(delta: Long) {
        selectedMonth.value = DateUtils.shiftMonth(selectedMonth.value, delta)
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setSourceFilter(source: ExpenseSource?) {
        selectedSource.value = if (selectedSource.value == source) null else source
    }

    fun clearSourceFilter(source: ExpenseSource?) {
        selectedSource.value = source
    }

    fun setCategoryFilter(category: ExpenseCategory?) {
        selectedCategory.value = if (selectedCategory.value == category) null else category
    }

    fun dismissBanner() {
        statusBanner.value = null
    }

    fun showMessage(msg: String) {
        statusBanner.value = msg
    }

    fun importCsvStatement(uri: Uri) {
        if (isSyncingSms.value) return
        viewModelScope.launch {
            isSyncingSms.value = true
            statusBanner.value = null
            val res = CsvStatementImporter.importFromUri(app, uri, repository)
            isSyncingSms.value = false
            if (res.errorMessage != null) {
                statusBanner.value = "CSV import: ${res.errorMessage}"
            } else {
                WidgetUpdater.updateAll(app)
                statusBanner.value = if (res.importedCount > 0) {
                    "Imported ${res.importedCount} new expense${if (res.importedCount == 1) "" else "s"} from CSV (${res.duplicateCount} dupes skipped)."
                } else {
                    "CSV scanned (${res.scannedCount} rows, ${res.duplicateCount} already imported)."
                }
            }
        }
    }

    fun importSharedText(rawText: String) {
        val cleaned = rawText.trim()
        if (cleaned.isBlank()) return
        val now = System.currentTimeMillis()
        val parsed = SmsExpenseParser.parse("SHARED", cleaned, now, IngestionChannel.SMS)
            ?: GmailEmailParser.parse("alerts@bank.com", "Shared Alert", cleaned, now)
        if (parsed == null) {
            statusBanner.value = "Could not detect an expense in the shared message — try Paste Alert in Connect."
            return
        }
        viewModelScope.launch {
            val inserted = repository.saveParsed(parsed)
            WidgetUpdater.updateAll(app)
            statusBanner.value = if (inserted) {
                "Added ${parsed.merchant} · ${parsed.source.shortName} from shared message."
            } else {
                "Already imported: ${parsed.merchant}."
            }
        }
    }

    fun onGmailAuthorized(accessToken: String) {
        viewModelScope.launch {
            isSyncingGmail.value = true
            val email = app.gmailClient.fetchEmailAddress(accessToken)
            prefsRepo.saveGmailSession(email, accessToken)
            val res = app.gmailClient.syncExpenseEmails(
                accessToken = accessToken,
                repository = repository,
                lookbackDays = prefsRepo.state.value.smsLookbackDays
            )
            isSyncingGmail.value = false
            if (res.errorMessage != null) {
                statusBanner.value = "Gmail sync error: ${res.errorMessage}"
            } else {
                prefsRepo.setLastGmailSyncMillis(System.currentTimeMillis())
                WidgetUpdater.updateAll(app)
                statusBanner.value = "Gmail synced${email?.let { " ($it)" } ?: ""}: ${res.importedCount} new expenses from ${res.scannedCount} alert emails."
            }
        }
    }

    fun syncGmail() {
        val token = prefsRepo.getGmailAccessToken()
        if (token.isNullOrBlank()) {
            statusBanner.value = "Connect Gmail first in the Connect tab."
            return
        }
        viewModelScope.launch {
            isSyncingGmail.value = true
            val res = app.gmailClient.syncExpenseEmails(
                accessToken = token,
                repository = repository,
                lookbackDays = prefsRepo.state.value.smsLookbackDays
            )
            isSyncingGmail.value = false
            if (res.errorMessage != null) {
                statusBanner.value = res.errorMessage
            } else {
                prefsRepo.setLastGmailSyncMillis(System.currentTimeMillis())
                WidgetUpdater.updateAll(app)
                statusBanner.value = "Gmail sync: ${res.importedCount} imported, ${res.duplicateCount} duplicates skipped."
            }
        }
    }

    fun disconnectGmail() {
        prefsRepo.clearGmailSession()
        statusBanner.value = "Gmail disconnected."
    }

    fun addManualExpense(
        amountPaise: Long,
        merchant: String,
        category: ExpenseCategory,
        source: ExpenseSource,
        timestampMillis: Long,
        notes: String,
        isRefund: Boolean
    ) {
        viewModelScope.launch {
            repository.addManualExpense(amountPaise, merchant, category, source, timestampMillis, notes, isRefund)
            WidgetUpdater.updateAll(app)
            statusBanner.value = "Added ${merchant.ifBlank { "expense" }}."
        }
    }

    fun updateExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.updateExpense(expense)
            WidgetUpdater.updateAll(app)
            statusBanner.value = "Expense updated."
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            WidgetUpdater.updateAll(app)
            statusBanner.value = "Expense deleted."
        }
    }

    fun previewParseAlert(rawText: String, senderOrEmail: String, asEmail: Boolean): ParsedExpense? {
        val now = System.currentTimeMillis()
        return if (asEmail) {
            GmailEmailParser.parse(
                fromHeader = senderOrEmail.ifBlank { "alerts@icicibank.com" },
                subject = "Transaction Alert",
                rawBody = rawText,
                receivedMillis = now
            )
        } else {
            SmsExpenseParser.parse(
                sender = senderOrEmail.ifBlank { "PHONEPE" },
                body = rawText,
                receivedMillis = now,
                channel = IngestionChannel.SMS
            )
        }
    }

    fun importParsedExpense(parsed: ParsedExpense) {
        viewModelScope.launch {
            val inserted = repository.saveParsed(parsed)
            WidgetUpdater.updateAll(app)
            statusBanner.value = if (inserted) {
                "Imported ${parsed.merchant} (${parsed.source.shortName})."
            } else {
                "Duplicate expense skipped."
            }
        }
    }

    fun updateBudgets(monthly: Long, icici: Long, axis: Long, upi: Long) {
        prefsRepo.updateBudgets(monthly, icici, axis, upi)
        viewModelScope.launch { WidgetUpdater.updateAll(app) }
        statusBanner.value = "Budgets updated & home widget refreshed."
    }

    fun setSmsLookbackDays(days: Int) {
        prefsRepo.setSmsLookbackDays(days)
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        prefsRepo.setAutoSyncEnabled(enabled)
        if (enabled) ExpenseSyncWorker.schedule(app) else ExpenseSyncWorker.cancel(app)
    }

    fun loadSampleData() {
        viewModelScope.launch {
            val count = repository.seedDemoData()
            WidgetUpdater.updateAll(app)
            statusBanner.value = "Loaded $count sample transactions across ICICI, Axis & PhonePe."
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            val count = repository.clearDemoData()
            WidgetUpdater.updateAll(app)
            statusBanner.value = "Removed $count sample transactions."
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            WidgetUpdater.updateAll(app)
            statusBanner.value = "All expenses cleared."
        }
    }

    fun exportCsv() {
        val list = uiState.value.allExpenses
        if (list.isEmpty()) {
            statusBanner.value = "No expenses to export yet."
            return
        }
        runCatching {
            CsvExporter.exportAndShare(app, list)
        }.onFailure {
            statusBanner.value = "Export failed: ${it.localizedMessage}"
        }
    }

    fun refreshWidgets() {
        viewModelScope.launch {
            WidgetUpdater.updateAll(app)
            statusBanner.value = "Home screen widget refreshed."
        }
    }
}
