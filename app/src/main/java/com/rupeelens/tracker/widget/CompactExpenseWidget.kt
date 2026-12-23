package com.rupeelens.tracker.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.rupeelens.tracker.MainActivity
import com.rupeelens.tracker.parser.CurrencyFormatter

class CompactExpenseWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetUpdater.loadSnapshot(context)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val addExpenseIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(WidgetUpdater.EXTRA_OPEN_ADD_EXPENSE, true)
        }
        val ratio = if (snapshot.budgetPaise > 0) {
            (snapshot.monthTotalPaise.toFloat() / snapshot.budgetPaise.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val bg = ColorProvider(Color(0xFF0F172A), Color(0xFF090F1D))
        val pill = ColorProvider(Color(0xFF1E293B), Color(0xFF172033))
        val textWhite = ColorProvider(Color(0xFFF8FAFC), Color(0xFFF8FAFC))
        val textMuted = ColorProvider(Color(0xFF94A3B8), Color(0xFF94A3B8))
        val emerald = ColorProvider(Color(0xFF34D399), Color(0xFF34D399))

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(bg)
                    .cornerRadius(22.dp)
                    .padding(12.dp)
                    .clickable(actionStartActivity(openAppIntent))
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = snapshot.monthLabel,
                        style = TextStyle(color = textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier
                            .background(ColorProvider(Color(0xFF10B981), Color(0xFF10B981)))
                            .cornerRadius(10.dp)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .clickable(actionStartActivity(addExpenseIntent))
                    ) {
                        Text(
                            text = "+",
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF052E16), Color(0xFF052E16)),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                Text(
                    text = CurrencyFormatter.formatCompact(snapshot.monthTotalPaise),
                    style = TextStyle(color = textWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Text(
                    text = "Today ${CurrencyFormatter.formatCompact(snapshot.todayTotalPaise)}",
                    style = TextStyle(color = emerald, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                )

                Spacer(modifier = GlanceModifier.height(6.dp))

                LinearProgressIndicator(
                    progress = ratio,
                    modifier = GlanceModifier.fillMaxWidth().height(5.dp).cornerRadius(3.dp),
                    color = emerald,
                    backgroundColor = pill
                )
            }
        }
    }
}

class CompactExpenseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactExpenseWidget()
}
