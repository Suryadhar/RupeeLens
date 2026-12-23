package com.rupeelens.tracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.data.model.CategoryTotal
import com.rupeelens.tracker.data.model.DailyTotal
import com.rupeelens.tracker.data.model.ExpenseCategory
import com.rupeelens.tracker.data.model.ExpenseSource
import com.rupeelens.tracker.data.model.MonthlyTotal
import com.rupeelens.tracker.parser.CurrencyFormatter
import com.rupeelens.tracker.parser.DateUtils
import com.rupeelens.tracker.ui.theme.AxisRose
import com.rupeelens.tracker.ui.theme.EmeraldSoft
import com.rupeelens.tracker.ui.theme.IciciOrange
import com.rupeelens.tracker.ui.theme.PhonePePurple
import com.rupeelens.tracker.ui.theme.categoryColor
import com.rupeelens.tracker.ui.theme.sourceColor

fun categoryIcon(category: ExpenseCategory): ImageVector = when (category) {
    ExpenseCategory.FOOD -> Icons.Rounded.Restaurant
    ExpenseCategory.GROCERIES -> Icons.Rounded.LocalGroceryStore
    ExpenseCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    ExpenseCategory.TRAVEL -> Icons.Rounded.DirectionsCar
    ExpenseCategory.BILLS -> Icons.Rounded.Bolt
    ExpenseCategory.ENTERTAINMENT -> Icons.Rounded.Movie
    ExpenseCategory.HEALTH -> Icons.Rounded.LocalHospital
    ExpenseCategory.TRANSFERS -> Icons.Rounded.SwapHoriz
    ExpenseCategory.OTHER -> Icons.AutoMirrored.Rounded.ReceiptLong
}

fun sourceIcon(source: ExpenseSource): ImageVector = when (source) {
    ExpenseSource.ICICI_CARD, ExpenseSource.AXIS_CARD -> Icons.Rounded.CreditCard
    ExpenseSource.PHONEPE_UPI, ExpenseSource.OTHER_UPI -> Icons.Rounded.AccountBalance
    ExpenseSource.MANUAL -> Icons.Rounded.Edit
}

@Composable
fun ExpenseRowCard(
    expense: ExpenseEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val srcColor = sourceColor(expense.sourceEnum)
    val catColor = categoryColor(expense.categoryEnum)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(catColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(expense.categoryEnum),
                    contentDescription = expense.categoryEnum.displayName,
                    tint = catColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.merchant,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(srcColor.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        val badgeText = buildString {
                            append(expense.sourceEnum.shortName)
                            if (!expense.accountLast4.isNullOrBlank()) {
                                append(" · ${expense.accountLast4}")
                            }
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = srcColor
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${DateUtils.formatDateShort(expense.timestampMillis)} · ${expense.channelEnum.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (expense.isRefundOrCredit) {
                        "+${CurrencyFormatter.formatExactPaise(expense.amountPaise)}"
                    } else {
                        CurrencyFormatter.formatExactPaise(expense.amountPaise)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (expense.isRefundOrCredit) EmeraldSoft else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = expense.categoryEnum.displayName.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun DailySpendBarChart(
    data: List<DailyTotal>,
    modifier: Modifier = Modifier,
    height: Dp = 148.dp
) {
    val maxVal = (data.maxOfOrNull { it.totalPaise } ?: 0L).coerceAtLeast(1L)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            if (data.isEmpty()) return@Canvas
            val count = data.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.56f).coerceAtLeast(6.dp.toPx())
            val maxBarHeight = size.height - 6.dp.toPx()

            data.forEachIndexed { index, day ->
                val x = index * slotWidth + (slotWidth - barWidth) / 2f
                // Track
                drawRoundRect(
                    color = trackColor.copy(alpha = 0.55f),
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
                if (day.totalPaise > 0) {
                    val barHeight = ((day.totalPaise.toFloat() / maxVal.toFloat()) * maxBarHeight)
                        .coerceAtLeast(6.dp.toPx())
                    val isToday = index == count - 1
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (isToday) listOf(Color(0xFF6EE7B7), EmeraldSoft)
                            else listOf(EmeraldSoft, Color(0xFF059669))
                        ),
                        topLeft = Offset(x, maxBarHeight - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.forEachIndexed { idx, day ->
                Text(
                    text = if (idx % 2 == 0 || idx == data.lastIndex) day.label else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    categories: List<CategoryTotal>,
    totalPaise: Long,
    modifier: Modifier = Modifier,
    diameter: Dp = 156.dp
) {
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryText = MaterialTheme.colorScheme.onSurface
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(diameter),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(diameter)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                if (totalPaise <= 0L || categories.isEmpty()) {
                    drawArc(
                        color = emptyColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    var start = -90f
                    val gap = if (categories.size > 1) 2.5f else 0f
                    categories.forEach { cat ->
                        val sweep = (cat.totalPaise.toFloat() / totalPaise.toFloat()) * 360f
                        if (sweep > gap) {
                            drawArc(
                                color = categoryColor(cat.category),
                                startAngle = start + gap / 2f,
                                sweepAngle = (sweep - gap).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                        }
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedText
                )
                Text(
                    text = CurrencyFormatter.formatCompact(totalPaise),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = primaryText
                )
            }
        }

        Spacer(Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (categories.isEmpty()) {
                Text(
                    text = "No expenses this month yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedText
                )
            } else {
                categories.take(5).forEach { cat ->
                    val pct = if (totalPaise > 0) ((cat.totalPaise * 100) / totalPaise).toInt() else 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(categoryColor(cat.category))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = cat.category.displayName.substringBefore(" "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${CurrencyFormatter.formatCompact(cat.totalPaise)} ($pct%)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = mutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyComparisonChart(
    months: List<MonthlyTotal>,
    modifier: Modifier = Modifier
) {
    val maxVal = (months.maxOfOrNull { it.totalPaise } ?: 0L).coerceAtLeast(1L)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            months.forEachIndexed { idx, month ->
                val isCurrent = idx == months.lastIndex
                val totalFraction = (month.totalPaise.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val ccFraction = if (month.totalPaise > 0) (month.creditCardPaise.toFloat() / month.totalPaise.toFloat()) else 0f
                val upiFraction = if (month.totalPaise > 0) (month.upiPaise.toFloat() / month.totalPaise.toFloat()) else 0f

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (month.totalPaise > 0) CurrencyFormatter.formatCompact(month.totalPaise) else "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCurrent) EmeraldSoft else labelColor,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height((totalFraction * 112f).dp.coerceAtLeast(4.dp))
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (ccFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((totalFraction * 112f * ccFraction).dp.coerceAtLeast(2.dp))
                                        .background(Brush.verticalGradient(listOf(IciciOrange, AxisRose)))
                                )
                            }
                            if (upiFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((totalFraction * 112f * upiFraction).dp.coerceAtLeast(2.dp))
                                        .background(PhonePePurple)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = month.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isCurrent) MaterialTheme.colorScheme.onSurface else labelColor
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = IciciOrange, label = "Credit Cards (ICICI/Axis)")
            Spacer(Modifier.width(16.dp))
            LegendDot(color = PhonePePurple, label = "UPI (PhonePe)")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
