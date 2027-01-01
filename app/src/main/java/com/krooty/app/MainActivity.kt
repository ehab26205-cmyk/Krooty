package com.krooty.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.krooty.app.data.db.CardEntity
import com.krooty.app.data.db.StatementWithCard
import com.krooty.app.ui.MainViewModel
import com.krooty.app.ui.components.AddCardDialog
import com.krooty.app.ui.components.AddStatementDialog
import com.krooty.app.ui.components.StatementDetailDialog
import com.krooty.app.ui.screens.CardsScreen
import com.krooty.app.ui.screens.HomeScreen
import com.krooty.app.ui.screens.SettingsScreen
import com.krooty.app.ui.screens.SmsInboxScreen
import com.krooty.app.ui.theme.KrootyTheme

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Outlined.Home),
    CARDS("الكروت", Icons.Outlined.CreditCard),
    SMS("الرسايل", Icons.Outlined.Sms),
    SETTINGS("الإعدادات", Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KrootyTheme {
                KrootyRoot(viewModel)
            }
        }
    }
}

@Composable
private fun KrootyRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val statements by viewModel.statements.collectAsState()
    val cards by viewModel.cards.collectAsState()
    val smsLogs by viewModel.smsLogs.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val feedback by viewModel.feedbackMessage.collectAsState()
    val testParseResult by viewModel.testParseResult.collectAsState()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showAddCardDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CardEntity?>(null) }
    var showAddStatementDialog by remember { mutableStateOf(false) }
    var selectedStatement by remember { mutableStateOf<StatementWithCard?>(null) }

    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.READ_SMS] == true
        hasSmsPermission = granted
        if (granted) {
            viewModel.scanSmsInbox()
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (currentTab) {
            AppTab.HOME -> HomeScreen(
                statements = statements,
                hasSmsPermission = hasSmsPermission,
                hasNotificationPermission = hasNotificationPermission,
                isScanning = isScanning,
                onRequestSmsPermission = {
                    smsPermissionLauncher.launch(
                        arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
                    )
                },
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onScanNow = { viewModel.scanSmsInbox() },
                onTogglePaid = { viewModel.toggleStatementPaid(it) },
                onStatementClick = { selectedStatement = it },
                onAddManualClick = { showAddStatementDialog = true },
                onLoadSampleClick = { viewModel.loadSampleData() },
                modifier = contentModifier
            )

            AppTab.CARDS -> CardsScreen(
                cards = cards,
                statements = statements,
                onAddCard = {
                    editingCard = null
                    showAddCardDialog = true
                },
                onEditCard = { card ->
                    editingCard = card
                    showAddCardDialog = true
                },
                onDeleteCard = { viewModel.deleteCard(it) },
                modifier = contentModifier
            )

            AppTab.SMS -> SmsInboxScreen(
                logs = smsLogs,
                testResult = testParseResult,
                onPreviewSms = { sender, body -> viewModel.previewSms(sender, body) },
                onIngestSms = { sender, body -> viewModel.ingestPastedSms(sender, body) },
                onClearLogs = { viewModel.clearLogs() },
                modifier = contentModifier
            )

            AppTab.SETTINGS -> SettingsScreen(
                settings = settings,
                onToggleReminderDay = { viewModel.toggleReminderDay(it) },
                onSelectReminderTime = { h, m -> viewModel.updateReminderTime(h, m) },
                onToggleFollowUp = { viewModel.setFollowUpIfUnpaid(it) },
                onToggleAutoPaid = { viewModel.setAutoMarkPaid(it) },
                onToggleNotifyNewSms = { viewModel.setNotifyOnNewSms(it) },
                onToggleScanFromMonthStart = { viewModel.setScanFromMonthStart(it) },
                onScanLast60Days = { viewModel.scanSmsInbox(daysBackOverride = 60) },
                onAddCustomAlias = { alias, bankId -> viewModel.addCustomAlias(alias, bankId) },
                onRemoveCustomAlias = { alias -> viewModel.removeCustomAlias(alias) },
                onSendTestNotification = { viewModel.sendTestNotification() },
                onRunCheckNow = { viewModel.runReminderCheckNow() },
                modifier = contentModifier
            )
        }
    }

    if (showAddCardDialog) {
        AddCardDialog(
            initialCard = editingCard,
            onDismiss = { showAddCardDialog = false },
            onSave = { id, bankId, last4, nickname, dueDay, customDays ->
                viewModel.saveCard(id, bankId, last4, nickname, dueDay, customDays)
            }
        )
    }

    if (showAddStatementDialog) {
        AddStatementDialog(
            cards = cards,
            onDismiss = { showAddStatementDialog = false },
            onAddCardFirst = {
                editingCard = null
                showAddCardDialog = true
            },
            onSave = { cardId, amount, minAmt, currency, dueDate, note ->
                viewModel.addManualStatement(cardId, amount, minAmt, currency, dueDate, note)
            }
        )
    }

    selectedStatement?.let { st ->
        StatementDetailDialog(
            statement = st,
            onDismiss = { selectedStatement = null },
            onTogglePaid = { viewModel.toggleStatementPaid(st) },
            onDelete = { viewModel.deleteStatement(st.statementId) }
        )
    }
}
