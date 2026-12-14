package com.vasant.clearspend.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.BuildConfig
import com.vasant.clearspend.R
import com.vasant.clearspend.data.repository.DatabaseSnapshot
import com.vasant.clearspend.security.SecurityManager
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.MoneyUtils
import java.util.Calendar

private const val CLEARSPEND_GITHUB_URL = "https://github.com/vasantsavaliya109/Clearspend"

@Composable
fun MoreScreen(
    state: ClearSpendUiState,
    onOpenIncome: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenGroups: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("more_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("More & Tools", style = MaterialTheme.typography.headlineLarge, color = ClearSpendColors.NavyInk)
                Text("${state.settings.profileName} • ${state.settings.profileSubtitle}", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
            }
        }

        // Core Finance Modules
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
                MoreRow("Income Management", "${state.incomes.size} entries logged", Icons.Rounded.AccountBalanceWallet, onOpenIncome)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("Monthly Budgets", "${state.budgetProgressList.size} active budgets", Icons.Rounded.TrackChanges, onOpenBudgets)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("Savings Goals", "${state.savingsGoals.size} savings targets", Icons.Rounded.Savings, onOpenGoals)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("Group & Split Expenses", "${state.groups.size} friend groups", Icons.Rounded.Groups, onOpenGroups)
            }
        }

        // Planning & Organization
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
                MoreRow("Calendar View", "Monthly daily spend & activity", Icons.Rounded.CalendarMonth, onOpenCalendar)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("Global Search & Filter", "Search all transactions & friends", Icons.Rounded.Search, onOpenSearch)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("Recurring Expenses", "${state.recurringTransactions.size} schedules", Icons.Rounded.Repeat, onOpenRecurring)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("Reminders & Alerts", "${state.reminders.count { !it.isCompleted }} pending", Icons.Rounded.NotificationsActive, onOpenReminders)
            }
        }

        // Data, Security & Brand
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
                MoreRow("Backup, Restore & Export", "JSON backup, CSV & PDF reports", Icons.Rounded.Backup, onOpenBackup)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("Settings & Security", "PIN, Biometrics, Currency, Categories", Icons.Rounded.Settings, onOpenSettings)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("About ClearSpend", "Your Money. Your Friends. Your Clarity.", Icons.Rounded.Info, onOpenAbout)
            }
        }

        // Subtle Creator Credit
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("ClearSpend v${BuildConfig.VERSION_NAME} • Offline-First Personal Finance", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.NeutralGrey)
                Text("Made by Vasant", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.SoftIndigo)
            }
        }
    }
}

@Composable
private fun MoreRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("more_row_${title.lowercase().replace(" ", "_")}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ClearSpendColors.Lavender),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ClearSpendColors.NeutralGrey)
    }
}

@Composable
fun BackupExportScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onExportJson: (Uri) -> Unit,
    onParseBackupJson: (Uri, (DatabaseSnapshot?, String?) -> Unit) -> Unit,
    onConfirmRestore: (DatabaseSnapshot, Boolean) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onShareExpensePdf: () -> Unit,
    onShareMonthlyPdf: () -> Unit,
    onShareFriendPdf: (Long) -> Unit
) {
    var pendingRestoreSnapshot by remember { mutableStateOf<DatabaseSnapshot?>(null) }
    var restoreError by remember { mutableStateOf<String?>(null) }
    var selectedFriendForPdf by remember(state.friends) { mutableStateOf(state.friends.firstOrNull()) }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportJson) }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onParseBackupJson(uri) { snapshot, err ->
                if (snapshot != null) {
                    pendingRestoreSnapshot = snapshot
                    restoreError = null
                } else {
                    restoreError = err ?: "Invalid backup file."
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(onExportCsv) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("backup_export_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                }
                Column {
                    Text("Backup & Reports", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                    Text("100% local Storage Access Framework exports", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                }
            }
        }

        // Local Backup & Restore Card
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Local JSON Backup & Restore", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Back up all expenses, incomes, friends, groups, settlements, budgets, goals, and reminders. Imports validate schema integrity and skip duplicates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ClearSpendColors.NeutralGrey
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { jsonExportLauncher.launch("ClearSpend_Backup_${System.currentTimeMillis()}.json") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { jsonImportLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ClearSpendColors.SoftIndigo)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore", color = ClearSpendColors.SoftIndigo)
                    }
                }
                if (restoreError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(restoreError!!, color = ClearSpendColors.DeepRose, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // CSV & PDF Reports Card
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("CSV & PDF Financial Statements", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(12.dp))
                ExportActionButton("Export Expenses to CSV", "Spreadsheet-ready ledger via SAF", Icons.Rounded.TableChart) {
                    csvExportLauncher.launch("ClearSpend_Expenses_${System.currentTimeMillis()}.csv")
                }
                Spacer(Modifier.height(10.dp))
                ExportActionButton("Share Complete Expense PDF", "Formatted multi-page PDF report", Icons.Rounded.PictureAsPdf, onShareExpensePdf)
                Spacer(Modifier.height(10.dp))
                ExportActionButton("Share Monthly Summary PDF", "Current month expenses & income", Icons.Rounded.Summarize, onShareMonthlyPdf)
            }
        }

        // Friend Ledger Statement PDF Card
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Friend Ledger PDF Statement", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(8.dp))
                if (state.friends.isEmpty()) {
                    Text("Add a friend in Friends Ledger to generate individual PDF statements.", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                } else {
                    selectedFriendForPdf?.let { f ->
                        AnimatedDropdownMenu(
                            label = "Choose Friend",
                            selectedItem = f,
                            items = state.friends,
                            itemLabel = { it.name },
                            onItemSelected = { selectedFriendForPdf = it }
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onShareFriendPdf(f.id) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate ${f.name}'s Statement PDF")
                        }
                    }
                }
            }
        }
    }

    // Confirmation Dialog before restoring — NEVER silently overwrites data!
    pendingRestoreSnapshot?.let { snap ->
        AlertDialog(
            onDismissRequest = { pendingRestoreSnapshot = null },
            containerColor = ClearSpendColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Confirm Backup Restore", color = ClearSpendColors.NavyInk) },
            text = {
                Text(
                    "Backup verified: ${snap.expenses.size} expenses, ${snap.incomes.size} incomes, ${snap.friends.size} friends, ${snap.groups.size} groups, ${snap.ledgerEntries.size} ledger entries, and ${snap.settlements.size} settlements.\n\nChoose Merge (recommended — keeps existing data and skips duplicates) or Replace All.",
                    color = ClearSpendColors.NeutralGrey,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmRestore(snap, false)
                        pendingRestoreSnapshot = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Merge Safely") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onConfirmRestore(snap, true)
                        pendingRestoreSnapshot = null
                    }) { Text("Replace All", color = ClearSpendColors.DeepRose) }
                    TextButton(onClick = { pendingRestoreSnapshot = null }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun ExportActionButton(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ClearSpendColors.LavenderSoft,
        border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = ClearSpendColors.SoftIndigo)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ClearSpendColors.SoftIndigo)
        }
    }
}

@Composable
fun SettingsScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onUpdateCurrency: (String) -> Unit,
    onUpdateDateFormat: (String) -> Unit,
    onUpdateFirstDayOfWeek: (Int) -> Unit,
    onUpdateNotifications: (Boolean, Boolean) -> Unit,
    onUpdateThresholds: (String) -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onUpdateAppLock: (Boolean, Boolean, Boolean, Int) -> Unit,
    onAddCategory: (String, String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onAddPaymentMethod: (String) -> Unit,
    onRemovePaymentMethod: (String) -> Unit,
    onOpenBackup: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val settings = state.settings
    val bioAvailable = remember(context) { SecurityManager.isBiometricAvailable(context) }

    var profileName by remember(settings.profileName) { mutableStateOf(settings.profileName) }
    var profileSubtitle by remember(settings.profileSubtitle) { mutableStateOf(settings.profileSubtitle) }
    var thresholdsInput by remember(settings.defaultBudgetThresholds) { mutableStateOf(settings.defaultBudgetThresholds) }
    var newCategoryInput by remember { mutableStateOf("") }
    var newMethodInput by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }

    val dateFormats = listOf("dd MMM yyyy", "dd/MM/yyyy", "MMM dd, yyyy", "yyyy-MM-dd")
    val timeoutOptions = listOf(0 to "Immediately", 30 to "30 seconds", 60 to "1 minute", 300 to "5 minutes")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                }
                Column {
                    Text("Settings", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                    Text("Personalization, security & preferences", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                }
            }
        }

        // Personal Profile
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Personal Profile", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(10.dp))
                ClearSpendTextField(value = profileName, onValueChange = { profileName = it }, label = "Your Name")
                Spacer(Modifier.height(10.dp))
                ClearSpendTextField(value = profileSubtitle, onValueChange = { profileSubtitle = it }, label = "Ledger Subtitle")
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onUpdateProfile(profileName, profileSubtitle) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                ) { Text("Save Profile") }
            }
        }

        // Currency, Date Format & Calendar Week Start
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Display & Regional", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(10.dp))
                AnimatedDropdownMenu(
                    label = "Currency (Default INR)",
                    selectedItem = MoneyUtils.currencySpec(settings.currencyCode),
                    items = MoneyUtils.supportedCurrencies,
                    itemLabel = { it.label },
                    onItemSelected = { onUpdateCurrency(it.code) }
                )
                Spacer(Modifier.height(10.dp))
                AnimatedDropdownMenu(
                    label = "Date Format",
                    selectedItem = settings.dateFormat,
                    items = dateFormats,
                    itemLabel = { it },
                    onItemSelected = onUpdateDateFormat
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.firstDayOfWeek == Calendar.MONDAY,
                        onClick = { onUpdateFirstDayOfWeek(Calendar.MONDAY) },
                        label = { Text("Week starts Monday") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.Lavender,
                            selectedLabelColor = ClearSpendColors.DeepIndigo,
                            containerColor = ClearSpendColors.WarmIvory
                        )
                    )
                    FilterChip(
                        selected = settings.firstDayOfWeek == Calendar.SUNDAY,
                        onClick = { onUpdateFirstDayOfWeek(Calendar.SUNDAY) },
                        label = { Text("Sunday") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.Lavender,
                            selectedLabelColor = ClearSpendColors.DeepIndigo,
                            containerColor = ClearSpendColors.WarmIvory
                        )
                    )
                }
            }
        }

        // Security & App Lock (PIN + Biometrics)
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Security & Privacy", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Text("PINs are protected via PBKDF2-SHA256 & Android Keystore.", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Application PIN Lock", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ClearSpendColors.NavyInk)
                        Text(if (settings.hasPinConfigured) "PIN configured" else "Not set", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = { showPinDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ClearSpendColors.Lavender,
                                contentColor = ClearSpendColors.DeepIndigo
                            )
                        ) { Text(if (settings.hasPinConfigured) "Change PIN" else "Set PIN") }
                        if (settings.hasPinConfigured) {
                            TextButton(onClick = onClearPin) { Text("Remove", color = ClearSpendColors.DeepRose) }
                        }
                    }
                }
                if (settings.hasPinConfigured) {
                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow("Enable App Lock", settings.appLockEnabled) {
                        onUpdateAppLock(it, settings.biometricEnabled, settings.lockOnReopen, settings.autoLockTimeoutSeconds)
                    }
                    SettingsToggleRow(
                        if (bioAvailable) "Biometric Unlock" else "Biometric Unlock (Unavailable on device)",
                        settings.biometricEnabled && bioAvailable,
                        enabled = bioAvailable
                    ) {
                        onUpdateAppLock(settings.appLockEnabled, it, settings.lockOnReopen, settings.autoLockTimeoutSeconds)
                    }
                    SettingsToggleRow("Lock on Reopening App", settings.lockOnReopen) {
                        onUpdateAppLock(settings.appLockEnabled, settings.biometricEnabled, it, settings.autoLockTimeoutSeconds)
                    }
                    Spacer(Modifier.height(8.dp))
                    AnimatedDropdownMenu(
                        label = "Auto-Lock Inactivity Timeout",
                        selectedItem = timeoutOptions.firstOrNull { it.first == settings.autoLockTimeoutSeconds } ?: timeoutOptions[2],
                        items = timeoutOptions,
                        itemLabel = { it.second },
                        onItemSelected = { onUpdateAppLock(settings.appLockEnabled, settings.biometricEnabled, settings.lockOnReopen, it.first) }
                    )
                }
            }
        }

        // Budget & Notification Preferences
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Notifications & Budget Alerts", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(8.dp))
                SettingsToggleRow("Enable Reminder Notifications", settings.notificationsEnabled) {
                    onUpdateNotifications(it, settings.budgetAlertsEnabled)
                }
                SettingsToggleRow("Budget Threshold Alerts", settings.budgetAlertsEnabled) {
                    onUpdateNotifications(settings.notificationsEnabled, it)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClearSpendTextField(
                        value = thresholdsInput,
                        onValueChange = { thresholdsInput = it },
                        label = "Default Alert Thresholds (%)",
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUpdateThresholds(thresholdsInput) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                    ) { Text("Save") }
                }
            }
        }

        // Manage Custom Categories
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Custom Expense Categories", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClearSpendTextField(value = newCategoryInput, onValueChange = { newCategoryInput = it }, label = "Category Name", modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (newCategoryInput.isNotBlank()) {
                                onAddCategory(newCategoryInput.trim(), "EXPENSE")
                                newCategoryInput = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                    ) { Text("Add") }
                }
                val customCats = state.categories.filter { it.isCustom }
                if (customCats.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    customCats.forEach { cat ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(cat.name, style = MaterialTheme.typography.bodyMedium, color = ClearSpendColors.NavyInk)
                            IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove category", tint = ClearSpendColors.DeepRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Manage Custom Payment Methods
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Payment Methods", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClearSpendTextField(
                        value = newMethodInput,
                        onValueChange = { newMethodInput = it },
                        label = "Add Payment Method",
                        placeholder = "Wallet, NetBanking...",
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newMethodInput.isNotBlank()) {
                                onAddPaymentMethod(newMethodInput.trim())
                                newMethodInput = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                    ) { Text("Add") }
                }
                if (settings.customPaymentMethods.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    settings.customPaymentMethods.forEach { method ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(method, style = MaterialTheme.typography.bodyMedium, color = ClearSpendColors.NavyInk)
                            IconButton(onClick = { onRemovePaymentMethod(method) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove method", tint = ClearSpendColors.DeepRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Quick Links + Privacy + Creator Credit
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
                MoreRow("Backup & Export Data", "JSON, CSV & PDF reports", Icons.Rounded.Backup, onOpenBackup)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("Manage Friends", "${state.friends.size} friend profiles", Icons.Rounded.People, onOpenFriends)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(horizontal = 16.dp))
                MoreRow("About ClearSpend", "Made by Vasant • GitHub & Version", Icons.Rounded.Info, onOpenAbout)
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("100% Offline-First • Zero Tracking • No Account Required", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                Spacer(Modifier.height(2.dp))
                Text("ClearSpend v${BuildConfig.VERSION_NAME} • Made by Vasant", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.SoftIndigo)
            }
        }
    }

    if (showPinDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = ClearSpendColors.PureWhite,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Set App PIN", color = ClearSpendColors.NavyInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClearSpendTextField(value = pin1, onValueChange = { if (it.length <= 6) pin1 = it.filter(Char::isDigit) }, label = "Enter 4–6 digit PIN", keyboardType = KeyboardType.NumberPassword)
                    ClearSpendTextField(value = pin2, onValueChange = { if (it.length <= 6) pin2 = it.filter(Char::isDigit) }, label = "Confirm PIN", keyboardType = KeyboardType.NumberPassword)
                    if (err != null) Text(err!!, color = ClearSpendColors.DeepRose, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            pin1.length < 4 -> err = "PIN must be at least 4 digits."
                            pin1 != pin2 -> err = "PINs do not match."
                            else -> {
                                onSetPin(pin1)
                                showPinDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = if (enabled) ClearSpendColors.NavyInk else ClearSpendColors.NeutralGrey, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = ClearSpendColors.SoftIndigo)
        )
    }
}

@Composable
fun AboutClearSpendScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("about_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                }
                Text("About ClearSpend", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
            }
        }

        // Hero Brand Card
        item {
            ClearSpendCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(28.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.clearspend_icon_fg),
                        contentDescription = "ClearSpend logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("ClearSpend", style = MaterialTheme.typography.displayMedium, color = ClearSpendColors.NavyInk)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Your Money. Your Friends. Your Clarity.",
                        style = MaterialTheme.typography.titleMedium,
                        color = ClearSpendColors.SoftIndigo,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    StatusPill(
                        text = "Made by Vasant",
                        backgroundColor = ClearSpendColors.Lavender,
                        contentColor = ClearSpendColors.DeepIndigo
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} • Offline-First Edition",
                        style = MaterialTheme.typography.bodySmall,
                        color = ClearSpendColors.NeutralGrey
                    )
                }
            }
        }

        // App & Developer Metadata Card + GitHub Repository CTA
        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("App & Developer Info", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(12.dp))
                AboutInfoRow("App Name", "ClearSpend")
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(vertical = 8.dp))
                AboutInfoRow("Developer", "Vasant Savaliya")
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(vertical = 8.dp))
                AboutInfoRow("Credit", "Made by Vasant")
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(vertical = 8.dp))
                AboutInfoRow("Version", BuildConfig.VERSION_NAME)
                HorizontalDivider(color = ClearSpendColors.BorderSand, modifier = Modifier.padding(vertical = 8.dp))
                AboutInfoRow("Source Code", "GitHub")
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(CLEARSPEND_GITHUB_URL)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching {
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, "Unable to open browser: $CLEARSPEND_GITHUB_URL", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("about_github_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ClearSpendColors.SoftIndigo,
                        contentColor = ClearSpendColors.PureWhite
                    )
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("View Source Code on GitHub", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Crafted for Everyday Clarity", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(8.dp))
                Text(
                    "ClearSpend is a complete personal finance and friend-wise ledger ecosystem created and developed by Vasant Savaliya. Built for students and everyday money management, every calculation runs in exact integer paise locally on your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClearSpendColors.NeutralGrey
                )
            }
        }

        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Privacy & Accounting Commitments", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(10.dp))
                PillarItem("Offline-First Local Storage", "Works completely without internet, accounts, or logins.")
                PillarItem("Zero Double Counting", "Friend receivables and payables remain cleanly separated from personal expenses.")
                PillarItem("Exact Paise Precision", "All balances, splits, and settlements use integer paise arithmetic.")
                PillarItem("Keystore Security", "Optional PIN & Biometric unlock with zero plain-text secret storage.")
            }
        }

        item {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Made by Vasant • Vasant Savaliya", style = MaterialTheme.typography.labelLarge, color = ClearSpendColors.NavyInk)
                Text("ClearSpend — Your Money. Your Friends. Your Clarity.", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
            }
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ClearSpendColors.NeutralGrey)
        Text(value, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
    }
}

@Composable
private fun PillarItem(title: String, detail: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(ClearSpendColors.SoftIndigo)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
        }
    }
}
