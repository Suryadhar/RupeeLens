package com.rupeelens.tracker.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.updateAll
import com.rupeelens.tracker.RupeeLensApp
import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.parser.DateUtils

data class WidgetSnapshot(
    val monthLabel: String,
    val monthTotalPaise: Long,
    val todayTotalPaise: Long,
    val budgetPaise: Long,
    val iciciPaise: Long,
    val axisPaise: Long,
    val upiPaise: Long,
    val recent: List<ExpenseEntity>,
    val updatedLabel: String
)

object WidgetUpdater {
    const val EXTRA_OPEN_ADD_EXPENSE = "extra_open_add_expense"

    suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        val app = context.applicationContext as RupeeLensApp
        val monthKey = DateUtils.currentMonthKey()
        val monthExpenses = app.repository.getByMonth(monthKey)
        val debits = monthExpenses.filterNot { it.isRefundOrCredit }
        val refunds = monthExpenses.filter { it.isRefundOrCredit }.sumOf { it.amountPaise }
        val monthTotal = (debits.sumOf { it.amountPaise } - refunds).coerceAtLeast(0L)

        val todayStart = DateUtils.startOfTodayMillis()
        val todayTotal = debits.filter { it.timestampMillis >= todayStart }.sumOf { it.amountPaise }

        val icici = debits.filter { it.sourceEnum == ExpenseSource.ICICI_CARD }.sumOf { it.amountPaise }
        val axis = debits.filter { it.sourceEnum == ExpenseSource.AXIS_CARD }.sumOf { it.amountPaise }
        val upi = debits.filter {
            it.sourceEnum == ExpenseSource.PHONEPE_UPI || it.sourceEnum == ExpenseSource.OTHER_UPI
        }.sumOf { it.amountPaise }

        val recent = app.repository.getRecent(4)
        val budget = app.preferences.state.value.monthlyBudgetPaise
        val updated = DateUtils.formatTime(System.currentTimeMillis())

        return WidgetSnapshot(
            monthLabel = DateUtils.formatMonthOnly(monthKey),
            monthTotalPaise = monthTotal,
            todayTotalPaise = todayTotal,
            budgetPaise = budget,
            iciciPaise = icici,
            axisPaise = axis,
            upiPaise = upi,
            recent = recent,
            updatedLabel = updated
        )
    }

    suspend fun updateAll(context: Context) {
        runCatching { RupeeLensWidget().updateAll(context) }
        runCatching { CompactExpenseWidget().updateAll(context) }
    }

    fun requestPinDashboardWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, RupeeLensWidgetReceiver::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }

    fun requestPinCompactWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, CompactExpenseWidgetReceiver::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }
}
