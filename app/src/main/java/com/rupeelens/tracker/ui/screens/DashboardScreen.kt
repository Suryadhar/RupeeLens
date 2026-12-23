package com.rupeelens.tracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.parser.CurrencyFormatter
import com.rupeelens.tracker.parser.DateUtils
import com.rupeelens.tracker.ui.components.CategoryDonutChart
import com.rupeelens.tracker.ui.components.DailySpendBarChart
import com.rupeelens.tracker.ui.components.ExpenseRowCard
import com.rupeelens.tracker.ui.components.sourceIcon
import com.rupeelens.tracker.ui.theme.DangerRed
import com.rupeelens.tracker.ui.theme.EmeraldSoft
import com.rupeelens.tracker.ui.theme.WarningAmber
import com.rupeelens.tracker.ui.theme.sourceColor
import com.rupeelens.tracker.ui.viewmodel.DashboardUiState

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    hasSmsPermission: Boolean,
    onShiftMonth: (Long) -> Unit,
    onSyncSms: () -> Unit,
    onSyncGmail: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenTransactionsForSource: (ExpenseSource) -> Unit,
    onOpenAllTransactions: () -> Unit,
    onOpenConnect: () -> Unit,
    onSelectExpense: (ExpenseEntity) -> Unit,
    onLoadSampleData: () -> Unit,
    onPinWidget: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val budget = state.preferences.monthlyBudgetPaise
    val budgetRatio = if (budget > 0) (state.monthNetSpendPaise.toFloat() / budget.toFloat()).coerceIn(0f, 1.5f) else 0f
    val pct = (budgetRatio * 100).toInt()
    val remaining = (budget - state.monthNetSpendPaise).coerceAtLeast(0L)
    val delta = state.monthNetSpendPaise - state.prevMonthSpendPaise
    val progressColor = when {
        pct >= 100 -> DangerRed
        pct >= 80 -> WarningAmber
        else -> EmeraldSoft
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Month Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "RupeeLens",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "ICICI · Axis · PhonePe UPI",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onShiftMonth(-1) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = DateUtils.formatMonthShort(state.selectedMonthKey),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(onClick = { onShiftMonth(1) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                        }
                    }
                }
            }
        }

        // Status banner
        if (state.statusBanner != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.statusBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Hero Monthly Spend Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0F2922), Color(0xFF10203A), Color(0xFF1D1736))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL SPEND · ${DateUtils.formatMonthDisplay(state.selectedMonthKey).uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = Color(0xFF94A3B8)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Today ${CurrencyFormatter.formatExactPaise(state.todaySpendPaise)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = EmeraldSoft
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = CurrencyFormatter.formatExactPaise(state.monthNetSpendPaise),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp),
                        color = Color.White
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Avg ${CurrencyFormatter.formatCompact(state.dailyAveragePaise)}/day",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )
                        if (state.prevMonthSpendPaise > 0) {
                            val sign = if (delta >= 0) "+" else ""
                            Text(
                                text = "$sign${CurrencyFormatter.formatCompact(delta)} vs last mo",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (delta <= 0) EmeraldSoft else Color(0xFFFDA4AF)
                            )
                        }
                        if (state.monthRefundPaise > 0) {
                            Text(
                                text = "Refunds ${CurrencyFormatter.formatCompact(state.monthRefundPaise)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldSoft
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    LinearProgressIndicator(
                        progress = { budgetRatio.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = progressColor,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$pct% of ${CurrencyFormatter.formatPaise(budget)} budget",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFCBD5E1)
                        )
                        Text(
                            text = if (state.monthNetSpendPaise > budget) {
                                "Over by ${CurrencyFormatter.formatPaise(state.monthNetSpendPaise - budget)}"
                            } else {
                                "${CurrencyFormatter.formatPaise(remaining)} left"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (state.monthNetSpendPaise > budget) Color(0xFFFDA4AF) else EmeraldSoft
                        )
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Sms,
                    label = if (state.isSyncingSms) "Scanning..." else "Sync SMS",
                    subtitle = if (hasSmsPermission) "PhonePe & Cards" else "Grant access",
                    busy = state.isSyncingSms,
                    onClick = if (hasSmsPermission) onSyncSms else onOpenConnect,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Mail,
                    label = if (state.isSyncingGmail) "Syncing..." else "Sync Gmail",
                    subtitle = if (state.preferences.gmailConnectedEmail != null) "Connected" else "Setup OAuth",
                    busy = state.isSyncingGmail,
                    onClick = if (state.preferences.gmailConnectedEmail != null) onSyncGmail else onOpenConnect,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Add,
                    label = "Add",
                    subtitle = "Manual",
                    busy = false,
                    onClick = onOpenAddExpense,
                    highlight = true,
                    modifier = Modifier.weight(0.78f)
                )
            }
        }

        // Empty-state onboarding card
        if (state.allExpenses.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Start tracking your expenses",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Scan your SMS inbox for PhonePe UPI & ICICI/Axis alerts, connect Gmail for credit card emails, or load sample data to explore the dashboard and home widget right away.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onSyncSms,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Messages")
                            }
                            OutlinedButton(
                                onClick = onLoadSampleData,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Try Sample Data")
                            }
                        }
                    }
                }
            }
        }

        // Source Breakdown Cards: ICICI / Axis / PhonePe
        item {
            Text(
                text = "By Payment Source",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(ExpenseSource.ICICI_CARD, ExpenseSource.AXIS_CARD, ExpenseSource.PHONEPE_UPI).forEach { src ->
                    val entry = state.sourceTotals.find { it.source == src }
                    val spent = entry?.totalPaise ?: 0L
                    val count = entry?.count ?: 0
                    val target = when (src) {
                        ExpenseSource.ICICI_CARD -> state.preferences.iciciBudgetPaise
                        ExpenseSource.AXIS_CARD -> state.preferences.axisBudgetPaise
                        ExpenseSource.PHONEPE_UPI -> state.preferences.upiBudgetPaise
                        else -> 0L
                    }
                    val color = sourceColor(src)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenTransactionsForSource(src) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = sourceIcon(src),
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = src.shortName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = CurrencyFormatter.formatCompact(spent),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$count txn${if (count == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (target > 0L) {
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (spent.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = color,
                                    trackColor = color.copy(alpha = 0.16f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Spending Chart
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "14-Day Spend Trend",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Daily INR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    DailySpendBarChart(data = state.dailyTotals)
                }
            }
        }

        // Category Donut Chart
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Categories",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(14.dp))
                    CategoryDonutChart(
                        categories = state.categoryTotals,
                        totalPaise = state.monthGrossSpendPaise
                    )
                }
            }
        }

        // Home Screen Widget Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldSoft.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = EmeraldSoft
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Home Screen Widget",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Track ICICI, Axis & PhonePe live without opening the app.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = onPinWidget,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Pin", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recent Transactions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Expenses",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (state.monthExpenses.isNotEmpty()) {
                    TextButton(onClick = onOpenAllTransactions) {
                        Text("See all (${state.monthExpenses.size})")
                    }
                }
            }
        }

        val recentItems = state.monthExpenses.take(6)
        if (recentItems.isEmpty() && state.allExpenses.isNotEmpty()) {
            item {
                Text(
                    text = "No transactions recorded in ${DateUtils.formatMonthDisplay(state.selectedMonthKey)}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(recentItems, key = { it.id }) { expense ->
                ExpenseRowCard(
                    expense = expense,
                    onClick = { onSelectExpense(expense) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    subtitle: String,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val bg = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (highlight) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subFg = if (highlight) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !busy, onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = if (highlight) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = fg
                )
            } else {
                Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
