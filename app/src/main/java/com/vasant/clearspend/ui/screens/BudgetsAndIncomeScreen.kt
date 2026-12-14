package com.vasant.clearspend.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.*

@Composable
fun BudgetsScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onSaveBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (Long) -> Unit
) {
    val currency = state.settings.currencyCode
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var deletingBudget by remember { mutableStateOf<BudgetEntity?>(null) }

    val totalLimit = remember(state.budgetProgressList) { state.budgetProgressList.sumOf { it.budget.limitPaise } }
    val totalSpent = remember(state.budgetProgressList) { state.budgetProgressList.sumOf { it.spentPaise } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("budgets_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                    }
                    Column {
                        Text("Monthly Budgets", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                        Text("Overall, category, weekly & custom limits", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                }
                FilledTonalButton(
                    onClick = { editingBudget = null; showCreateSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ClearSpendColors.SoftIndigo,
                        contentColor = ClearSpendColors.PureWhite
                    ),
                    modifier = Modifier.testTag("add_budget_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        if (state.budgetProgressList.isNotEmpty()) {
            item {
                ClearSpendCard(modifier = Modifier.fillMaxWidth(), containerColor = ClearSpendColors.NavyInk) {
                    Text("Combined Active Budgets", style = MaterialTheme.typography.labelLarge, color = ClearSpendColors.Lavender)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Spent", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.PureWhite.copy(alpha = 0.7f))
                            Text(MoneyUtils.formatPaise(totalSpent, currency), style = MaterialTheme.typography.titleLarge, color = ClearSpendColors.SoftRose)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Limit", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.PureWhite.copy(alpha = 0.7f))
                            Text(MoneyUtils.formatPaise(totalLimit, currency), style = MaterialTheme.typography.titleLarge, color = ClearSpendColors.PureWhite)
                        }
                    }
                }
            }
        }

        if (state.budgetProgressList.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.TrackChanges,
                    title = "No Budgets Configured",
                    message = "Set an overall monthly budget or category limits (Food, Transport, Shopping) with 50% / 75% / 90% / 100% alert thresholds.",
                    actionLabel = "Create First Budget",
                    onAction = { editingBudget = null; showCreateSheet = true }
                )
            }
        } else {
            items(state.budgetProgressList, key = { it.budget.id }) { bp ->
                val barColor = when (bp.alertLevel) {
                    BudgetAlertLevel.EXCEEDED_100, BudgetAlertLevel.CRITICAL_90 -> ClearSpendColors.DeepRose
                    BudgetAlertLevel.WARNING_75 -> ClearSpendColors.WarmAmber
                    BudgetAlertLevel.INFO_50 -> ClearSpendColors.SoftRose
                    BudgetAlertLevel.NORMAL -> ClearSpendColors.SoftIndigo
                }
                val badgeBg = when (bp.alertLevel) {
                    BudgetAlertLevel.EXCEEDED_100, BudgetAlertLevel.CRITICAL_90 -> ClearSpendColors.RoseTint
                    BudgetAlertLevel.WARNING_75 -> ClearSpendColors.AmberTint
                    else -> ClearSpendColors.Lavender
                }
                val animProgress by animateFloatAsState(
                    targetValue = (bp.percentUsed / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(550, easing = FastOutSlowInEasing),
                    label = "budget_progress"
                )

                ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bp.budget.name, style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                            Text(
                                "${bp.budget.categoryName ?: "Overall"} • ${bp.budget.periodType.lowercase().replaceFirstChar { it.uppercase() }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ClearSpendColors.NeutralGrey
                            )
                        }
                        StatusPill("${bp.percentUsed}% used", badgeBg, barColor)
                        PremiumPopupMenu(
                            testTagPrefix = "budget_menu_${bp.budget.id}",
                            actions = listOf(
                                ClearSpendMenuAction("edit", "Edit Budget", Icons.Rounded.Edit) {
                                    editingBudget = bp.budget
                                    showCreateSheet = true
                                },
                                ClearSpendMenuAction("delete", "Delete Budget", Icons.Rounded.DeleteOutline, isDestructive = true) {
                                    deletingBudget = bp.budget
                                }
                            )
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { animProgress },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
                        color = barColor,
                        trackColor = ClearSpendColors.SurfaceWarm
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Spent: ${MoneyUtils.formatPaise(bp.spentPaise, currency)}", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NavyInk)
                        Text(
                            if (bp.remainingPaise >= 0) "Remaining: ${MoneyUtils.formatPaise(bp.remainingPaise, currency)}"
                            else "Exceeded by ${MoneyUtils.formatPaise(-bp.remainingPaise, currency)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (bp.remainingPaise >= 0) ClearSpendColors.SoftIndigo else ClearSpendColors.DeepRose
                        )
                    }
                    if (bp.triggeredThresholds.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Alert triggered: ${bp.triggeredThresholds.max()}% threshold reached",
                            style = MaterialTheme.typography.labelSmall,
                            color = barColor
                        )
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        BudgetEditorSheet(
            existing = editingBudget,
            categories = state.expenseCategories,
            currencyCode = currency,
            defaultThresholds = state.settings.defaultBudgetThresholds,
            onDismiss = { showCreateSheet = false },
            onSave = {
                onSaveBudget(it)
                showCreateSheet = false
            }
        )
    }

    deletingBudget?.let { b ->
        ConfirmDestructiveDialog(
            title = "Delete Budget?",
            message = "Remove '${b.name}'? Your expenses will not be affected.",
            onConfirm = { onDeleteBudget(b.id) },
            onDismiss = { deletingBudget = null }
        )
    }
}

@Composable
private fun BudgetEditorSheet(
    existing: BudgetEntity?,
    categories: List<CategoryEntity>,
    currencyCode: String,
    defaultThresholds: String,
    onDismiss: () -> Unit,
    onSave: (BudgetEntity) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val symbol = MoneyUtils.currencySpec(currencyCode).symbol
    val catOptions = remember(categories) { listOf("Overall (All Categories)") + categories.map { it.name } }
    val key = existing?.id ?: -1L
    var name by rememberSaveable(key) { mutableStateOf(existing?.name ?: "Monthly Budget") }
    var selectedCat by rememberSaveable(key) { mutableStateOf(existing?.categoryName ?: "Overall (All Categories)") }
    var limitText by rememberSaveable(key) { mutableStateOf(existing?.let { MoneyUtils.paiseToEditableString(it.limitPaise) } ?: "") }
    var period by rememberSaveable(key) { mutableStateOf(existing?.periodType ?: BudgetPeriod.MONTHLY) }
    var thresholds by rememberSaveable(key) { mutableStateOf(existing?.alertThresholds ?: defaultThresholds) }
    var error by remember { mutableStateOf<String?>(null) }

    ClearSpendModalSheet(
        title = if (existing == null) "Create Budget" else "Edit Budget",
        subtitle = "Stay ahead of spending limits",
        headerIcon = Icons.Rounded.TrackChanges,
        onDismiss = onDismiss,
        primaryActionLabel = "Save Budget",
        primaryActionIcon = Icons.Rounded.Check,
        primaryActionTestTag = "save_budget_button",
        errorMessage = error,
        onPrimaryAction = {
            val paise = MoneyUtils.parseRupeesToPaise(limitText)
            if (paise == null || paise <= 0L) {
                error = "Enter a valid budget limit."
                return@ClearSpendModalSheet
            }
            onSave(
                BudgetEntity(
                    id = existing?.id ?: 0,
                    name = name.trim().ifBlank { selectedCat },
                    categoryName = if (selectedCat.startsWith("Overall")) null else selectedCat,
                    limitPaise = paise,
                    periodType = period,
                    alertThresholds = thresholds.ifBlank { "50,75,90,100" },
                    isActive = true
                )
            )
        }
    ) {
        ClearSpendTextField(
            value = name,
            onValueChange = { name = it },
            label = "Budget Name",
            placeholder = "Monthly Food Limit",
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )
        ClearSpendTextField(
            value = limitText,
            onValueChange = { limitText = it; error = null },
            label = "Spending Limit ($currencyCode)",
            prefixText = "$symbol ",
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next,
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            isError = error != null
        )
        AnimatedDropdownMenu(
            label = "Scope",
            selectedItem = selectedCat,
            items = catOptions,
            itemLabel = { it },
            onItemSelected = { selectedCat = it }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(BudgetPeriod.MONTHLY to "Monthly", BudgetPeriod.WEEKLY to "Weekly", BudgetPeriod.CUSTOM to "Custom").forEach { (keyPeriod, label) ->
                FilterChip(
                    selected = period == keyPeriod,
                    onClick = { period = keyPeriod },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ClearSpendColors.SoftIndigo,
                        selectedLabelColor = ClearSpendColors.PureWhite,
                        containerColor = ClearSpendColors.PureWhite
                    )
                )
            }
        }
        ClearSpendTextField(
            value = thresholds,
            onValueChange = { thresholds = it },
            label = "Alert Thresholds (%)",
            placeholder = "50,75,90,100",
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
    }
}

@Composable
fun IncomeScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onAddIncome: () -> Unit,
    onEditIncome: (IncomeEntity) -> Unit,
    onDeleteIncome: (IncomeEntity) -> Unit
) {
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat
    var selectedCategory by remember { mutableStateOf("All") }
    var deletingIncome by remember { mutableStateOf<IncomeEntity?>(null) }

    val todayKey = DateUtils.dayKey(System.currentTimeMillis())
    val monthRange = remember(todayKey) { DateUtils.rangeForPreset(DateRangePreset.THIS_MONTH) }
    val lastMonthRange = remember(todayKey) { DateUtils.rangeForPreset(DateRangePreset.LAST_MONTH) }
    val thisMonthIncome = remember(state.incomes, monthRange) { state.incomes.filter { it.dateMillis in monthRange.first..monthRange.second }.sumOf { it.amountPaise } }
    val lastMonthIncome = remember(state.incomes, lastMonthRange) { state.incomes.filter { it.dateMillis in lastMonthRange.first..lastMonthRange.second }.sumOf { it.amountPaise } }

    val filtered = remember(state.incomes, selectedCategory) {
        if (selectedCategory == "All") state.incomes else state.incomes.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ClearSpendColors.WarmIvory).testTag("income_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                    }
                    Column {
                        Text("Income Manager", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                        Text("Pocket money, scholarships, freelancing & more", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                }
                FilledTonalButton(
                    onClick = onAddIncome,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = ClearSpendColors.SoftIndigo, contentColor = ClearSpendColors.PureWhite)
                ) { Text("Add") }
            }
        }

        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth(), containerColor = ClearSpendColors.Lavender) {
                Text("Total Income", style = MaterialTheme.typography.labelLarge, color = ClearSpendColors.DeepIndigo)
                Spacer(Modifier.height(4.dp))
                AnimatedMoneyText(state.dashboard.totalIncomePaise, currency, MaterialTheme.typography.displayMedium, ClearSpendColors.DeepIndigo)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("This Month: ${MoneyUtils.formatPaise(thisMonthIncome, currency)}", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NavyInk)
                    Text("Last Month: ${MoneyUtils.formatPaise(lastMonthIncome, currency)}", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == "All",
                        onClick = { selectedCategory = "All" },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ClearSpendColors.SoftIndigo, selectedLabelColor = ClearSpendColors.PureWhite, containerColor = ClearSpendColors.PureWhite)
                    )
                }
                items(state.incomeCategories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name },
                        label = { Text(cat.name) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ClearSpendColors.Lavender, selectedLabelColor = ClearSpendColors.DeepIndigo, containerColor = ClearSpendColors.PureWhite)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "No Income Entries",
                    message = "Track pocket money, scholarships, family allowances, part-time work, and freelance payouts.",
                    actionLabel = "Add Income",
                    onAction = onAddIncome
                )
            }
        } else {
            items(filtered, key = { it.id }) { inc ->
                ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        CategoryIconBadge(iconKey = inc.category, colorHex = "#6658B5")
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inc.title, style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                            Text(
                                "${inc.category}${if (inc.source.isNotBlank()) " • ${inc.source}" else ""} • ${DateUtils.formatDate(inc.dateMillis, dateFormat)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ClearSpendColors.NeutralGrey
                            )
                        }
                        Text(
                            "+${MoneyUtils.formatPaise(inc.amountPaise, currency)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ClearSpendColors.SoftIndigo
                        )
                        PremiumPopupMenu(
                            testTagPrefix = "income_menu_${inc.id}",
                            actions = listOf(
                                ClearSpendMenuAction("edit", "Edit", Icons.Rounded.Edit) { onEditIncome(inc) },
                                ClearSpendMenuAction("delete", "Delete", Icons.Rounded.DeleteOutline, isDestructive = true) { deletingIncome = inc }
                            )
                        )
                    }
                }
            }
        }
    }

    deletingIncome?.let { inc ->
        ConfirmDestructiveDialog(
            title = "Delete Income?",
            message = "Delete '${inc.title}' (${MoneyUtils.formatPaise(inc.amountPaise, currency)})?",
            onConfirm = { onDeleteIncome(inc) },
            onDismiss = { deletingIncome = null }
        )
    }
}
