package com.vasant.clearspend.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.screens.*
import com.vasant.clearspend.ui.sheets.*
import com.vasant.clearspend.ui.theme.ClearSpendColors

object ClearSpendRoutes {
    const val HOME = "home"
    const val EXPENSES = "expenses"
    const val FRIENDS = "friends"
    const val INSIGHTS = "insights"
    const val MORE = "more"
    const val FRIEND_DETAIL = "friend_detail/{friendId}"
    const val GROUPS = "groups"
    const val INCOME = "income"
    const val BUDGETS = "budgets"
    const val CALENDAR = "calendar"
    const val SEARCH = "search"
    const val GOALS = "goals"
    const val RECURRING = "recurring"
    const val REMINDERS = "reminders"
    const val BACKUP = "backup"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun friendDetail(friendId: Long) = "friend_detail/$friendId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    BottomNavTab(ClearSpendRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavTab(ClearSpendRoutes.EXPENSES, "Expenses", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    BottomNavTab(ClearSpendRoutes.FRIENDS, "Friends", Icons.Rounded.People, Icons.Outlined.People),
    BottomNavTab(ClearSpendRoutes.INSIGHTS, "Insights", Icons.Rounded.Insights, Icons.Outlined.Insights),
    BottomNavTab(ClearSpendRoutes.MORE, "More", Icons.Rounded.GridView, Icons.Outlined.GridView)
)

@Composable
fun ClearSpendApp(
    viewModel: ClearSpendViewModel,
    isLocked: Boolean,
    onRequestBiometric: () -> Unit,
    onUnlocked: () -> Unit,
    skipSplash: Boolean = false
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val lastDeletedExpense by viewModel.lastDeletedExpense.collectAsStateWithLifecycle()

    var splashDone by remember { mutableStateOf(skipSplash) }

    if (!splashDone) {
        ClearSpendSplashScreen(onFinished = { splashDone = true })
        return
    }

    if (isLocked && state.settings.appLockEnabled && state.settings.hasPinConfigured) {
        AppLockScreen(
            pinHashRecord = state.settings.pinHashRecord,
            biometricEnabled = state.settings.biometricEnabled,
            onRequestBiometric = onRequestBiometric,
            onUnlocked = onUnlocked
        )
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ClearSpendRoutes.HOME
    val isMainTab = mainTabs.any { it.route == currentRoute }

    // Global Quick-Add & Modal Sheet States
    var fabExpanded by remember { mutableStateOf(false) }
    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    var showIncomeSheet by remember { mutableStateOf(false) }
    var editingIncome by remember { mutableStateOf<IncomeEntity?>(null) }

    var showFriendSheet by remember { mutableStateOf(false) }
    var editingFriend by remember { mutableStateOf<FriendEntity?>(null) }

    var showLedgerSheet by remember { mutableStateOf(false) }
    var ledgerInitialFriendId by remember { mutableStateOf<Long?>(null) }
    var ledgerInitialType by remember { mutableStateOf(LedgerEntryType.GIVE_MONEY) }
    var editingLedgerEntry by remember { mutableStateOf<FriendLedgerEntryEntity?>(null) }

    var showSettlementSheet by remember { mutableStateOf(false) }
    var settlementInitialFriendId by remember { mutableStateOf<Long?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Undo snackbar for deleted expenses
    LaunchedEffect(lastDeletedExpense) {
        val deleted = lastDeletedExpense ?: return@LaunchedEffect
        val res = snackbarHostState.showSnackbar(
            message = "Deleted '${deleted.title}'",
            actionLabel = "UNDO",
            duration = SnackbarDuration.Short
        )
        if (res == SnackbarResult.ActionPerformed) {
            viewModel.undoDeleteExpense()
        } else {
            viewModel.clearUndoExpense()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && isMainTab) {
                NavigationRail(
                    containerColor = ClearSpendColors.PureWhite,
                    contentColor = ClearSpendColors.NavyInk,
                    modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                ) {
                    Spacer(Modifier.height(12.dp))
                    mainTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.route) },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ClearSpendColors.DeepIndigo,
                                selectedTextColor = ClearSpendColors.DeepIndigo,
                                indicatorColor = ClearSpendColors.Lavender,
                                unselectedIconColor = ClearSpendColors.NeutralGrey,
                                unselectedTextColor = ClearSpendColors.NeutralGrey
                            )
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                Scaffold(
                    containerColor = ClearSpendColors.WarmIvory,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = ClearSpendColors.NavyInk,
                                contentColor = ClearSpendColors.PureWhite,
                                actionColor = ClearSpendColors.Lavender,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail && isMainTab) {
                            Surface(
                                color = ClearSpendColors.PureWhite,
                                shadowElevation = 8.dp,
                                border = BorderStroke(0.5.dp, ClearSpendColors.BorderSand)
                            ) {
                                NavigationBar(
                                    containerColor = ClearSpendColors.PureWhite,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    mainTabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTopLevel(tab.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = { Text(tab.label, maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ClearSpendColors.DeepIndigo,
                                                selectedTextColor = ClearSpendColors.DeepIndigo,
                                                indicatorColor = ClearSpendColors.Lavender,
                                                unselectedIconColor = ClearSpendColors.NeutralGrey,
                                                unselectedTextColor = ClearSpendColors.NeutralGrey
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ClearSpendRoutes.HOME,
                            enterTransition = { fadeIn(tween(200)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(220)) { it / 14 } },
                            exitTransition = { fadeOut(tween(150)) },
                            popEnterTransition = { fadeIn(tween(200)) },
                            popExitTransition = { fadeOut(tween(160)) }
                        ) {
                            composable(ClearSpendRoutes.HOME) {
                                HomeScreen(
                                    state = state,
                                    onSelectRange = { viewModel.selectDateRange(it) },
                                    onOpenSearch = { navController.navigate(ClearSpendRoutes.SEARCH) },
                                    onOpenCalendar = { navController.navigate(ClearSpendRoutes.CALENDAR) },
                                    onOpenExpenses = { navigateTopLevel(ClearSpendRoutes.EXPENSES) },
                                    onOpenFriends = { navigateTopLevel(ClearSpendRoutes.FRIENDS) },
                                    onOpenFriendDetail = { id -> navController.navigate(ClearSpendRoutes.friendDetail(id)) },
                                    onOpenBudgets = { navController.navigate(ClearSpendRoutes.BUDGETS) },
                                    onOpenIncome = { navController.navigate(ClearSpendRoutes.INCOME) },
                                    onOpenReminders = { navController.navigate(ClearSpendRoutes.REMINDERS) },
                                    onQuickAddExpense = { editingExpense = null; showExpenseSheet = true },
                                    onQuickAddIncome = { editingIncome = null; showIncomeSheet = true },
                                    onEditExpense = { editingExpense = it; showExpenseSheet = true },
                                    onDuplicateExpense = { viewModel.duplicateExpense(it) },
                                    onShareExpense = { viewModel.shareExpenseSummary(context, it) },
                                    onDeleteExpense = { viewModel.deleteExpense(it) }
                                )
                            }

                            composable(ClearSpendRoutes.EXPENSES) {
                                ExpensesScreen(
                                    state = state,
                                    onAddExpense = { editingExpense = null; showExpenseSheet = true },
                                    onEditExpense = { editingExpense = it; showExpenseSheet = true },
                                    onDuplicateExpense = { viewModel.duplicateExpense(it) },
                                    onShareExpense = { viewModel.shareExpenseSummary(context, it) },
                                    onDeleteExpense = { viewModel.deleteExpense(it) },
                                    onOpenRecurring = { navController.navigate(ClearSpendRoutes.RECURRING) }
                                )
                            }

                            composable(ClearSpendRoutes.FRIENDS) {
                                FriendsScreen(
                                    state = state,
                                    onAddFriend = { editingFriend = null; showFriendSheet = true },
                                    onEditFriend = { editingFriend = it; showFriendSheet = true },
                                    onDeleteFriend = { viewModel.deleteFriend(it) },
                                    onOpenFriendDetail = { id -> navController.navigate(ClearSpendRoutes.friendDetail(id)) },
                                    onGiveMoney = { id ->
                                        editingLedgerEntry = null
                                        ledgerInitialFriendId = id
                                        ledgerInitialType = LedgerEntryType.GIVE_MONEY
                                        showLedgerSheet = true
                                    },
                                    onReceiveMoney = { id ->
                                        editingLedgerEntry = null
                                        ledgerInitialFriendId = id
                                        ledgerInitialType = LedgerEntryType.RECEIVE_MONEY
                                        showLedgerSheet = true
                                    },
                                    onSettleFriend = { id ->
                                        settlementInitialFriendId = id
                                        showSettlementSheet = true
                                    },
                                    onOpenGroups = { navController.navigate(ClearSpendRoutes.GROUPS) }
                                )
                            }

                            composable(
                                route = ClearSpendRoutes.FRIEND_DETAIL,
                                arguments = listOf(navArgument("friendId") { type = NavType.LongType })
                            ) { entry ->
                                val friendId = entry.arguments?.getLong("friendId") ?: 0L
                                FriendDetailScreen(
                                    friendId = friendId,
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onEditFriend = { editingFriend = it; showFriendSheet = true },
                                    onDeleteFriend = { viewModel.deleteFriend(it) },
                                    onAddLedgerEntry = { fId, type ->
                                        editingLedgerEntry = null
                                        ledgerInitialFriendId = fId
                                        ledgerInitialType = type
                                        showLedgerSheet = true
                                    },
                                    onEditLedgerEntry = {
                                        editingLedgerEntry = it
                                        ledgerInitialFriendId = it.friendId
                                        ledgerInitialType = it.entryType
                                        showLedgerSheet = true
                                    },
                                    onDeleteLedgerEntry = { viewModel.deleteFriendLedgerEntry(it) },
                                    onRecordSettlement = { fId ->
                                        settlementInitialFriendId = fId
                                        showSettlementSheet = true
                                    },
                                    onDeleteSettlement = { viewModel.deleteSettlement(it) },
                                    onExportFriendPdf = { fId -> viewModel.shareFriendStatementPdf(context, fId) }
                                )
                            }

                            composable(ClearSpendRoutes.INSIGHTS) {
                                InsightsScreen(
                                    state = state,
                                    onExportMonthlyPdf = { viewModel.shareExpenseReportPdf(context, monthlyOnly = true) }
                                )
                            }

                            composable(ClearSpendRoutes.MORE) {
                                MoreScreen(
                                    state = state,
                                    onOpenIncome = { navController.navigate(ClearSpendRoutes.INCOME) },
                                    onOpenBudgets = { navController.navigate(ClearSpendRoutes.BUDGETS) },
                                    onOpenCalendar = { navController.navigate(ClearSpendRoutes.CALENDAR) },
                                    onOpenSearch = { navController.navigate(ClearSpendRoutes.SEARCH) },
                                    onOpenGoals = { navController.navigate(ClearSpendRoutes.GOALS) },
                                    onOpenGroups = { navController.navigate(ClearSpendRoutes.GROUPS) },
                                    onOpenRecurring = { navController.navigate(ClearSpendRoutes.RECURRING) },
                                    onOpenReminders = { navController.navigate(ClearSpendRoutes.REMINDERS) },
                                    onOpenBackup = { navController.navigate(ClearSpendRoutes.BACKUP) },
                                    onOpenSettings = { navController.navigate(ClearSpendRoutes.SETTINGS) },
                                    onOpenAbout = { navController.navigate(ClearSpendRoutes.ABOUT) }
                                )
                            }

                            composable(ClearSpendRoutes.GROUPS) {
                                GroupsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onCreateGroup = { n, d, f -> viewModel.createGroup(n, d, f) },
                                    onDeleteGroup = { viewModel.deleteGroup(it) },
                                    onAddGroupExpense = { viewModel.addGroupExpense(it) },
                                    onDeleteGroupExpense = { viewModel.deleteGroupExpense(it) },
                                    onSettleGroupAll = { viewModel.settleGroupAll(it) }
                                )
                            }

                            composable(ClearSpendRoutes.INCOME) {
                                IncomeScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onAddIncome = { editingIncome = null; showIncomeSheet = true },
                                    onEditIncome = { editingIncome = it; showIncomeSheet = true },
                                    onDeleteIncome = { viewModel.deleteIncome(it) }
                                )
                            }

                            composable(ClearSpendRoutes.BUDGETS) {
                                BudgetsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveBudget = { viewModel.saveBudget(it) },
                                    onDeleteBudget = { viewModel.deleteBudget(it) }
                                )
                            }

                            composable(ClearSpendRoutes.CALENDAR) {
                                CalendarScreen(state = state, onBack = { navController.popBackStack() })
                            }

                            composable(ClearSpendRoutes.SEARCH) {
                                GlobalSearchScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onOpenFriendDetail = { id -> navController.navigate(ClearSpendRoutes.friendDetail(id)) }
                                )
                            }

                            composable(ClearSpendRoutes.GOALS) {
                                SavingsGoalsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveGoal = { viewModel.saveGoal(it) },
                                    onDeleteGoal = { viewModel.deleteGoal(it) },
                                    onContribute = { id, amt, type, note -> viewModel.contributeToGoal(id, amt, type, note) }
                                )
                            }

                            composable(ClearSpendRoutes.RECURRING) {
                                RecurringScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveRecurring = { viewModel.saveRecurring(it) },
                                    onToggleRecurring = { viewModel.toggleRecurring(it) },
                                    onDeleteRecurring = { viewModel.deleteRecurring(it) },
                                    onRunDueNow = { viewModel.runDueRecurringNow() }
                                )
                            }

                            composable(ClearSpendRoutes.REMINDERS) {
                                RemindersScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onSaveReminder = { viewModel.saveReminder(it) },
                                    onToggleReminder = { viewModel.toggleReminderCompleted(it) },
                                    onDeleteReminder = { viewModel.deleteReminder(it) }
                                )
                            }

                            composable(ClearSpendRoutes.BACKUP) {
                                BackupExportScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onExportJson = { viewModel.exportBackupToUri(context, it) },
                                    onParseBackupJson = { uri, cb -> viewModel.parseBackupFromUri(context, uri, cb) },
                                    onConfirmRestore = { snap, replace -> viewModel.performRestore(snap, replace) {} },
                                    onExportCsv = { viewModel.exportCsvToUri(context, it) },
                                    onShareExpensePdf = { viewModel.shareExpenseReportPdf(context, monthlyOnly = false) },
                                    onShareMonthlyPdf = { viewModel.shareExpenseReportPdf(context, monthlyOnly = true) },
                                    onShareFriendPdf = { fId -> viewModel.shareFriendStatementPdf(context, fId) }
                                )
                            }

                            composable(ClearSpendRoutes.SETTINGS) {
                                SettingsScreen(
                                    state = state,
                                    onBack = { navController.popBackStack() },
                                    onUpdateProfile = { n, s -> viewModel.updateProfile(n, s) },
                                    onUpdateCurrency = { viewModel.updateCurrency(it) },
                                    onUpdateDateFormat = { viewModel.updateDateFormat(it) },
                                    onUpdateFirstDayOfWeek = { viewModel.updateFirstDayOfWeek(it) },
                                    onUpdateNotifications = { en, ba -> viewModel.updateNotifications(en, ba) },
                                    onUpdateThresholds = { viewModel.updateBudgetThresholds(it) },
                                    onSetPin = { viewModel.setAppPin(it) },
                                    onClearPin = { viewModel.clearAppPin() },
                                    onUpdateAppLock = { e, b, l, t -> viewModel.updateAppLockSettings(e, b, l, t) },
                                    onAddCategory = { n, t -> viewModel.addCustomCategory(n, "category", "#6658B5", t) },
                                    onDeleteCategory = { viewModel.deleteCustomCategory(it) },
                                    onAddPaymentMethod = { viewModel.addCustomPaymentMethod(it) },
                                    onRemovePaymentMethod = { viewModel.removeCustomPaymentMethod(it) },
                                    onOpenBackup = { navController.navigate(ClearSpendRoutes.BACKUP) },
                                    onOpenFriends = { navigateTopLevel(ClearSpendRoutes.FRIENDS) },
                                    onOpenAbout = { navController.navigate(ClearSpendRoutes.ABOUT) }
                                )
                            }

                            composable(ClearSpendRoutes.ABOUT) {
                                AboutClearSpendScreen(onBack = { navController.popBackStack() })
                            }
                        }
                    }
                }

                // Flagship Morphing Floating Action Menu overlay on top-level screens
                if (isMainTab) {
                    MorphingFloatingActionMenu(
                        expanded = fabExpanded,
                        onExpandedChange = { fabExpanded = it },
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(end = 18.dp, bottom = if (useNavRail) 20.dp else 94.dp),
                        actions = listOf(
                            ClearSpendMenuAction(
                                id = "add_expense",
                                label = "Add Expense",
                                subtitle = "Daily spend, bus fare, food",
                                icon = Icons.Rounded.ReceiptLong
                            ) {
                                editingExpense = null
                                showExpenseSheet = true
                            },
                            ClearSpendMenuAction(
                                id = "add_income",
                                label = "Add Income",
                                subtitle = "Pocket money, scholarship, work",
                                icon = Icons.Rounded.AccountBalanceWallet
                            ) {
                                editingIncome = null
                                showIncomeSheet = true
                            },
                            ClearSpendMenuAction(
                                id = "give_money",
                                label = "Give Money to Friend",
                                subtitle = "They will owe you",
                                icon = Icons.Rounded.ArrowUpward
                            ) {
                                editingLedgerEntry = null
                                ledgerInitialFriendId = null
                                ledgerInitialType = LedgerEntryType.GIVE_MONEY
                                showLedgerSheet = true
                            },
                            ClearSpendMenuAction(
                                id = "receive_money",
                                label = "Receive Money from Friend",
                                subtitle = "You borrowed or received",
                                icon = Icons.Rounded.ArrowDownward,
                                tint = ClearSpendColors.DeepRose
                            ) {
                                editingLedgerEntry = null
                                ledgerInitialFriendId = null
                                ledgerInitialType = LedgerEntryType.RECEIVE_MONEY
                                showLedgerSheet = true
                            },
                            ClearSpendMenuAction(
                                id = "record_settlement",
                                label = "Record Settlement",
                                subtitle = "Partial or full balance clearance",
                                icon = Icons.Rounded.Handshake
                            ) {
                                settlementInitialFriendId = null
                                showSettlementSheet = true
                            }
                        )
                    )
                }

                // Floating Confirmation Toast Banner
                SuccessConfirmationBanner(
                    message = toastMessage,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp)
                )
            }
        }
    }

    // --- Modal Bottom Sheets ---
    if (showExpenseSheet) {
        ExpenseEditorSheet(
            existing = editingExpense,
            categories = state.expenseCategories,
            paymentMethods = state.settings.allPaymentMethods,
            currencyCode = state.settings.currencyCode,
            dateFormat = state.settings.dateFormat,
            onDismiss = { showExpenseSheet = false; editingExpense = null },
            onAddCustomCategory = { name -> viewModel.addCustomCategory(name, "category", "#6658B5", "EXPENSE") },
            onSave = { exp, isEdit -> viewModel.saveExpense(exp, isEdit) }
        )
    }

    if (showIncomeSheet) {
        IncomeEditorSheet(
            existing = editingIncome,
            categories = state.incomeCategories,
            paymentMethods = state.settings.allPaymentMethods,
            currencyCode = state.settings.currencyCode,
            dateFormat = state.settings.dateFormat,
            onDismiss = { showIncomeSheet = false; editingIncome = null },
            onSave = { inc, isEdit -> viewModel.saveIncome(inc, isEdit) }
        )
    }

    if (showFriendSheet) {
        FriendEditorSheet(
            existing = editingFriend,
            onDismiss = { showFriendSheet = false; editingFriend = null },
            onSave = { friend, isEdit -> viewModel.saveFriend(friend, isEdit) }
        )
    }

    if (showLedgerSheet) {
        FriendLedgerEntrySheet(
            friends = state.friends,
            initialFriendId = ledgerInitialFriendId,
            initialEntryType = ledgerInitialType,
            existing = editingLedgerEntry,
            paymentMethods = state.settings.allPaymentMethods,
            currencyCode = state.settings.currencyCode,
            dateFormat = state.settings.dateFormat,
            onDismiss = { showLedgerSheet = false; editingLedgerEntry = null },
            onQuickAddFriend = { editingFriend = null; showFriendSheet = true },
            onSave = { entry, isEdit, createRem -> viewModel.saveFriendLedgerEntry(entry, isEdit, createRem) }
        )
    }

    if (showSettlementSheet) {
        SettlementSheet(
            friends = state.friends,
            friendBalances = state.friendBalances,
            initialFriendId = settlementInitialFriendId,
            paymentMethods = state.settings.allPaymentMethods,
            currencyCode = state.settings.currencyCode,
            onDismiss = { showSettlementSheet = false },
            onRecord = { viewModel.recordSettlement(it) }
        )
    }
}
