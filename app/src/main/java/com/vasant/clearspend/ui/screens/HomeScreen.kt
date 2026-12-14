package com.vasant.clearspend.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.R
import com.vasant.clearspend.data.local.ExpenseEntity
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.*
import java.util.Calendar

@Composable
fun HomeScreen(
    state: ClearSpendUiState,
    onSelectRange: (DateRangePreset) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenFriendDetail: (Long) -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenIncome: () -> Unit,
    onOpenReminders: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddIncome: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDuplicateExpense: (ExpenseEntity) -> Unit,
    onShareExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat
    var inspectingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var deletingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val rangePresets = listOf(
        DateRangePreset.TODAY,
        DateRangePreset.THIS_WEEK,
        DateRangePreset.THIS_MONTH,
        DateRangePreset.LAST_MONTH,
        DateRangePreset.THIS_YEAR,
        DateRangePreset.ALL_TIME
    )

    // Keyed on dayKey so date ranges automatically roll over cleanly across midnight
    val todayKey = DateUtils.dayKey(System.currentTimeMillis())

    // Weekly spending 7-day bars from real database expenses
    val weeklyBars = remember(state.expenses, todayKey) {
        val cal = Calendar.getInstance()
        val days = mutableListOf<Pair<String, Long>>()
        for (i in 6 downTo 0) {
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -i) }
            val start = DateUtils.startOfDay(dayCal.timeInMillis)
            val end = DateUtils.endOfDay(dayCal.timeInMillis)
            val label = DateUtils.formatDate(dayCal.timeInMillis, "EEE").take(2)
            val sum = state.expenses.filter { it.dateMillis in start..end }.sumOf { it.amountPaise }
            days.add(label to sum)
        }
        days
    }

    // Top spending categories for current month
    val monthRange = remember(todayKey) { DateUtils.rangeForPreset(DateRangePreset.THIS_MONTH) }
    val topCategories = remember(state.expenses, state.categories, monthRange) {
        val monthExpenses = state.expenses.filter { it.dateMillis in monthRange.first..monthRange.second }
        val total = monthExpenses.sumOf { it.amountPaise }.coerceAtLeast(1L)
        monthExpenses.groupBy { it.categoryName }
            .map { (catName, list) ->
                val amt = list.sumOf { it.amountPaise }
                val catMeta = state.categories.firstOrNull { it.name == catName }
                Triple(catName, amt, Triple(catMeta?.iconKey ?: "category", catMeta?.colorHex ?: "#6658B5", (amt * 100L / total).toInt()))
            }
            .sortedByDescending { it.second }
            .take(4)
    }

    val upcomingReminders = remember(state.reminders) {
        state.reminders.filter { !it.isCompleted && it.isEnabled }.take(3)
    }

    val pendingFriends = remember(state.friends, state.friendBalances) {
        state.friends
            .mapNotNull { f -> state.friendBalances[f.id]?.let { f to it } }
            .filter { it.second.netBalancePaise != 0L }
            .sortedByDescending { kotlin.math.abs(it.second.netBalancePaise) }
            .take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ClearSpend",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClearSpendColors.SoftIndigo
                    )
                    Text(
                        text = "Hello, ${state.settings.profileName}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ClearSpendColors.NavyInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onOpenCalendar,
                        shape = CircleShape,
                        color = ClearSpendColors.PureWhite,
                        border = androidx.compose.foundation.BorderStroke(1.dp, ClearSpendColors.BorderSand),
                        modifier = Modifier.size(48.dp).testTag("home_calendar_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = "Calendar view", tint = ClearSpendColors.NavyInk, modifier = Modifier.size(20.dp))
                        }
                    }
                    Surface(
                        onClick = onOpenSearch,
                        shape = CircleShape,
                        color = ClearSpendColors.PureWhite,
                        border = androidx.compose.foundation.BorderStroke(1.dp, ClearSpendColors.BorderSand),
                        modifier = Modifier.size(48.dp).testTag("home_search_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Search, contentDescription = "Global search", tint = ClearSpendColors.NavyInk, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Date Range Filter Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rangePresets) { preset ->
                    val selected = state.selectedDateRange == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectRange(preset) },
                        label = { Text(preset.label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.SoftIndigo,
                            selectedLabelColor = ClearSpendColors.PureWhite,
                            containerColor = ClearSpendColors.PureWhite,
                            labelColor = ClearSpendColors.NavyInk
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ClearSpendColors.BorderSand,
                            selectedBorderColor = ClearSpendColors.SoftIndigo
                        )
                    )
                }
            }
        }

        if (state.isLoading) {
            item { ClearSpendSkeletonCard() }
            item { ClearSpendSkeletonCard() }
        } else {
            // Hero Available Balance + Income / Spent / Cash in Hand Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = ClearSpendColors.NavyInk,
                    shadowElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Available Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = ClearSpendColors.Lavender
                            )
                            StatusPill(
                                text = state.selectedDateRange.label,
                                backgroundColor = ClearSpendColors.SoftIndigo,
                                contentColor = ClearSpendColors.PureWhite
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        AnimatedMoneyText(
                            amountPaise = state.dashboard.availableBalancePaise,
                            currencyCode = currency,
                            style = MaterialTheme.typography.displayLarge,
                            color = ClearSpendColors.PureWhite
                        )
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = ClearSpendColors.PureWhite.copy(alpha = 0.14f))
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeroMetricItem(
                                label = "Total Income",
                                value = MoneyUtils.formatPaise(state.dashboard.totalIncomePaise, currency),
                                tint = ClearSpendColors.Lavender
                            )
                            HeroMetricItem(
                                label = "Total Spent",
                                value = MoneyUtils.formatPaise(state.dashboard.totalSpentPaise, currency),
                                tint = ClearSpendColors.SoftRose
                            )
                            HeroMetricItem(
                                label = "Cash in Hand",
                                value = MoneyUtils.formatPaise(state.dashboard.cashInHandPaise, currency),
                                tint = ClearSpendColors.PureWhite
                            )
                        }
                    }
                }
            }

            // Today / Week / Month / Range Metrics 2x2 Grid
            item {
                val monthDelta = AccountingEngine.percentageDelta(
                    state.dashboard.monthSpentPaise,
                    state.dashboard.lastMonthSpentPaise
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        CompactStatCard(
                            title = "Today",
                            amountPaise = state.dashboard.todaySpentPaise,
                            currency = currency,
                            subtitle = "Daily expenses",
                            icon = Icons.Rounded.Today,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenExpenses
                        )
                        CompactStatCard(
                            title = "This Week",
                            amountPaise = state.dashboard.weekSpentPaise,
                            currency = currency,
                            subtitle = "7-day flow",
                            icon = Icons.Rounded.DateRange,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenExpenses
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        CompactStatCard(
                            title = "This Month",
                            amountPaise = state.dashboard.monthSpentPaise,
                            currency = currency,
                            subtitle = when {
                                monthDelta == null -> "Current month"
                                monthDelta >= 0 -> "+$monthDelta% vs last mo"
                                else -> "$monthDelta% vs last mo"
                            },
                            icon = Icons.Rounded.CalendarMonth,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenExpenses
                        )
                        CompactStatCard(
                            title = state.selectedDateRange.label,
                            amountPaise = state.dashboard.rangeSpentPaise,
                            currency = currency,
                            subtitle = "In ${MoneyUtils.formatPaise(state.dashboard.rangeIncomePaise, currency)}",
                            icon = Icons.Rounded.FilterList,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenIncome
                        )
                    }
                }
            }

            // Friends Ledger Summary Card (Receivable vs Payable)
            item {
                ClearSpendCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenFriends
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Friends Ledger", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                        Text("${state.friends.size} friends →", style = MaterialTheme.typography.labelLarge, color = ClearSpendColors.SoftIndigo)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = ClearSpendColors.Lavender
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("They Owe You", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.DeepIndigo)
                                Spacer(Modifier.height(4.dp))
                                AnimatedMoneyText(
                                    amountPaise = state.dashboard.totalReceivableFromFriendsPaise,
                                    currencyCode = currency,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ClearSpendColors.DeepIndigo
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = ClearSpendColors.RoseTint
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("You Owe Them", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.DeepRose)
                                Spacer(Modifier.height(4.dp))
                                AnimatedMoneyText(
                                    amountPaise = state.dashboard.totalPayableToFriendsPaise,
                                    currencyCode = currency,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ClearSpendColors.DeepRose
                                )
                            }
                        }
                    }

                    if (pendingFriends.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = ClearSpendColors.BorderSand)
                        Spacer(Modifier.height(10.dp))
                        pendingFriends.forEach { (friend, bal) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenFriendDetail(friend.id) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(if (bal.netBalancePaise > 0) ClearSpendColors.Lavender else ClearSpendColors.RoseTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            friend.name.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (bal.netBalancePaise > 0) ClearSpendColors.DeepIndigo else ClearSpendColors.DeepRose
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(friend.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ClearSpendColors.NavyInk)
                                }
                                Text(
                                    MoneyUtils.formatPaise(kotlin.math.abs(bal.netBalancePaise), currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (bal.netBalancePaise > 0) ClearSpendColors.SoftIndigo else ClearSpendColors.DeepRose
                                )
                            }
                        }
                    }
                }
            }

            // Quick Action Shortcuts
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        QuickShortcutChip("Expense", Icons.Rounded.ReceiptLong, onQuickAddExpense)
                    }
                    item {
                        QuickShortcutChip("Income", Icons.Rounded.AccountBalanceWallet, onQuickAddIncome)
                    }
                    item {
                        QuickShortcutChip("Budgets", Icons.Rounded.TrackChanges, onOpenBudgets)
                    }
                    item {
                        QuickShortcutChip("Calendar", Icons.Rounded.CalendarMonth, onOpenCalendar)
                    }
                    item {
                        QuickShortcutChip("Reminders", Icons.Rounded.NotificationsActive, onOpenReminders)
                    }
                }
            }

            // Monthly Budget Progress Preview
            if (state.budgetProgressList.isNotEmpty()) {
                item {
                    ClearSpendCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenBudgets) {
                        SectionHeader("Budget Progress", "Manage", onOpenBudgets)
                        Spacer(Modifier.height(8.dp))
                        state.budgetProgressList.take(3).forEach { bp ->
                            val ratio = (bp.percentUsed / 100f).coerceIn(0f, 1f)
                            val animProgress by animateFloatAsState(
                                targetValue = ratio,
                                animationSpec = tween(550, easing = FastOutSlowInEasing),
                                label = "budget_bar"
                            )
                            val barColor = when (bp.alertLevel) {
                                BudgetAlertLevel.EXCEEDED_100, BudgetAlertLevel.CRITICAL_90 -> ClearSpendColors.DeepRose
                                BudgetAlertLevel.WARNING_75 -> ClearSpendColors.WarmAmber
                                else -> ClearSpendColors.SoftIndigo
                            }
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(bp.budget.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ClearSpendColors.NavyInk)
                                    Text(
                                        "${MoneyUtils.formatPaise(bp.spentPaise, currency)} / ${MoneyUtils.formatPaise(bp.budget.limitPaise, currency)} (${bp.percentUsed}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = barColor
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { animProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = barColor,
                                    trackColor = ClearSpendColors.SurfaceWarm
                                )
                            }
                        }
                    }
                }
            }

            // Weekly Expense Summary Bar Chart (Real Data)
            item {
                ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Weekly Spending Flow", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                            Text("Last 7 days from stored expenses", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                        }
                        Text(
                            MoneyUtils.formatPaise(weeklyBars.sumOf { it.second }, currency),
                            style = MaterialTheme.typography.titleSmall,
                            color = ClearSpendColors.SoftIndigo
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    val maxBar = (weeklyBars.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    ) {
                        val count = weeklyBars.size
                        val slotW = size.width / count
                        val barW = (slotW * 0.48f).coerceAtMost(34.dp.toPx())
                        weeklyBars.forEachIndexed { idx, (_, amount) ->
                            val fraction = (amount.toFloat() / maxBar.toFloat()).coerceIn(0f, 1f)
                            val barH = (size.height * 0.88f * fraction).coerceAtLeast(if (amount > 0) 8.dp.toPx() else 4.dp.toPx())
                            val left = idx * slotW + (slotW - barW) / 2f
                            val top = size.height - barH
                            drawRoundRect(
                                color = if (idx == count - 1) ClearSpendColors.SoftIndigo else ClearSpendColors.Lavender,
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        weeklyBars.forEach { (dayLabel, _) ->
                            Text(dayLabel, style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                        }
                    }
                }
            }

            // Category Spending Preview
            if (topCategories.isNotEmpty()) {
                item {
                    ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Top Categories This Month", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                        Spacer(Modifier.height(10.dp))
                        topCategories.forEach { (catName, amt, meta) ->
                            val (iconKey, colorHex, pct) = meta
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(iconKey = iconKey, colorHex = colorHex, size = 36.dp, iconSize = 18.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(catName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ClearSpendColors.NavyInk)
                                        Text(MoneyUtils.formatPaise(amt, currency), style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (pct / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                                        color = safeParseColorHex(colorHex),
                                        trackColor = ClearSpendColors.SurfaceWarm
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Upcoming Reminders Preview
            if (upcomingReminders.isNotEmpty()) {
                item {
                    ClearSpendCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenReminders) {
                        SectionHeader("Upcoming Reminders", "All", onOpenReminders)
                        upcomingReminders.forEach { rem ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Alarm, contentDescription = null, tint = ClearSpendColors.WarmAmber, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(rem.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ClearSpendColors.NavyInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(DateUtils.formatDate(rem.dueDateMillis, dateFormat), style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                                    }
                                }
                                rem.amountPaise?.let {
                                    Text(MoneyUtils.formatPaise(it, currency), style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.SoftIndigo)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Activity Section
            item {
                SectionHeader("Recent Transactions", "See all", onOpenExpenses)
            }

            if (state.expenses.isEmpty()) {
                item {
                    ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_vasflow_banner_1797166560731),
                            contentDescription = "ClearSpend finance illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Start Your ClearSpend Ledger", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Log your daily bus fare, canteen lunch, pocket money, or split with friends. All calculations update live from your local ledger.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ClearSpendColors.NeutralGrey
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onQuickAddExpense,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ClearSpendColors.SoftIndigo)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add First Expense")
                            }
                        }
                    }
                }
            } else {
                items(state.expenses.take(5), key = { it.id }) { expense ->
                    val catMeta = state.categories.firstOrNull { it.name == expense.categoryName }
                    ExpenseRowCard(
                        expense = expense,
                        iconKey = catMeta?.iconKey ?: "category",
                        colorHex = catMeta?.colorHex ?: "#6658B5",
                        currencyCode = currency,
                        dateFormat = dateFormat,
                        onViewDetails = { inspectingExpense = expense },
                        onEdit = { onEditExpense(expense) },
                        onDuplicate = { onDuplicateExpense(expense) },
                        onShare = { onShareExpense(expense) },
                        onDelete = { deletingExpense = expense }
                    )
                }
            }
        }
    }

    inspectingExpense?.let { exp ->
        ExpenseDetailDialog(
            expense = exp,
            currencyCode = currency,
            dateFormat = dateFormat,
            onDismiss = { inspectingExpense = null },
            onEdit = { inspectingExpense = null; onEditExpense(exp) },
            onShare = { onShareExpense(exp) },
            onDelete = { inspectingExpense = null; deletingExpense = exp }
        )
    }

    deletingExpense?.let { exp ->
        ConfirmDestructiveDialog(
            title = "Delete Expense?",
            message = "Remove '${exp.title}' (${MoneyUtils.formatPaise(exp.amountPaise, currency)})? You can undo right after deleting.",
            onConfirm = { onDeleteExpense(exp) },
            onDismiss = { deletingExpense = null }
        )
    }
}

@Composable
private fun HeroMetricItem(label: String, value: String, tint: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.PureWhite.copy(alpha = 0.68f))
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = tint)
    }
}

@Composable
private fun CompactStatCard(
    title: String,
    amountPaise: Long,
    currency: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ClearSpendCard(modifier = modifier, onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.NeutralGrey)
            Icon(icon, contentDescription = null, tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(6.dp))
        AnimatedMoneyText(
            amountPaise = amountPaise,
            currencyCode = currency,
            style = MaterialTheme.typography.titleLarge,
            color = ClearSpendColors.NavyInk
        )
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickShortcutChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = ClearSpendColors.PureWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, ClearSpendColors.BorderSand)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ClearSpendColors.SoftIndigo, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = ClearSpendColors.NavyInk)
        }
    }
}
