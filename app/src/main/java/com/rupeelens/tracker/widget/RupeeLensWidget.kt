package com.rupeelens.tracker.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.rupeelens.tracker.MainActivity
import com.rupeelens.tracker.RupeeLensApp
import com.rupeelens.tracker.parser.CurrencyFormatter

private val BgDark = ColorProvider(day = Color(0xFF0F172A), night = Color(0xFF090F1D))
private val SurfacePill = ColorProvider(day = Color(0xFF1E293B), night = Color(0xFF172033))
private val TextPrimary = ColorProvider(day = Color(0xFFF8FAFC), night = Color(0xFFF8FAFC))
private val TextMuted = ColorProvider(day = Color(0xFF94A3B8), night = Color(0xFF94A3B8))
private val Emerald = ColorProvider(day = Color(0xFF34D399), night = Color(0xFF34D399))
private val AmberWarn = ColorProvider(day = Color(0xFFFBBF24), night = Color(0xFFFBBF24))
private val RoseOver = ColorProvider(day = Color(0xFFFB7185), night = Color(0xFFFB7185))
private val IciciColor = ColorProvider(day = Color(0xFFFB923C), night = Color(0xFFFB923C))
private val AxisColor = ColorProvider(day = Color(0xFFF43F5E), night = Color(0xFFF43F5E))
private val PhonePeColor = ColorProvider(day = Color(0xFFA78BFA), night = Color(0xFFA78BFA))

class RupeeLensWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(220.dp, 110.dp),
            DpSize(260.dp, 140.dp),
            DpSize(260.dp, 220.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetUpdater.loadSnapshot(context)
        provideContent {
            val size = LocalSize.current
            val showRecent = size.height >= 200.dp

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val addExpenseIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(WidgetUpdater.EXTRA_OPEN_ADD_EXPENSE, true)
            }

            val ratio = if (snapshot.budgetPaise > 0) {
                (snapshot.monthTotalPaise.toFloat() / snapshot.budgetPaise.toFloat()).coerceIn(0f, 1.5f)
            } else 0f
            val pct = (ratio * 100).toInt()
            val progressColor = when {
                pct >= 100 -> RoseOver
                pct >= 80 -> AmberWarn
                else -> Emerald
            }

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(BgDark)
                    .cornerRadius(22.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity(openAppIntent))
            ) {
                // Header
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RupeeLens · ${snapshot.monthLabel}",
                        style = TextStyle(color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier
                            .background(SurfacePill)
                            .cornerRadius(10.dp)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Today ${CurrencyFormatter.formatCompact(snapshot.todayTotalPaise)}",
                            style = TextStyle(color = Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                // Main Spend + Quick Actions
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = CurrencyFormatter.formatPaise(snapshot.monthTotalPaise),
                            style = TextStyle(color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = "$pct% of ${CurrencyFormatter.formatCompact(snapshot.budgetPaise)} budget",
                            style = TextStyle(color = TextMuted, fontSize = 10.sp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = GlanceModifier
                                .background(SurfacePill)
                                .cornerRadius(12.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .clickable(actionRunCallback<RefreshWidgetAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sync",
                                style = TextStyle(color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Box(
                            modifier = GlanceModifier
                                .background(ColorProvider(Color(0xFF10B981), Color(0xFF10B981)))
                                .cornerRadius(12.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .clickable(actionStartActivity(addExpenseIntent)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+ Add",
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFF052E16), Color(0xFF052E16)),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                LinearProgressIndicator(
                    progress = ratio.coerceIn(0f, 1f),
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp).cornerRadius(3.dp),
                    color = progressColor,
                    backgroundColor = SurfacePill
                )

                Spacer(modifier = GlanceModifier.height(10.dp))

                // 3 Source Pills: ICICI / Axis / PhonePe
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    SourcePill("ICICI", CurrencyFormatter.formatCompact(snapshot.iciciPaise), IciciColor, GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    SourcePill("Axis", CurrencyFormatter.formatCompact(snapshot.axisPaise), AxisColor, GlanceModifier.defaultWeight())
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    SourcePill("PhonePe", CurrencyFormatter.formatCompact(snapshot.upiPaise), PhonePeColor, GlanceModifier.defaultWeight())
                }

                if (showRecent && snapshot.recent.isNotEmpty()) {
                    Spacer(modifier = GlanceModifier.height(10.dp))
                    Text(
                        text = "RECENT",
                        style = TextStyle(color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    snapshot.recent.take(3).forEach { item ->
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.merchant,
                                style = TextStyle(color = TextPrimary, fontSize = 11.sp),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                            Text(
                                text = item.sourceEnum.shortName,
                                style = TextStyle(color = TextMuted, fontSize = 9.sp)
                            )
                            Spacer(modifier = GlanceModifier.width(8.dp))
                            Text(
                                text = CurrencyFormatter.formatPaise(item.amountPaise),
                                style = TextStyle(
                                    color = if (item.isRefundOrCredit) Emerald else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun SourcePill(
        label: String,
        value: String,
        accent: androidx.glance.unit.ColorProvider,
        modifier: GlanceModifier
    ) {
        Column(
            modifier = modifier
                .background(SurfacePill)
                .cornerRadius(10.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = TextStyle(color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(
                text = value,
                style = TextStyle(color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as? RupeeLensApp
        val token = app?.preferences?.getGmailAccessToken()
        if (app != null && !token.isNullOrBlank()) {
            val res = app.gmailClient.syncExpenseEmails(token, app.repository, lookbackDays = 30)
            if (res.errorMessage == null) {
                app.preferences.setLastGmailSyncMillis(System.currentTimeMillis())
            }
        }
        WidgetUpdater.updateAll(context)
    }
}

class RupeeLensWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RupeeLensWidget()
}
