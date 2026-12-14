package com.vasant.clearspend.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.DateRangePreset
import com.vasant.clearspend.util.DateUtils
import com.vasant.clearspend.util.MoneyUtils
import com.vasant.clearspend.worker.NotificationHelper

@Composable
fun GlobalSearchScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onOpenFriendDetail: (Long) -> Unit
) {
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat

    var query by rememberSaveable { mutableStateOf("") }
    var txTypeFilter by rememberSaveable { mutableStateOf("All") } // All, Expense, Income, Friend
    var methodFilter by rememberSaveable { mutableStateOf("All") }
    var statusFilter by rememberSaveable { mutableStateOf("All") } // All, PENDING, PARTIAL, SETTLED
    var categoryFilter by rememberSaveable { mutableStateOf("All") }
    var friendFilterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var dateRangePresetName by rememberSaveable { mutableStateOf(DateRangePreset.ALL_TIME.name) }
    var minAmtText by rememberSaveable { mutableStateOf("") }
    var maxAmtText by rememberSaveable { mutableStateOf("") }
    var showAdvancedFilters by rememberSaveable { mutableStateOf(false) }

    val dateRangePreset = remember(dateRangePresetName) {
        DateRangePreset.entries.firstOrNull { it.name == dateRangePresetName } ?: DateRangePreset.ALL_TIME
    }
    val todayKey = DateUtils.dayKey(System.currentTimeMillis())
    val dateRange = remember(dateRangePreset, todayKey, state.settings.firstDayOfWeek) {
        DateUtils.rangeForPreset(
            preset = dateRangePreset,
            nowMillis = System.currentTimeMillis(),
            firstDayOfWeek = state.settings.firstDayOfWeek
        )
    }

    val minPaise = remember(minAmtText) { MoneyUtils.parseRupeesToPaise(minAmtText) }
    val maxPaise = remember(maxAmtText) { MoneyUtils.parseRupeesToPaise(maxAmtText) }
    val friendsMap = remember(state.friends) { state.friends.associateBy { it.id } }

    val allCategoryNames = remember(state.categories, state.expenses, state.incomes) {
        buildList {
            add("All")
            addAll(
                (state.categories.map { it.name } +
                    state.expenses.map { it.categoryName } +
                    state.incomes.map { it.category })
                    .distinct()
                    .sorted()
            )
        }
    }

    val selectedFriendOption = remember(friendFilterId, friendsMap) {
        friendFilterId?.let { friendsMap[it] }
    }

    val activeAdvancedFilterCount = remember(
        methodFilter, statusFilter, categoryFilter, friendFilterId, dateRangePreset, minAmtText, maxAmtText
    ) {
        var count = 0
        if (methodFilter != "All") count++
        if (statusFilter != "All") count++
        if (categoryFilter != "All") count++
        if (friendFilterId != null) count++
        if (dateRangePreset != DateRangePreset.ALL_TIME) count++
        if (minAmtText.isNotBlank()) count++
        if (maxAmtText.isNotBlank()) count++
        count
    }

    data class SearchResultItem(
        val key: String,
        val title: String,
        val subtitle: String,
        val amountPaise: Long,
        val badge: String,
        val isPositive: Boolean,
        val dateMillis: Long,
        val friendId: Long? = null
    )

    val results = remember(
        state,
        query,
        txTypeFilter,
        methodFilter,
        statusFilter,
        categoryFilter,
        friendFilterId,
        dateRange,
        minPaise,
        maxPaise
    ) {
        val q = query.trim()
        val list = mutableListOf<SearchResultItem>()
        val (rangeStart, rangeEnd) = dateRange

        if ((txTypeFilter == "All" || txTypeFilter == "Expense") && friendFilterId == null) {
            state.expenses.filter { e ->
                val mQ = q.isEmpty() || e.title.contains(q, true) || e.categoryName.contains(q, true) ||
                    e.notes.contains(q, true) || e.description.contains(q, true) || e.tags.contains(q, true)
                val mCat = categoryFilter == "All" || e.categoryName.equals(categoryFilter, ignoreCase = true)
                val mMethod = methodFilter == "All" || e.paymentMethod == methodFilter
                val mDate = e.dateMillis in rangeStart..rangeEnd
                val mMin = minPaise == null || e.amountPaise >= minPaise
                val mMax = maxPaise == null || e.amountPaise <= maxPaise
                mQ && mCat && mMethod && mDate && mMin && mMax
            }.forEach { e ->
                list.add(
                    SearchResultItem(
                        key = "exp_${e.id}",
                        title = e.title,
                        subtitle = "${e.categoryName} • ${e.paymentMethod} • ${DateUtils.formatDate(e.dateMillis, dateFormat)}",
                        amountPaise = e.amountPaise,
                        badge = "Expense",
                        isPositive = false,
                        dateMillis = e.dateMillis
                    )
                )
            }
        }

        if ((txTypeFilter == "All" || txTypeFilter == "Income") && friendFilterId == null) {
            state.incomes.filter { i ->
                val mQ = q.isEmpty() || i.title.contains(q, true) || i.category.contains(q, true) ||
                    i.source.contains(q, true) || i.notes.contains(q, true)
                val mCat = categoryFilter == "All" || i.category.equals(categoryFilter, ignoreCase = true)
                val mMethod = methodFilter == "All" || i.paymentMethod == methodFilter
                val mDate = i.dateMillis in rangeStart..rangeEnd
                val mMin = minPaise == null || i.amountPaise >= minPaise
                val mMax = maxPaise == null || i.amountPaise <= maxPaise
                mQ && mCat && mMethod && mDate && mMin && mMax
            }.forEach { i ->
                list.add(
                    SearchResultItem(
                        key = "inc_${i.id}",
                        title = i.title,
                        subtitle = "${i.category} • ${i.paymentMethod} • ${DateUtils.formatDate(i.dateMillis, dateFormat)}",
                        amountPaise = i.amountPaise,
                        badge = "Income",
                        isPositive = true,
                        dateMillis = i.dateMillis
                    )
                )
            }
        }

        if ((txTypeFilter == "All" || txTypeFilter == "Friend") && categoryFilter == "All") {
            state.ledgerEntries.filter { l ->
                val fName = friendsMap[l.friendId]?.name.orEmpty()
                val mQ = q.isEmpty() || fName.contains(q, true) || l.description.contains(q, true) || l.notes.contains(q, true)
                val mFriend = friendFilterId == null || l.friendId == friendFilterId
                val mMethod = methodFilter == "All" || l.paymentMethod == methodFilter
                val mStatus = statusFilter == "All" || l.status == statusFilter
                val mDate = l.dateMillis in rangeStart..rangeEnd
                val mMin = minPaise == null || l.amountPaise >= minPaise
                val mMax = maxPaise == null || l.amountPaise <= maxPaise
                mQ && mFriend && mMethod && mStatus && mDate && mMin && mMax
            }.forEach { l ->
                val fName = friendsMap[l.friendId]?.name ?: "Friend"
                list.add(
                    SearchResultItem(
                        key = "led_${l.id}",
                        title = "$fName • ${l.description}",
                        subtitle = "${l.status} • ${l.paymentMethod} • ${DateUtils.formatDate(l.dateMillis, dateFormat)}",
                        amountPaise = l.amountPaise,
                        badge = "Friend",
                        isPositive = l.entryType == LedgerEntryType.GIVE_MONEY || l.entryType == LedgerEntryType.EXPENSE_FOR_FRIEND,
                        dateMillis = l.dateMillis,
                        friendId = l.friendId
                    )
                )
            }
        }

        list.sortedByDescending { it.dateMillis }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("global_search_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                    }
                    Text("Global Search", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                }
                TextButton(
                    onClick = {
                        query = ""
                        txTypeFilter = "All"
                        methodFilter = "All"
                        statusFilter = "All"
                        categoryFilter = "All"
                        friendFilterId = null
                        dateRangePresetName = DateRangePreset.ALL_TIME.name
                        minAmtText = ""
                        maxAmtText = ""
                    },
                    modifier = Modifier.testTag("global_search_reset")
                ) { Text("Reset", color = ClearSpendColors.SoftIndigo) }
            }
        }

        item {
            ClearSpendTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search titles, notes, friends, categories...",
                leadingIcon = Icons.Rounded.Search,
                imeAction = ImeAction.Search,
                testTag = "global_search_input"
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(listOf("All", "Expense", "Income", "Friend")) { t ->
                        FilterChip(
                            selected = txTypeFilter == t,
                            onClick = { txTypeFilter = t },
                            label = { Text(t) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ClearSpendColors.SoftIndigo,
                                selectedLabelColor = ClearSpendColors.PureWhite,
                                containerColor = ClearSpendColors.PureWhite
                            )
                        )
                    }
                }
                BadgedBox(
                    badge = {
                        if (activeAdvancedFilterCount > 0) {
                            Badge(containerColor = ClearSpendColors.SoftIndigo, contentColor = ClearSpendColors.PureWhite) {
                                Text("$activeAdvancedFilterCount")
                            }
                        }
                    }
                ) {
                    IconButton(
                        onClick = { showAdvancedFilters = !showAdvancedFilters },
                        modifier = Modifier.testTag("global_search_toggle_filters")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Toggle filters",
                            tint = if (showAdvancedFilters || activeAdvancedFilterCount > 0) ClearSpendColors.SoftIndigo else ClearSpendColors.NeutralGrey
                        )
                    }
                }
            }
        }

        if (showAdvancedFilters) {
            item {
                ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Date Range", style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                DateRangePreset.ALL_TIME,
                                DateRangePreset.TODAY,
                                DateRangePreset.THIS_WEEK,
                                DateRangePreset.THIS_MONTH,
                                DateRangePreset.LAST_MONTH,
                                DateRangePreset.THIS_YEAR
                            )
                        ) { preset ->
                            FilterChip(
                                selected = dateRangePreset == preset,
                                onClick = { dateRangePresetName = preset.name },
                                label = { Text(preset.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ClearSpendColors.Lavender,
                                    selectedLabelColor = ClearSpendColors.DeepIndigo,
                                    containerColor = ClearSpendColors.WarmIvory
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Category, Friend & Amount Filters", style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                    Spacer(Modifier.height(10.dp))

                    AnimatedDropdownMenu(
                        label = "Category (Expense / Income)",
                        selectedItem = categoryFilter,
                        items = allCategoryNames,
                        itemLabel = { it },
                        onItemSelected = { categoryFilter = it }
                    )

                    if (state.friends.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        AnimatedDropdownMenu(
                            label = "Friend (Ledger)",
                            selectedItem = selectedFriendOption,
                            items = listOf<FriendEntity?>(null) + state.friends,
                            itemLabel = { it?.name ?: "All Friends" },
                            onItemSelected = { friendFilterId = it?.id }
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ClearSpendTextField(
                            value = minAmtText,
                            onValueChange = { minAmtText = it },
                            label = "Min Amount",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                        ClearSpendTextField(
                            value = maxAmtText,
                            onValueChange = { maxAmtText = it },
                            label = "Max Amount",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    AnimatedDropdownMenu(
                        label = "Payment Method",
                        selectedItem = methodFilter,
                        items = listOf("All") + state.settings.allPaymentMethods,
                        itemLabel = { it },
                        onItemSelected = { methodFilter = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    AnimatedDropdownMenu(
                        label = "Settlement Status (Friends)",
                        selectedItem = statusFilter,
                        items = listOf("All", LedgerStatus.PENDING, LedgerStatus.PARTIAL, LedgerStatus.SETTLED),
                        itemLabel = { it },
                        onItemSelected = { statusFilter = it }
                    )
                }
            }
        }

        item {
            Text(
                "${results.size} result(s) found",
                style = MaterialTheme.typography.labelMedium,
                color = ClearSpendColors.NeutralGrey
            )
        }

        if (results.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.SearchOff,
                    title = "No Matches Found",
                    message = "Try a different keyword or reset active filters."
                )
            }
        } else {
            items(results, key = { it.key }) { item ->
                ClearSpendCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    onClick = item.friendId?.let { fId -> { onOpenFriendDetail(fId) } }
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                MoneyUtils.formatPaise(item.amountPaise, currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (item.isPositive) ClearSpendColors.SoftIndigo else ClearSpendColors.DeepRose
                            )
                            StatusPill(
                                item.badge,
                                if (item.isPositive) ClearSpendColors.Lavender else ClearSpendColors.RoseTint,
                                if (item.isPositive) ClearSpendColors.DeepIndigo else ClearSpendColors.DeepRose
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavingsGoalsScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onSaveGoal: (SavingsGoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onContribute: (Long, Long, String, String) -> Unit
) {
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat
    var showGoalSheet by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("savings_goals_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                    }
                    Column {
                        Text("Savings Goals", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                        Text("Laptop, college, trip & emergency funds", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                }
                FilledTonalButton(
                    onClick = { showGoalSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ClearSpendColors.SoftIndigo,
                        contentColor = ClearSpendColors.PureWhite
                    ),
                    modifier = Modifier.testTag("new_savings_goal_button")
                ) { Text("New") }
            }
        }

        if (state.savingsGoals.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.Savings,
                    title = "No Savings Goals Yet",
                    message = "Create a goal for a new laptop, semester fees, or a trip and track deposits & withdrawals.",
                    actionLabel = "Create Savings Goal",
                    onAction = { showGoalSheet = true }
                )
            }
        } else {
            items(state.savingsGoals, key = { it.id }) { goal ->
                val pct = if (goal.targetAmountPaise > 0) ((goal.currentSavedPaise * 100L) / goal.targetAmountPaise).toInt().coerceIn(0, 100) else 0
                val animProgress by animateFloatAsState(
                    targetValue = pct / 100f,
                    animationSpec = tween(550, easing = FastOutSlowInEasing),
                    label = "goal_progress"
                )
                val recentContribs = remember(state.goalContributions, goal.id) {
                    state.goalContributions.filter { it.goalId == goal.id }.take(3)
                }

                ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.name, style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                            goal.targetDateMillis?.let {
                                Text("Target: ${DateUtils.formatDate(it, dateFormat)}", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                            }
                        }
                        StatusPill("$pct%", ClearSpendColors.Lavender, ClearSpendColors.DeepIndigo)
                        IconButton(onClick = { deletingGoal = goal }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = ClearSpendColors.DeepRose, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { animProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(50)),
                        color = ClearSpendColors.SoftIndigo,
                        trackColor = ClearSpendColors.SurfaceWarm
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Saved: ${MoneyUtils.formatPaise(goal.currentSavedPaise, currency)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ClearSpendColors.SoftIndigo
                        )
                        Text(
                            "Goal: ${MoneyUtils.formatPaise(goal.targetAmountPaise, currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ClearSpendColors.NeutralGrey
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { contributingGoal = goal },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.Lavender, contentColor = ClearSpendColors.DeepIndigo)
                    ) { Text("Add / Withdraw Funds") }

                    if (recentContribs.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        recentContribs.forEach { c ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${if (c.type == GoalContributionType.DEPOSIT) "Deposit" else "Withdraw"}${if (c.notes.isNotBlank()) " • ${c.notes}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClearSpendColors.NeutralGrey
                                )
                                Text(
                                    "${if (c.type == GoalContributionType.DEPOSIT) "+" else "-"}${MoneyUtils.formatPaise(c.amountPaise, currency)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (c.type == GoalContributionType.DEPOSIT) ClearSpendColors.SoftIndigo else ClearSpendColors.DeepRose
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalSheet) {
        var name by rememberSaveable { mutableStateOf("") }
        var targetText by rememberSaveable { mutableStateOf("") }
        var notes by rememberSaveable { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        ClearSpendModalSheet(
            title = "New Savings Goal",
            subtitle = "Set a target and track your deposits",
            headerIcon = Icons.Rounded.Savings,
            onDismiss = { showGoalSheet = false },
            primaryActionLabel = "Create Goal",
            primaryActionIcon = Icons.Rounded.Check,
            primaryActionTestTag = "save_goal_button",
            errorMessage = errorMessage,
            onPrimaryAction = {
                val target = MoneyUtils.parseRupeesToPaise(targetText)
                when {
                    name.isBlank() -> errorMessage = "Please enter a goal name."
                    target == null || target <= 0L -> errorMessage = "Enter a valid target amount greater than 0."
                    else -> {
                        onSaveGoal(SavingsGoalEntity(name = name.trim(), targetAmountPaise = target, notes = notes.trim()))
                        showGoalSheet = false
                    }
                }
            }
        ) {
            ClearSpendTextField(
                value = name,
                onValueChange = { name = it; errorMessage = null },
                label = "Goal Name",
                placeholder = "New Laptop, Trip, Emergency Fund...",
                imeAction = ImeAction.Next,
                testTag = "goal_name_input"
            )
            ClearSpendTextField(
                value = targetText,
                onValueChange = { targetText = it; errorMessage = null },
                label = "Target Amount ($currency)",
                prefixText = MoneyUtils.currencySpec(currency).symbol,
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next,
                testTag = "goal_target_input"
            )
            ClearSpendTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (Optional)",
                singleLine = false,
                maxLines = 3,
                imeAction = ImeAction.Done
            )
        }
    }

    contributingGoal?.let { goal ->
        var amountText by rememberSaveable(goal.id) { mutableStateOf("") }
        var type by rememberSaveable(goal.id) { mutableStateOf(GoalContributionType.DEPOSIT) }
        var note by rememberSaveable(goal.id) { mutableStateOf("") }
        var errorMessage by remember(goal.id) { mutableStateOf<String?>(null) }

        ClearSpendModalSheet(
            title = goal.name,
            subtitle = "Currently saved: ${MoneyUtils.formatPaise(goal.currentSavedPaise, currency)}",
            headerIcon = Icons.Rounded.AccountBalanceWallet,
            onDismiss = { contributingGoal = null },
            primaryActionLabel = if (type == GoalContributionType.DEPOSIT) "Deposit Funds" else "Withdraw Funds",
            primaryActionIcon = Icons.Rounded.Check,
            primaryActionColor = if (type == GoalContributionType.DEPOSIT) ClearSpendColors.SoftIndigo else ClearSpendColors.DeepRose,
            primaryActionTestTag = "confirm_goal_contribution_button",
            errorMessage = errorMessage,
            onPrimaryAction = {
                val paise = MoneyUtils.parseRupeesToPaise(amountText)
                when {
                    paise == null || paise <= 0L -> errorMessage = "Enter a valid amount greater than 0."
                    type == GoalContributionType.WITHDRAW && paise > goal.currentSavedPaise ->
                        errorMessage = "Cannot withdraw more than your saved amount (${MoneyUtils.formatPaise(goal.currentSavedPaise, currency)})."
                    else -> {
                        onContribute(goal.id, paise, type, note.trim())
                        contributingGoal = null
                    }
                }
            }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = type == GoalContributionType.DEPOSIT,
                    onClick = { type = GoalContributionType.DEPOSIT; errorMessage = null },
                    label = { Text("Deposit") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ClearSpendColors.Lavender,
                        selectedLabelColor = ClearSpendColors.DeepIndigo,
                        containerColor = ClearSpendColors.WarmIvory
                    )
                )
                FilterChip(
                    selected = type == GoalContributionType.WITHDRAW,
                    onClick = { type = GoalContributionType.WITHDRAW; errorMessage = null },
                    label = { Text("Withdraw") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ClearSpendColors.RoseTint,
                        selectedLabelColor = ClearSpendColors.DeepRose,
                        containerColor = ClearSpendColors.WarmIvory
                    )
                )
            }
            ClearSpendTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMessage = null },
                label = "Amount ($currency)",
                prefixText = MoneyUtils.currencySpec(currency).symbol,
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next,
                testTag = "goal_contribution_amount_input"
            )
            ClearSpendTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (Optional)",
                imeAction = ImeAction.Done
            )
        }
    }

    deletingGoal?.let { g ->
        ConfirmDestructiveDialog(
            title = "Delete Goal '${g.name}'?",
            message = "This removes the goal and its contribution history.",
            onConfirm = { onDeleteGoal(g.id) },
            onDismiss = { deletingGoal = null }
        )
    }
}

@Composable
fun RecurringScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onSaveRecurring: (RecurringTransactionEntity) -> Unit,
    onToggleRecurring: (RecurringTransactionEntity) -> Unit,
    onDeleteRecurring: (Long) -> Unit,
    onRunDueNow: () -> Unit
) {
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat
    var showAddSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("recurring_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                    }
                    Column {
                        Text("Recurring Expenses", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                        Text("Idempotent daily, weekly & monthly rules", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                }
                FilledTonalButton(
                    onClick = { showAddSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ClearSpendColors.SoftIndigo,
                        contentColor = ClearSpendColors.PureWhite
                    ),
                    modifier = Modifier.testTag("add_recurring_button")
                ) { Text("Add") }
            }
        }

        item {
            OutlinedButton(
                onClick = onRunDueNow,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Check & Post Due Schedules Now", color = ClearSpendColors.SoftIndigo)
            }
        }

        if (state.recurringTransactions.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.Repeat,
                    title = "No Recurring Rules",
                    message = "Automate daily college bus fare, monthly mobile recharge, or subscriptions with zero duplicates.",
                    actionLabel = "Create Recurring Rule",
                    onAction = { showAddSheet = true }
                )
            }
        } else {
            items(state.recurringTransactions, key = { it.id }) { item ->
                ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                            Text(
                                "${MoneyUtils.formatPaise(item.amountPaise, currency)} • ${item.frequency} • ${item.categoryName} • ${item.paymentMethod}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ClearSpendColors.SoftIndigo
                            )
                            Text("Next due: ${DateUtils.formatDate(item.nextDueDateMillis, dateFormat)}", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                        }
                        Switch(
                            checked = item.isActive,
                            onCheckedChange = { onToggleRecurring(item) },
                            colors = SwitchDefaults.colors(checkedTrackColor = ClearSpendColors.SoftIndigo)
                        )
                        IconButton(onClick = { onDeleteRecurring(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ClearSpendColors.DeepRose)
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val cats = remember(state.expenseCategories) {
            state.expenseCategories.map { it.name }.ifEmpty { listOf("Transport", "Mobile Recharge", "Internet", "Other") }
        }
        val methods = state.settings.allPaymentMethods
        var title by rememberSaveable { mutableStateOf("") }
        var amountText by rememberSaveable { mutableStateOf("") }
        var category by rememberSaveable { mutableStateOf(cats.first()) }
        var frequency by rememberSaveable { mutableStateOf(RecurringFrequency.MONTHLY) }
        var method by rememberSaveable { mutableStateOf(methods.firstOrNull() ?: "UPI") }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        ClearSpendModalSheet(
            title = "Add Recurring Expense",
            subtitle = "Auto-logs on schedule with duplicate protection",
            headerIcon = Icons.Rounded.Repeat,
            onDismiss = { showAddSheet = false },
            primaryActionLabel = "Save Schedule",
            primaryActionIcon = Icons.Rounded.Check,
            primaryActionTestTag = "save_recurring_button",
            errorMessage = errorMessage,
            onPrimaryAction = {
                val paise = MoneyUtils.parseRupeesToPaise(amountText)
                when {
                    title.isBlank() -> errorMessage = "Please enter a title for the recurring expense."
                    paise == null || paise <= 0L -> errorMessage = "Enter a valid amount greater than 0."
                    else -> {
                        onSaveRecurring(
                            RecurringTransactionEntity(
                                title = title.trim(),
                                amountPaise = paise,
                                categoryName = category,
                                paymentMethod = method,
                                frequency = frequency,
                                nextDueDateMillis = DateUtils.nextDueDate(System.currentTimeMillis(), frequency)
                            )
                        )
                        showAddSheet = false
                    }
                }
            }
        ) {
            ClearSpendTextField(
                value = title,
                onValueChange = { title = it; errorMessage = null },
                label = "Title",
                placeholder = "Daily bus fare, Mobile Recharge...",
                imeAction = ImeAction.Next,
                testTag = "recurring_title_input"
            )
            ClearSpendTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMessage = null },
                label = "Amount ($currency)",
                prefixText = MoneyUtils.currencySpec(currency).symbol,
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
                testTag = "recurring_amount_input"
            )
            AnimatedDropdownMenu(
                label = "Category",
                selectedItem = category,
                items = cats,
                itemLabel = { it },
                onItemSelected = { category = it }
            )
            AnimatedDropdownMenu(
                label = "Payment Method",
                selectedItem = method,
                items = methods,
                itemLabel = { it },
                onItemSelected = { method = it }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(RecurringFrequency.DAILY, RecurringFrequency.WEEKLY, RecurringFrequency.MONTHLY).forEach { freq ->
                    FilterChip(
                        selected = frequency == freq,
                        onClick = { frequency = freq },
                        label = { Text(freq.lowercase().replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.SoftIndigo,
                            selectedLabelColor = ClearSpendColors.PureWhite,
                            containerColor = ClearSpendColors.WarmIvory
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit,
    onSaveReminder: (ReminderEntity) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit
) {
    val context = LocalContext.current
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    var showAddSheet by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPerm = granted
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("reminders_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                    }
                    Column {
                        Text("Reminders", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                        Text("Repayments, dues & custom alerts", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                }
                FilledTonalButton(
                    onClick = { showAddSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ClearSpendColors.SoftIndigo,
                        contentColor = ClearSpendColors.PureWhite
                    ),
                    modifier = Modifier.testTag("add_reminder_button")
                ) { Text("Add") }
            }
        }

        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                ClearSpendCard(modifier = Modifier.fillMaxWidth(), containerColor = ClearSpendColors.AmberTint) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Notifications", style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                            Text("Allow Android alerts for repayment dues & budget warnings.", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                        }
                        TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Allow", color = ClearSpendColors.SoftIndigo)
                        }
                    }
                }
            }
        }

        if (state.reminders.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "No Reminders Set",
                    message = "Create private personal reminders for repayments, college fees, or recharge dates. ClearSpend never sends messages to your contacts.",
                    actionLabel = "Add Reminder",
                    onAction = { showAddSheet = true }
                )
            }
        } else {
            items(state.reminders, key = { it.id }) { rem ->
                ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = rem.isCompleted,
                            onCheckedChange = { onToggleReminder(rem) },
                            colors = CheckboxDefaults.colors(checkedColor = ClearSpendColors.SoftIndigo)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rem.title, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                            if (rem.message.isNotBlank()) {
                                Text(rem.message, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                            }
                            Text(
                                "${rem.type.replace("_", " ")} • Due ${DateUtils.formatDate(rem.dueDateMillis, dateFormat)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClearSpendColors.WarmAmber
                            )
                        }
                        rem.amountPaise?.let {
                            Text(MoneyUtils.formatPaise(it, currency), style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.SoftIndigo)
                        }
                        IconButton(onClick = { onDeleteReminder(rem.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ClearSpendColors.DeepRose, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        var title by rememberSaveable { mutableStateOf("") }
        var message by rememberSaveable { mutableStateOf("") }
        var type by rememberSaveable { mutableStateOf(ReminderType.CUSTOM) }
        var amountText by rememberSaveable { mutableStateOf("") }
        var dueMillis by rememberSaveable { mutableStateOf(System.currentTimeMillis() + 86_400_000L) }
        var showDatePicker by remember { mutableStateOf(false) }
        var errorMessage by remember { mutableStateOf<String?>(null) }

        ClearSpendModalSheet(
            title = "New Reminder",
            subtitle = "Private on-device alert for dues & repayments",
            headerIcon = Icons.Rounded.NotificationsActive,
            onDismiss = { showAddSheet = false },
            primaryActionLabel = "Save Reminder",
            primaryActionIcon = Icons.Rounded.Check,
            primaryActionTestTag = "save_reminder_button",
            errorMessage = errorMessage,
            onPrimaryAction = {
                val parsedAmount = if (amountText.isBlank()) null else MoneyUtils.parseRupeesToPaise(amountText)
                when {
                    title.isBlank() -> errorMessage = "Please enter a reminder title."
                    amountText.isNotBlank() && (parsedAmount == null || parsedAmount <= 0L) ->
                        errorMessage = "Enter a valid positive amount or leave it blank."
                    else -> {
                        onSaveReminder(
                            ReminderEntity(
                                title = title.trim(),
                                message = message.trim(),
                                type = type,
                                dueDateMillis = dueMillis,
                                amountPaise = parsedAmount
                            )
                        )
                        showAddSheet = false
                    }
                }
            }
        ) {
            ClearSpendTextField(
                value = title,
                onValueChange = { title = it; errorMessage = null },
                label = "Title",
                placeholder = "Semester fee due, Rahul repayment...",
                imeAction = ImeAction.Next,
                testTag = "reminder_title_input"
            )
            ClearSpendTextField(
                value = message,
                onValueChange = { message = it },
                label = "Details (Optional)",
                singleLine = false,
                maxLines = 3,
                imeAction = ImeAction.Next
            )
            ClearSpendTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMessage = null },
                label = "Amount (Optional)",
                prefixText = MoneyUtils.currencySpec(currency).symbol,
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            )
            AnimatedDropdownMenu(
                label = "Reminder Type",
                selectedItem = type,
                items = listOf(ReminderType.FRIEND_REPAYMENT, ReminderType.PAYMENT_DUE, ReminderType.BUDGET_ALERT, ReminderType.RECURRING, ReminderType.CUSTOM),
                itemLabel = { it.replace("_", " ") },
                onItemSelected = { type = it }
            )
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ClearSpendColors.BorderSand)
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Due Date: ${DateUtils.formatDate(dueMillis, dateFormat)}", color = ClearSpendColors.NavyInk)
            }
        }

        if (showDatePicker) {
            val dp = rememberDatePickerState(
                initialSelectedDateMillis = DateUtils.localMillisToUtcPickerMillis(dueMillis)
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            dp.selectedDateMillis?.let { utcSelected ->
                                dueMillis = DateUtils.utcPickerMillisToLocalDate(utcSelected, preserveTimeFromMillis = dueMillis)
                            }
                            showDatePicker = false
                        }
                    ) { Text("Set", color = ClearSpendColors.SoftIndigo) }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
            ) { DatePicker(state = dp) }
        }
    }
}
