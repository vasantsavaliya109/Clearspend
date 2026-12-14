package com.vasant.clearspend.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vasant.clearspend.data.export.BackupExportManager
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.data.preferences.UserPreferencesRepository
import com.vasant.clearspend.data.preferences.UserSettings
import com.vasant.clearspend.data.repository.ClearSpendRepository
import com.vasant.clearspend.data.repository.DatabaseSnapshot
import com.vasant.clearspend.data.repository.RestoreResult
import com.vasant.clearspend.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ClearSpendUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val selectedDateRange: DateRangePreset = DateRangePreset.THIS_MONTH,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val expenses: List<ExpenseEntity> = emptyList(),
    val incomes: List<IncomeEntity> = emptyList(),
    val friends: List<FriendEntity> = emptyList(),
    val ledgerEntries: List<FriendLedgerEntryEntity> = emptyList(),
    val settlements: List<SettlementEntity> = emptyList(),
    val groups: List<GroupEntity> = emptyList(),
    val groupMembers: List<GroupMemberEntity> = emptyList(),
    val groupExpenses: List<GroupExpenseEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val goalContributions: List<GoalContributionEntity> = emptyList(),
    val recurringTransactions: List<RecurringTransactionEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val friendBalances: Map<Long, FriendBalanceSummary> = emptyMap(),
    val budgetProgressList: List<BudgetProgress> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
) {
    val expenseCategories: List<CategoryEntity>
        get() = categories.filter { it.type == "EXPENSE" }

    val incomeCategories: List<CategoryEntity>
        get() = categories.filter { it.type == "INCOME" }
}

class ClearSpendViewModel(
    private val repository: ClearSpendRepository,
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    private val _selectedPreset = MutableStateFlow(DateRangePreset.THIS_MONTH)
    private val _customStart = MutableStateFlow<Long?>(null)
    private val _customEnd = MutableStateFlow<Long?>(null)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _lastDeletedExpense = MutableStateFlow<ExpenseEntity?>(null)
    val lastDeletedExpense: StateFlow<ExpenseEntity?> = _lastDeletedExpense.asStateFlow()

    private val coreBundleA = combine(
        repository.expenses,
        repository.incomes,
        repository.friends,
        repository.allLedgerEntries,
        repository.allSettlements
    ) { expenses, incomes, friends, ledger, settlements ->
        BundleA(expenses, incomes, friends, ledger, settlements)
    }

    private val coreBundleB = combine(
        repository.groups,
        repository.allGroupMembers,
        repository.allGroupExpenses,
        repository.budgets,
        repository.categories
    ) { groups, members, gExpenses, budgets, categories ->
        BundleB(groups, members, gExpenses, budgets, categories)
    }

    private val coreBundleC = combine(
        repository.savingsGoals,
        repository.allGoalContributions,
        repository.recurringTransactions,
        repository.reminders,
        repository.recentAuditLogs
    ) { goals, contributions, recurring, reminders, logs ->
        BundleC(goals, contributions, recurring, reminders, logs)
    }

    private val rangeBundle = combine(
        preferences.settingsFlow,
        _selectedPreset,
        _customStart,
        _customEnd
    ) { settings, preset, cStart, cEnd ->
        RangeBundle(settings, preset, cStart, cEnd)
    }

    val uiState: StateFlow<ClearSpendUiState> = combine(
        coreBundleA,
        coreBundleB,
        coreBundleC,
        rangeBundle
    ) { a, b, c, r ->
        val now = System.currentTimeMillis()
        val (rangeStart, rangeEnd) = DateUtils.rangeForPreset(
            preset = r.preset,
            nowMillis = now,
            customStart = r.customStart,
            customEnd = r.customEnd,
            firstDayOfWeek = r.settings.firstDayOfWeek
        )

        val friendBalancesMap = a.friends.associate { friend ->
            friend.id to AccountingEngine.calculateFriendBalance(friend.id, a.ledgerEntries, a.settlements)
        }

        val budgetProgress = b.budgets.filter { it.isActive }.map { budget ->
            AccountingEngine.calculateBudgetProgress(budget, a.expenses, now)
        }

        val dashboard = AccountingEngine.calculateDashboardSummary(
            expenses = a.expenses,
            incomes = a.incomes,
            friendBalances = friendBalancesMap.values.toList(),
            ledgerEntries = a.ledgerEntries,
            settlements = a.settlements,
            selectedRangeStart = rangeStart,
            selectedRangeEnd = rangeEnd,
            nowMillis = now
        )

        ClearSpendUiState(
            isLoading = false,
            settings = r.settings,
            selectedDateRange = r.preset,
            customStartMillis = r.customStart,
            customEndMillis = r.customEnd,
            expenses = a.expenses,
            incomes = a.incomes,
            friends = a.friends,
            ledgerEntries = a.ledgerEntries,
            settlements = a.settlements,
            groups = b.groups,
            groupMembers = b.groupMembers,
            groupExpenses = b.groupExpenses,
            budgets = b.budgets,
            categories = b.categories,
            savingsGoals = c.savingsGoals,
            goalContributions = c.goalContributions,
            recurringTransactions = c.recurring,
            reminders = c.reminders,
            auditLogs = c.auditLogs,
            friendBalances = friendBalancesMap,
            budgetProgressList = budgetProgress,
            dashboard = dashboard
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClearSpendUiState()
    )

    fun showToast(message: String) {
        viewModelScope.launch {
            _toastMessage.value = message
            delay(2400)
            if (_toastMessage.value == message) {
                _toastMessage.value = null
            }
        }
    }

    fun selectDateRange(preset: DateRangePreset, customStart: Long? = null, customEnd: Long? = null) {
        _selectedPreset.value = preset
        if (preset == DateRangePreset.CUSTOM) {
            _customStart.value = customStart
            _customEnd.value = customEnd
        }
    }

    // --- Expense actions ---
    fun saveExpense(expense: ExpenseEntity, isEdit: Boolean) {
        viewModelScope.launch {
            if (isEdit && expense.id > 0) {
                repository.updateExpense(expense)
                showToast("Expense updated")
            } else {
                repository.addExpense(expense)
                showToast("Expense saved")
            }
        }
    }

    fun duplicateExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.duplicateExpense(expense)
            showToast("Expense duplicated")
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            _lastDeletedExpense.value = expense
            repository.deleteExpense(expense)
        }
    }

    fun undoDeleteExpense() {
        val toRestore = _lastDeletedExpense.value ?: return
        viewModelScope.launch {
            repository.addExpense(toRestore.copy(id = 0))
            _lastDeletedExpense.value = null
            showToast("Expense restored")
        }
    }

    fun clearUndoExpense() {
        _lastDeletedExpense.value = null
    }

    // --- Income actions ---
    fun saveIncome(income: IncomeEntity, isEdit: Boolean) {
        viewModelScope.launch {
            if (isEdit && income.id > 0) {
                repository.updateIncome(income)
                showToast("Income updated")
            } else {
                repository.addIncome(income)
                showToast("Income added")
            }
        }
    }

    fun deleteIncome(income: IncomeEntity) {
        viewModelScope.launch {
            repository.deleteIncome(income)
            showToast("Income deleted")
        }
    }

    // --- Friends & Ledger actions ---
    fun saveFriend(friend: FriendEntity, isEdit: Boolean, onCreated: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            if (isEdit && friend.id > 0) {
                repository.updateFriend(friend)
                showToast("Friend updated")
            } else {
                val id = repository.addFriend(friend)
                showToast("${friend.name} added to ledger")
                onCreated?.invoke(id)
            }
        }
    }

    fun deleteFriend(friend: FriendEntity) {
        viewModelScope.launch {
            repository.deleteFriend(friend)
            showToast("${friend.name} removed")
        }
    }

    fun saveFriendLedgerEntry(entry: FriendLedgerEntryEntity, isEdit: Boolean, createReminder: Boolean = false) {
        viewModelScope.launch {
            if (isEdit && entry.id > 0) {
                repository.updateFriendLedgerEntry(entry)
                showToast("Ledger entry updated")
            } else {
                repository.addFriendLedgerEntry(entry, createReminder)
                showToast("Ledger entry recorded")
            }
        }
    }

    fun deleteFriendLedgerEntry(entry: FriendLedgerEntryEntity) {
        viewModelScope.launch {
            repository.deleteFriendLedgerEntry(entry)
            showToast("Ledger entry deleted")
        }
    }

    fun recordSettlement(settlement: SettlementEntity) {
        viewModelScope.launch {
            repository.recordSettlement(settlement)
            showToast("Settlement recorded")
        }
    }

    fun deleteSettlement(settlement: SettlementEntity) {
        viewModelScope.launch {
            repository.deleteSettlement(settlement)
            showToast("Settlement deleted")
        }
    }

    // --- Groups & Split Expenses ---
    fun createGroup(name: String, description: String, friends: List<FriendEntity>) {
        viewModelScope.launch {
            repository.createGroup(name, description, friends, uiState.value.settings.profileName)
            showToast("Group '$name' created")
        }
    }

    fun deleteGroup(groupId: Long) {
        viewModelScope.launch {
            repository.deleteGroup(groupId)
            showToast("Group deleted")
        }
    }

    fun addMemberToGroup(groupId: Long, friend: FriendEntity) {
        viewModelScope.launch {
            repository.addMemberToGroup(groupId, friend)
            showToast("${friend.name} added to group")
        }
    }

    fun addGroupExpense(expense: GroupExpenseEntity) {
        viewModelScope.launch {
            repository.addGroupExpense(expense)
            showToast("Group expense added")
        }
    }

    fun deleteGroupExpense(expenseId: Long) {
        viewModelScope.launch {
            repository.deleteGroupExpense(expenseId)
            showToast("Group expense removed")
        }
    }

    fun settleGroupAll(groupId: Long) {
        viewModelScope.launch {
            repository.settleGroupAll(groupId)
            showToast("Group balances settled")
        }
    }

    // --- Budgets ---
    fun saveBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.saveBudget(budget)
            showToast("Budget saved")
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repository.deleteBudget(id)
            showToast("Budget deleted")
        }
    }

    // --- Categories ---
    fun addCustomCategory(name: String, iconKey: String, colorHex: String, type: String) {
        viewModelScope.launch {
            repository.addCustomCategory(name, iconKey, colorHex, type)
            showToast("Category '$name' added")
        }
    }

    fun deleteCustomCategory(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomCategory(id)
            showToast("Category removed")
        }
    }

    // --- Savings Goals ---
    fun saveGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            if (goal.id > 0) {
                repository.updateSavingsGoal(goal)
                showToast("Goal updated")
            } else {
                repository.addSavingsGoal(goal)
                showToast("Savings goal created")
            }
        }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(id)
            showToast("Savings goal deleted")
        }
    }

    fun contributeToGoal(goalId: Long, amountPaise: Long, type: String, notes: String) {
        viewModelScope.launch {
            repository.recordGoalContribution(goalId, amountPaise, type, notes)
            showToast(if (type == GoalContributionType.DEPOSIT) "Added to savings goal" else "Withdrawn from goal")
        }
    }

    // --- Recurring ---
    fun saveRecurring(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.saveRecurring(item)
            repository.processDueRecurringTransactions()
            showToast("Recurring schedule saved")
        }
    }

    fun toggleRecurring(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.updateRecurring(item.copy(isActive = !item.isActive))
            showToast(if (!item.isActive) "Recurring resumed" else "Recurring paused")
        }
    }

    fun deleteRecurring(id: Long) {
        viewModelScope.launch {
            repository.deleteRecurring(id)
            showToast("Recurring schedule deleted")
        }
    }

    fun runDueRecurringNow() {
        viewModelScope.launch {
            val count = repository.processDueRecurringTransactions()
            showToast(if (count > 0) "Generated $count due expense(s)" else "All schedules up to date")
        }
    }

    // --- Reminders ---
    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.saveReminder(reminder)
            showToast("Reminder saved")
        }
    }

    fun toggleReminderCompleted(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.updateReminder(reminder.copy(isCompleted = !reminder.isCompleted))
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminder(id)
            showToast("Reminder deleted")
        }
    }

    // --- Preferences & Security ---
    fun updateProfile(name: String, subtitle: String) = viewModelScope.launch {
        preferences.updateProfile(name, subtitle)
        showToast("Profile updated")
    }

    fun updateCurrency(code: String) = viewModelScope.launch {
        preferences.updateCurrency(code)
        showToast("Currency set to $code")
    }

    fun updateDateFormat(pattern: String) = viewModelScope.launch {
        preferences.updateDateFormat(pattern)
        showToast("Date format updated")
    }

    fun updateFirstDayOfWeek(day: Int) = viewModelScope.launch {
        preferences.updateFirstDayOfWeek(day)
        showToast("Week start updated")
    }

    fun updateNotifications(enabled: Boolean, budgetAlerts: Boolean) = viewModelScope.launch {
        preferences.updateNotifications(enabled, budgetAlerts)
    }

    fun updateBudgetThresholds(csv: String) = viewModelScope.launch {
        preferences.updateBudgetThresholds(csv)
        showToast("Alert thresholds saved")
    }

    fun setAppPin(pin: String) = viewModelScope.launch {
        preferences.setPin(pin)
        showToast("App PIN enabled")
    }

    fun clearAppPin() = viewModelScope.launch {
        preferences.clearPin()
        showToast("App PIN removed")
    }

    fun updateAppLockSettings(enabled: Boolean, biometric: Boolean, lockOnReopen: Boolean, timeoutSeconds: Int) =
        viewModelScope.launch {
            preferences.updateAppLockSettings(enabled, biometric, lockOnReopen, timeoutSeconds)
        }

    fun addCustomPaymentMethod(name: String) = viewModelScope.launch {
        preferences.addCustomPaymentMethod(name)
        showToast("Payment method added")
    }

    fun removeCustomPaymentMethod(name: String) = viewModelScope.launch {
        preferences.removeCustomPaymentMethod(name)
        showToast("Payment method removed")
    }

    // --- Backup, Restore & Export ---
    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val snapshot = repository.getFullSnapshot()
                val json = BackupExportManager.serializeBackupJson(snapshot)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                showToast("Backup exported successfully")
            } catch (e: Exception) {
                showToast("Export failed: ${e.message}")
            }
        }
    }

    fun parseBackupFromUri(context: Context, uri: Uri, onParsed: (DatabaseSnapshot?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalArgumentException("Could not read selected file")
                }
                val snapshot = BackupExportManager.parseAndValidateBackupJson(json)
                onParsed(snapshot, null)
            } catch (e: Exception) {
                onParsed(null, e.message ?: "Invalid backup file")
            }
        }
    }

    fun performRestore(snapshot: DatabaseSnapshot, replaceExisting: Boolean, onDone: (RestoreResult) -> Unit) {
        viewModelScope.launch {
            val result = repository.restoreFromSnapshot(snapshot, replaceExisting)
            showToast("Restored ${result.importedCount} items (${result.skippedDuplicates} duplicates skipped)")
            onDone(result)
        }
    }

    fun exportCsvToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val csv = BackupExportManager.generateExpensesCsv(uiState.value.expenses, uiState.value.settings.currencyCode)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                }
                showToast("CSV exported successfully")
            } catch (e: Exception) {
                showToast("CSV export failed: ${e.message}")
            }
        }
    }

    fun shareExpenseReportPdf(context: Context, monthlyOnly: Boolean = false) {
        viewModelScope.launch {
            try {
                val state = uiState.value
                val now = System.currentTimeMillis()
                val monthRange = DateUtils.rangeForPreset(DateRangePreset.THIS_MONTH, now)
                val targetExpenses = if (monthlyOnly) {
                    state.expenses.filter { it.dateMillis in monthRange.first..monthRange.second }
                } else {
                    state.expenses
                }
                val targetIncomes = if (monthlyOnly) {
                    state.incomes.filter { it.dateMillis in monthRange.first..monthRange.second }
                } else {
                    state.incomes
                }
                val title = if (monthlyOnly) "Monthly Financial Report" else "Complete Expense Report"
                val file: File = withContext(Dispatchers.IO) {
                    BackupExportManager.generateExpenseReportPdf(
                        context = context,
                        title = title,
                        expenses = targetExpenses,
                        incomes = targetIncomes,
                        currencyCode = state.settings.currencyCode
                    )
                }
                BackupExportManager.shareFile(context, file, "application/pdf", "ClearSpend $title")
                showToast("PDF report ready to share")
            } catch (e: Exception) {
                showToast("PDF failed: ${e.message}")
            }
        }
    }

    fun shareFriendStatementPdf(context: Context, friendId: Long) {
        viewModelScope.launch {
            try {
                val state = uiState.value
                val friend = state.friends.firstOrNull { it.id == friendId } ?: return@launch
                val entries = state.ledgerEntries.filter { it.friendId == friendId }
                val settlements = state.settlements.filter { it.friendId == friendId }
                val file = withContext(Dispatchers.IO) {
                    BackupExportManager.generateFriendLedgerPdf(
                        context = context,
                        friend = friend,
                        entries = entries,
                        settlements = settlements,
                        currencyCode = state.settings.currencyCode
                    )
                }
                BackupExportManager.shareFile(context, file, "application/pdf", "ClearSpend Ledger — ${friend.name}")
                showToast("Friend statement ready")
            } catch (e: Exception) {
                showToast("Statement failed: ${e.message}")
            }
        }
    }

    fun shareExpenseSummary(context: Context, expense: ExpenseEntity) {
        val currency = uiState.value.settings.currencyCode
        val text = buildString {
            appendLine("ClearSpend Expense Receipt")
            appendLine("Title: ${expense.title}")
            appendLine("Amount: ${MoneyUtils.formatPaise(expense.amountPaise, currency)}")
            appendLine("Category: ${expense.categoryName}")
            appendLine("Date: ${DateUtils.formatDateTime(expense.dateMillis, uiState.value.settings.dateFormat)}")
            appendLine("Payment: ${expense.paymentMethod}")
            if (expense.upiRefId.isNotBlank()) appendLine("UPI Ref: ${expense.upiRefId}")
            if (expense.notes.isNotBlank()) appendLine("Notes: ${expense.notes}")
            append("Tracked with ClearSpend")
        }
        BackupExportManager.sharePlainText(context, text, "Expense: ${expense.title}")
    }

    private data class BundleA(
        val expenses: List<ExpenseEntity>,
        val incomes: List<IncomeEntity>,
        val friends: List<FriendEntity>,
        val ledgerEntries: List<FriendLedgerEntryEntity>,
        val settlements: List<SettlementEntity>
    )

    private data class BundleB(
        val groups: List<GroupEntity>,
        val groupMembers: List<GroupMemberEntity>,
        val groupExpenses: List<GroupExpenseEntity>,
        val budgets: List<BudgetEntity>,
        val categories: List<CategoryEntity>
    )

    private data class BundleC(
        val savingsGoals: List<SavingsGoalEntity>,
        val goalContributions: List<GoalContributionEntity>,
        val recurring: List<RecurringTransactionEntity>,
        val reminders: List<ReminderEntity>,
        val auditLogs: List<AuditLogEntity>
    )

    private data class RangeBundle(
        val settings: UserSettings,
        val preset: DateRangePreset,
        val customStart: Long?,
        val customEnd: Long?
    )

    class Factory(
        private val repository: ClearSpendRepository,
        private val preferences: UserPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClearSpendViewModel(repository, preferences) as T
        }
    }
}
