package com.rupeelens.tracker.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rupeelens.tracker.data.gmail.SigningInfoHelper
import com.rupeelens.tracker.data.model.ParsedExpense
import com.rupeelens.tracker.data.notification.UpiNotificationListener
import com.rupeelens.tracker.parser.CurrencyFormatter
import com.rupeelens.tracker.parser.DateUtils
import com.rupeelens.tracker.ui.theme.AxisRose
import com.rupeelens.tracker.ui.theme.DangerRed
import com.rupeelens.tracker.ui.theme.EmeraldSoft
import com.rupeelens.tracker.ui.theme.IciciOrange
import com.rupeelens.tracker.ui.theme.PhonePePurple
import com.rupeelens.tracker.ui.viewmodel.DashboardUiState

@Composable
fun ConnectSettingsScreen(
    state: DashboardUiState,
    hasSmsPermission: Boolean,
    onRequestSmsPermission: () -> Unit,
    onSyncSms: () -> Unit,
    onConnectGmail: () -> Unit,
    onSyncGmail: () -> Unit,
    onDisconnectGmail: () -> Unit,
    onUpdateBudgets: (Long, Long, Long, Long) -> Unit,
    onSetLookbackDays: (Int) -> Unit,
    onSetAutoSync: (Boolean) -> Unit,
    onPinDashboardWidget: () -> Unit,
    onPinCompactWidget: () -> Unit,
    onRefreshWidgets: () -> Unit,
    onPreviewParse: (String, String, Boolean) -> ParsedExpense?,
    onImportParsed: (ParsedExpense) -> Unit,
    onExportCsv: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val notifEnabled = remember(state.syncLogs.size) { UpiNotificationListener.isEnabled(context) }
    val sha1 = remember { SigningInfoHelper.getSha1Fingerprint(context) }

    var monthlyText by remember(state.preferences.monthlyBudgetPaise) {
        mutableStateOf((state.preferences.monthlyBudgetPaise / 100L).toString())
    }
    var iciciText by remember(state.preferences.iciciBudgetPaise) {
        mutableStateOf((state.preferences.iciciBudgetPaise / 100L).toString())
    }
    var axisText by remember(state.preferences.axisBudgetPaise) {
        mutableStateOf((state.preferences.axisBudgetPaise / 100L).toString())
    }
    var upiText by remember(state.preferences.upiBudgetPaise) {
        mutableStateOf((state.preferences.upiBudgetPaise / 100L).toString())
    }

    var testText by remember { mutableStateOf("") }
    var testSender by remember { mutableStateOf("PHONEPE") }
    var testAsEmail by remember { mutableStateOf(false) }
    var previewResult by remember { mutableStateOf<ParsedExpense?>(null) }
    var previewFailed by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Connect & Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Manage SMS, PhonePe, Gmail OAuth, widgets & budgets",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. SMS Inbox & Live Receiver
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusIcon(Icons.Rounded.Sms, PhonePePurple)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SMS Messages (PhonePe & Banks)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (hasSmsPermission) {
                                    if (state.preferences.lastSmsSyncMillis > 0) {
                                        "Active · Last synced ${DateUtils.formatDateTime(state.preferences.lastSmsSyncMillis)}"
                                    } else "Permission granted · Ready to scan"
                                } else "Permission needed to read PhonePe/UPI & card SMS",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hasSmsPermission) EmeraldSoft else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Lookback window:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 90, 180).forEach { days ->
                            FilterChip(
                                selected = state.preferences.smsLookbackDays == days,
                                onClick = { onSetLookbackDays(days) },
                                label = { Text("${days}d") }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!hasSmsPermission) {
                            Button(onClick = onRequestSmsPermission, modifier = Modifier.weight(1f)) {
                                Text("Grant SMS Access")
                            }
                        } else {
                            Button(
                                onClick = onSyncSms,
                                enabled = !state.isSyncingSms,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (state.isSyncingSms) "Scanning..." else "Scan SMS Inbox")
                            }
                        }
                    }
                }
            }
        }

        // 2. Gmail API Access (ICICI & Axis Credit Cards)
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusIcon(Icons.Rounded.Mail, IciciOrange)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gmail Credit Card Alerts", style = MaterialTheme.typography.titleMedium)
                            val gmailStatus = state.preferences.gmailConnectedEmail
                            Text(
                                text = if (gmailStatus != null) "Connected: $gmailStatus"
                                else "Reads ICICI Bank & Axis Bank card emails (read-only)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (gmailStatus != null) EmeraldSoft else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.preferences.gmailConnectedEmail == null) {
                            Button(onClick = onConnectGmail, modifier = Modifier.weight(1f)) {
                                Text("Connect Gmail")
                            }
                        } else {
                            Button(
                                onClick = onSyncGmail,
                                enabled = !state.isSyncingGmail,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (state.isSyncingGmail) "Syncing..." else "Sync Emails")
                            }
                            OutlinedButton(onClick = onDisconnectGmail) {
                                Text("Disconnect")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "One-time Google OAuth setup",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "In Google Cloud Console → Enable Gmail API → Create an Android OAuth Client ID using this package & SHA-1:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            CopyableLine("Package", context.packageName, context, onShowMessage)
                            CopyableLine("SHA-1", sha1, context, onShowMessage)
                        }
                    }
                }
            }
        }

        // 3. Optional PhonePe Notification Listener
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusIcon(Icons.Rounded.NotificationsActive, AxisRose)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live PhonePe Notifications", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (notifEnabled) "Enabled for PhonePe, iMobile & Axis Mobile"
                                else "Optional: capture PhonePe UPI alerts that don't send SMS",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (notifEnabled) EmeraldSoft else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (notifEnabled) "Manage Notification Access" else "Enable Notification Access")
                    }
                }
            }
        }

        // 4. Home Screen Widgets
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusIcon(Icons.Rounded.Widgets, EmeraldSoft)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Home Screen Widgets", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Pin directly, or long-press your home screen → Widgets → RupeeLens.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onPinDashboardWidget, modifier = Modifier.weight(1f)) {
                            Text("Pin 4×2 Widget")
                        }
                        OutlinedButton(onClick = onPinCompactWidget, modifier = Modifier.weight(1f)) {
                            Text("Pin 2×2 Widget")
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-sync every 4 hours", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.preferences.autoSyncEnabled,
                            onCheckedChange = onSetAutoSync
                        )
                    }
                    TextButton(onClick = onRefreshWidgets) {
                        Text("Force Refresh Widgets Now")
                    }
                }
            }
        }

        // 5. Budgets
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Monthly Budgets (INR)", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BudgetField("Total Monthly", monthlyText, { monthlyText = it }, Modifier.weight(1f))
                        BudgetField("ICICI Card", iciciText, { iciciText = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BudgetField("Axis Card", axisText, { axisText = it }, Modifier.weight(1f))
                        BudgetField("PhonePe UPI", upiText, { upiText = it }, Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            val m = (monthlyText.toLongOrNull() ?: 40000L) * 100L
                            val i = (iciciText.toLongOrNull() ?: 18000L) * 100L
                            val a = (axisText.toLongOrNull() ?: 12000L) * 100L
                            val u = (upiText.toLongOrNull() ?: 10000L) * 100L
                            onUpdateBudgets(m, i, a, u)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Budgets")
                    }
                }
            }
        }

        // 6. Test / Paste SMS or Email Parser
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = EmeraldSoft, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Paste SMS or Email Alert", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !testAsEmail,
                            onClick = { testAsEmail = false; testSender = "PHONEPE" },
                            label = { Text("SMS Alert") }
                        )
                        FilterChip(
                            selected = testAsEmail,
                            onClick = { testAsEmail = true; testSender = "alerts@icicibank.com" },
                            label = { Text("Gmail Alert") }
                        )
                    }
                    OutlinedTextField(
                        value = testSender,
                        onValueChange = { testSender = it },
                        label = { Text(if (testAsEmail) "From Email" else "Sender ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = testText,
                        onValueChange = { testText = it; previewFailed = false },
                        label = { Text("Paste alert text here") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val res = onPreviewParse(testText, testSender, testAsEmail)
                                previewResult = res
                                previewFailed = res == null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Parse")
                        }
                        if (previewResult != null) {
                            Button(
                                onClick = {
                                    onImportParsed(previewResult!!)
                                    previewResult = null
                                    testText = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Import")
                            }
                        }
                    }
                    if (previewFailed) {
                        Text(
                            text = "Could not detect an ICICI, Axis, or PhonePe/UPI debit transaction in that text.",
                            style = MaterialTheme.typography.labelMedium,
                            color = DangerRed
                        )
                    }
                    previewResult?.let { parsed ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${parsed.merchant} · ${CurrencyFormatter.formatExactPaise(parsed.amountPaise)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${parsed.source.displayName} · ${parsed.category.displayName}" +
                                        (parsed.accountLast4?.let { " · XX$it" } ?: ""),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Data & Backup
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data & Backup", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export All Expenses (CSV)")
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.demoCount > 0) {
                            OutlinedButton(onClick = onClearSampleData, modifier = Modifier.weight(1f)) {
                                Text("Remove Sample (${state.demoCount})")
                            }
                        } else {
                            OutlinedButton(onClick = onLoadSampleData, modifier = Modifier.weight(1f)) {
                                Text("Load Sample Data")
                            }
                        }
                        TextButton(onClick = onClearAllData) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear All", color = DangerRed)
                        }
                    }
                }
            }
        }

        // Recent Sync Logs
        if (state.syncLogs.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Recent Sync Activity", style = MaterialTheme.typography.titleMedium)
                        state.syncLogs.take(5).forEach { log ->
                            val statusText = log.errorMessage ?: "Imported ${log.importedCount} · ${log.duplicateCount} dupes (${log.scannedCount} scanned)"
                            Text(
                                text = "${log.channel} · ${DateUtils.formatDateTime(log.timestampMillis)}: $statusText",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (log.errorMessage != null) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun StatusIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun BudgetField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { s -> onValueChange(s.filter { it.isDigit() }) },
        label = { Text(label) },
        prefix = { Text("₹") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}

@Composable
private fun CopyableLine(
    label: String,
    value: String,
    context: Context,
    onCopied: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        IconButton(
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(label, value))
                onCopied("$label copied to clipboard.")
            },
            modifier = Modifier.size(26.dp)
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(14.dp))
        }
    }
}
