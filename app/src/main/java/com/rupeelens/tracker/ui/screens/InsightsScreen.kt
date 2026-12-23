package com.rupeelens.tracker.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.parser.CurrencyFormatter
import com.rupeelens.tracker.parser.DateUtils
import com.rupeelens.tracker.ui.components.MonthlyComparisonChart
import com.rupeelens.tracker.ui.components.categoryIcon
import com.rupeelens.tracker.ui.theme.AxisRose
import com.rupeelens.tracker.ui.theme.IciciOrange
import com.rupeelens.tracker.ui.theme.PhonePePurple
import com.rupeelens.tracker.ui.theme.categoryColor
import com.rupeelens.tracker.ui.viewmodel.DashboardUiState

@Composable
fun InsightsScreen(state: DashboardUiState) {
    val monthDebits = state.monthExpenses.filterNot { it.isRefundOrCredit }
    val creditCardTotal = monthDebits.filter { it.sourceEnum.isCreditCard }.sumOf { it.amountPaise }
    val upiTotal = monthDebits.filter {
        it.sourceEnum == ExpenseSource.PHONEPE_UPI || it.sourceEnum == ExpenseSource.OTHER_UPI
    }.sumOf { it.amountPaise }
    val combined = (creditCardTotal + upiTotal).coerceAtLeast(1L)
    val ccRatio = creditCardTotal.toFloat() / combined.toFloat()
    val upiRatio = upiTotal.toFloat() / combined.toFloat()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Insights",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Spending trends for ${DateUtils.formatMonthDisplay(state.selectedMonthKey)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 6-Month Comparison Chart
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "6-Month Spending Trend",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(14.dp))
                    MonthlyComparisonChart(months = state.monthlyTrend)
                }
            }
        }

        // Credit Cards vs UPI Split
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Credit Cards vs UPI Split",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (creditCardTotal > 0L) {
                            Box(
                                modifier = Modifier
                                    .weight(ccRatio.coerceAtLeast(0.01f))
                                    .height(16.dp)
                                    .background(Brush.horizontalGradient(listOf(IciciOrange, AxisRose)))
                            )
                        }
                        if (upiTotal > 0L) {
                            Box(
                                modifier = Modifier
                                    .weight(upiRatio.coerceAtLeast(0.01f))
                                    .height(16.dp)
                                    .background(PhonePePurple)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "ICICI + Axis Cards",
                                style = MaterialTheme.typography.labelMedium,
                                color = IciciOrange
                            )
                            Text(
                                text = "${CurrencyFormatter.formatExactPaise(creditCardTotal)} (${(ccRatio * 100).toInt()}%)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "PhonePe / UPI",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhonePePurple
                            )
                            Text(
                                text = "${CurrencyFormatter.formatExactPaise(upiTotal)} (${(upiRatio * 100).toInt()}%)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        // Top Merchants
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Top Merchants",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    if (state.topMerchants.isEmpty()) {
                        Text(
                            text = "No merchant data for this month yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxMerchant = state.topMerchants.first().totalPaise.coerceAtLeast(1L)
                        state.topMerchants.forEachIndexed { idx, merchant ->
                            val color = categoryColor(merchant.category)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        categoryIcon(merchant.category),
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${merchant.merchant}",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatExactPaise(merchant.totalPaise),
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (merchant.totalPaise.toFloat() / maxMerchant.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = color,
                                        trackColor = color.copy(alpha = 0.15f),
                                        strokeCap = StrokeCap.Round
                                    )
                                    Text(
                                        text = "${merchant.count} transaction${if (merchant.count == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Breakdown List
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    if (state.categoryTotals.isEmpty()) {
                        Text(
                            text = "No category totals yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val total = state.monthGrossSpendPaise.coerceAtLeast(1L)
                        state.categoryTotals.forEach { cat ->
                            val pct = ((cat.totalPaise * 100) / total).toInt()
                            val color = categoryColor(cat.category)
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${cat.category.displayName} (${cat.count})",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = "${CurrencyFormatter.formatExactPaise(cat.totalPaise)} · $pct%",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { (cat.totalPaise.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = color,
                                    trackColor = color.copy(alpha = 0.14f),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
