package com.rupeelens.tracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.rupeelens.tracker.data.db.ExpenseEntity
import com.rupeelens.tracker.data.gmail.GmailApiClient
import com.rupeelens.tracker.ui.components.AddExpenseDialog
import com.rupeelens.tracker.ui.components.ExpenseDetailDialog
import com.rupeelens.tracker.ui.screens.ConnectSettingsScreen
import com.rupeelens.tracker.ui.screens.DashboardScreen
import com.rupeelens.tracker.ui.screens.InsightsScreen
import com.rupeelens.tracker.ui.screens.TransactionsScreen
import com.rupeelens.tracker.ui.theme.RupeeLensTheme
import com.rupeelens.tracker.ui.viewmodel.MainViewModel
import com.rupeelens.tracker.widget.WidgetUpdater

class MainActivity : ComponentActivity() {

    private val openAddFromWidget = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openAddFromWidget.value = intent?.getBooleanExtra(WidgetUpdater.EXTRA_OPEN_ADD_EXPENSE, false) == true

        setContent {
            RupeeLensTheme(darkTheme = true) {
                RupeeLensRoot(
                    openAddTrigger = openAddFromWidget.value,
                    onConsumeAddTrigger = { openAddFromWidget.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(WidgetUpdater.EXTRA_OPEN_ADD_EXPENSE, false)) {
            openAddFromWidget.value = true
        }
    }
}

@Composable
private fun RupeeLensRoot(
    openAddTrigger: Boolean,
    onConsumeAddTrigger: () -> Unit,
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val state by viewModel.uiState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }

    LaunchedEffect(openAddTrigger) {
        if (openAddTrigger) {
            showAddDialog = true
            onConsumeAddTrigger()
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.READ_SMS] == true
        hasSmsPermission = granted
        if (granted) {
            viewModel.syncSms()
        } else {
            viewModel.showMessage("SMS permission denied. You can still use Gmail sync, paste alerts, or add manually.")
        }
    }

    val gmailAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.data != null) {
            runCatching {
                val authResult = Identity.getAuthorizationClient(activity)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    viewModel.onGmailAuthorized(token)
                } else {
                    viewModel.showMessage("Gmail authorization did not return an access token.")
                }
            }.onFailure { err ->
                viewModel.showMessage("Gmail sign-in failed: ${err.localizedMessage ?: "Check OAuth Client ID setup"}")
            }
        } else {
            viewModel.showMessage("Gmail authorization cancelled.")
        }
    }

    fun startGmailAuthorization() {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GmailApiClient.GMAIL_READONLY_SCOPE)))
            .build()
        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val intentSender = result.pendingIntent?.intentSender
                    if (intentSender != null) {
                        gmailAuthLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        viewModel.onGmailAuthorized(token)
                    } else {
                        viewModel.showMessage("Add this app's SHA-1 to Google Cloud Console to enable Gmail OAuth.")
                    }
                }
            }
            .addOnFailureListener { err ->
                viewModel.showMessage(
                    "Gmail OAuth not configured yet (${err.localizedMessage ?: "setup required"}). See Connect → Gmail setup."
                )
            }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedTab == 0 || selectedTab == 1) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add expense")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Dashboard, contentDescription = null) },
                    label = { Text("Dashboard") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null) },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                    label = { Text("Insights") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text("Connect") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    state = state,
                    hasSmsPermission = hasSmsPermission,
                    onShiftMonth = viewModel::shiftMonth,
                    onSyncSms = {
                        if (hasSmsPermission) viewModel.syncSms()
                        else smsPermissionLauncher.launch(
                            arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
                        )
                    },
                    onSyncGmail = viewModel::syncGmail,
                    onOpenAddExpense = { showAddDialog = true },
                    onOpenTransactionsForSource = { src ->
                        viewModel.clearSourceFilter(src)
                        selectedTab = 1
                    },
                    onOpenAllTransactions = {
                        viewModel.clearSourceFilter(null)
                        selectedTab = 1
                    },
                    onOpenConnect = { selectedTab = 3 },
                    onSelectExpense = { selectedExpense = it },
                    onLoadSampleData = viewModel::loadSampleData,
                    onPinWidget = {
                        if (!WidgetUpdater.requestPinDashboardWidget(context)) {
                            viewModel.showMessage("Long-press your home screen → Widgets → RupeeLens to add the widget.")
                        }
                    },
                    onDismissBanner = viewModel::dismissBanner
                )

                1 -> TransactionsScreen(
                    state = state,
                    onShiftMonth = viewModel::shiftMonth,
                    onSearchChange = viewModel::setSearchQuery,
                    onSourceSelect = viewModel::setSourceFilter,
                    onCategorySelect = viewModel::setCategoryFilter,
                    onSelectExpense = { selectedExpense = it }
                )

                2 -> InsightsScreen(state = state)

                3 -> ConnectSettingsScreen(
                    state = state,
                    hasSmsPermission = hasSmsPermission,
                    onRequestSmsPermission = {
                        smsPermissionLauncher.launch(
                            arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
                        )
                    },
                    onSyncSms = viewModel::syncSms,
                    onConnectGmail = ::startGmailAuthorization,
                    onSyncGmail = viewModel::syncGmail,
                    onDisconnectGmail = viewModel::disconnectGmail,
                    onUpdateBudgets = viewModel::updateBudgets,
                    onSetLookbackDays = viewModel::setSmsLookbackDays,
                    onSetAutoSync = viewModel::setAutoSyncEnabled,
                    onPinDashboardWidget = {
                        if (!WidgetUpdater.requestPinDashboardWidget(context)) {
                            viewModel.showMessage("Long-press your home screen → Widgets → RupeeLens Expense Tracker.")
                        }
                    },
                    onPinCompactWidget = {
                        if (!WidgetUpdater.requestPinCompactWidget(context)) {
                            viewModel.showMessage("Long-press your home screen → Widgets → RupeeLens Quick Glance.")
                        }
                    },
                    onRefreshWidgets = viewModel::refreshWidgets,
                    onPreviewParse = viewModel::previewParseAlert,
                    onImportParsed = viewModel::importParsedExpense,
                    onExportCsv = viewModel::exportCsv,
                    onLoadSampleData = viewModel::loadSampleData,
                    onClearSampleData = viewModel::clearSampleData,
                    onClearAllData = viewModel::clearAllData,
                    onShowMessage = viewModel::showMessage
                )
            }
        }
    }

    if (showAddDialog) {
        AddExpenseDialog(
            onDismiss = { showAddDialog = false },
            onSave = viewModel::addManualExpense
        )
    }

    selectedExpense?.let { expense ->
        ExpenseDetailDialog(
            expense = expense,
            onDismiss = { selectedExpense = null },
            onUpdate = viewModel::updateExpense,
            onDelete = viewModel::deleteExpense
        )
    }
}
