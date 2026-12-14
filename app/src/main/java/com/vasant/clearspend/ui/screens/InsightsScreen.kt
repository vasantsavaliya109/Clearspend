package com.vasant.clearspend.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.*
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.*
import java.util.Calendar
import kotlin.math.abs

enum class ChartGranularity(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Composable
fun InsightsScreen(
    state: ClearSpendUiState,
    onExportMonthlyPdf: () -> Unit
) {
    val currency = state.settings.currencyCode
    val reducedMotion = rememberIsReducedMotionEnabled()

    var selectedPreset by remember { mutableStateOf(DateRangePreset.THIS_MONTH) }
    var chartMode by remember { mutableStateOf(ChartGranularity.DAILY) }

    val todayKey = DateUtils.dayKey(System.currentTimeMillis())
    val (rangeStart, rangeEnd) = remember(selectedPreset, state.settings.firstDayOfWeek, todayKey) {
        DateUtils.rangeForPreset(selectedPreset, System.currentTimeMillis(), firstDayOfWeek = state.settings.firstDayOfWeek)
    }

    val rangeExpenses = remember(state.expenses, rangeStart, rangeEnd) {
        state.expenses.filter { it.dateMillis in rangeStart..rangeEnd }
    }
    val rangeIncomes = remember(state.incomes, rangeStart, rangeEnd) {
        state.incomes.filter { it.dateMillis in rangeStart..rangeEnd }
    }

    val totalSpent = remember(rangeExpenses) { rangeExpenses.sumOf { it.amountPaise } }
    val totalIncome = remember(rangeIncomes) { rangeIncomes.sumOf { it.amountPaise } }
    val avgDailySpend = remember(rangeExpenses, selectedPreset) {
        val daysCount = when (selectedPreset) {
            DateRangePreset.TODAY -> 1L
            DateRangePreset.THIS_WEEK -> 7L
            DateRangePreset.THIS_MONTH, DateRangePreset.LAST_MONTH -> 30L
            DateRangePreset.THIS_YEAR -> 365L
            else -> rangeExpenses.map { DateUtils.dayKey(it.dateMillis) }.distinct().size.coerceAtLeast(1).toLong()
        }
        totalSpent / daysCount
    }

    val categorySlices = remember(rangeExpenses) {
        val grouped = rangeExpenses.groupBy { it.categoryName }
            .map { (cat, list) -> cat to list.sumOf { it.amountPaise } }
            .sortedByDescending { it.second }
        grouped.mapIndexed { idx, (name, amount) ->
            Triple(name, amount, ClearSpendColors.ChartPalette[idx % ClearSpendColors.ChartPalette.size])
        }
    }

    val trendSeries = remember(state.expenses, chartMode, todayKey) {
        val cal = Calendar.getInstance()
        when (chartMode) {
            ChartGranularity.DAILY -> (6 downTo 0).map { offset ->
                val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
                val s = DateUtils.startOfDay(c.timeInMillis)
                val e = DateUtils.endOfDay(c.timeInMillis)
                DateUtils.formatDate(c.timeInMillis, "dd") to state.expenses.filter { it.dateMillis in s..e }.sumOf { it.amountPaise }
            }
            ChartGranularity.WEEKLY -> (5 downTo 0).map { offset ->
                val c = (cal.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, -offset) }
                val s = DateUtils.startOfWeek(c.timeInMillis)
                val e = DateUtils.endOfWeek(c.timeInMillis)
                "W${c.get(Calendar.WEEK_OF_YEAR)}" to state.expenses.filter { it.dateMillis in s..e }.sumOf { it.amountPaise }
            }
            ChartGranularity.MONTHLY -> (5 downTo 0).map { offset ->
                val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -offset) }
                val s = DateUtils.startOfMonth(c.timeInMillis)
                val e = DateUtils.endOfMonth(c.timeInMillis)
                DateUtils.formatDate(c.timeInMillis, "MMM") to state.expenses.filter { it.dateMillis in s..e }.sumOf { it.amountPaise }
            }
            ChartGranularity.YEARLY -> (3 downTo 0).map { offset ->
                val c = (cal.clone() as Calendar).apply { add(Calendar.YEAR, -offset) }
                val s = DateUtils.startOfYear(c.timeInMillis)
                val e = DateUtils.endOfYear(c.timeInMillis)
                c.get(Calendar.YEAR).toString() to state.expenses.filter { it.dateMillis in s..e }.sumOf { it.amountPaise }
            }
        }
    }

    val chartAnim by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reducedMotion) tween(0) else tween(650, easing = FastOutSlowInEasing),
        label = "chart_sweep"
    )

    val totalSettledAll = remember(state.settlements) { state.settlements.sumOf { it.amountPaise } }
    val pendingFriends = remember(state.friends, state.friendBalances) {
        state.friends.mapNotNull { f -> state.friendBalances[f.id]?.let { f to it } }
            .filter { it.second.netBalancePaise != 0L }
            .sortedByDescending { abs(it.second.netBalancePaise) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("insights_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Financial Insights", style = MaterialTheme.typography.headlineLarge, color = ClearSpendColors.NavyInk)
                    Text("Live analytics from your local database", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                }
                FilledTonalButton(
                    onClick = onExportMonthlyPdf,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ClearSpendColors.Lavender,
                        contentColor = ClearSpendColors.DeepIndigo
                    )
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        DateRangePreset.TODAY,
                        DateRangePreset.THIS_WEEK,
                        DateRangePreset.THIS_MONTH,
                        DateRangePreset.LAST_MONTH,
                        DateRangePreset.THIS_YEAR,
                        DateRangePreset.ALL_TIME
                    )
                ) { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { selectedPreset = preset },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ClearSpendColors.SoftIndigo,
                            selectedLabelColor = ClearSpendColors.PureWhite,
                            containerColor = ClearSpendColors.PureWhite
                        )
                    )
                }
            }
        }

        item {
            val monthDelta = AccountingEngine.percentageDelta(
                state.dashboard.monthSpentPaise,
                state.dashboard.lastMonthSpentPaise
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ClearSpendCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("Avg Daily Spend", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.NeutralGrey)
                    Spacer(Modifier.height(4.dp))
                    AnimatedMoneyText(avgDailySpend, currency, MaterialTheme.typography.titleLarge, ClearSpendColors.NavyInk)
                    Text("${rangeExpenses.size} txns", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                }
                ClearSpendCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("Month vs Last", style = MaterialTheme.typography.labelMedium, color = ClearSpendColors.NeutralGrey)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            monthDelta == null -> "New"
                            monthDelta >= 0 -> "+$monthDelta%"
                            else -> "$monthDelta%"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if ((monthDelta ?: 0) > 0) ClearSpendColors.DeepRose else ClearSpendColors.SoftIndigo
                    )
                    Text("Monthly trend", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                }
            }
        }

        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Income vs Expenses", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Text(selectedPreset.label, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                Spacer(Modifier.height(14.dp))
                val maxVal = maxOf(totalIncome, totalSpent, 1L).toFloat()
                ComparisonBarRow("Income", totalIncome, totalIncome / maxVal, ClearSpendColors.SoftIndigo, currency)
                Spacer(Modifier.height(10.dp))
                ComparisonBarRow("Expenses", totalSpent, totalSpent / maxVal, ClearSpendColors.DeepRose, currency)
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = ClearSpendColors.BorderSand)
                Spacer(Modifier.height(10.dp))
                val netFlow = totalIncome - totalSpent
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Net Cash Flow", style = MaterialTheme.typography.bodyMedium, color = ClearSpendColors.NeutralGrey)
                    Text(
                        MoneyUtils.formatPaise(netFlow, currency, showPlusSign = true),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (netFlow >= 0) ClearSpendColors.SoftIndigo else ClearSpendColors.DeepRose
                    )
                }
            }
        }

        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Spending Trend", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                    Text(
                        MoneyUtils.formatCompactPaise(trendSeries.sumOf { it.second }, currency),
                        style = MaterialTheme.typography.labelLarge,
                        color = ClearSpendColors.SoftIndigo
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChartGranularity.entries.forEach { mode ->
                        FilterChip(
                            selected = chartMode == mode,
                            onClick = { chartMode = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ClearSpendColors.Lavender,
                                selectedLabelColor = ClearSpendColors.DeepIndigo,
                                containerColor = ClearSpendColors.WarmIvory
                            )
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                val maxBar = (trendSeries.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
                Canvas(modifier = Modifier.fillMaxWidth().height(145.dp)) {
                    val slotW = size.width / trendSeries.size
                    val barW = (slotW * 0.48f).coerceAtMost(36.dp.toPx())
                    for (lineIdx in 0..2) {
                        val y = size.height * (lineIdx * 0.35f + 0.15f)
                        drawLine(ClearSpendColors.BorderSand, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    trendSeries.forEachIndexed { idx, (_, amt) ->
                        val frac = ((amt.toFloat() / maxBar.toFloat()) * chartAnim).coerceIn(0f, 1f)
                        val barH = (size.height * 0.90f * frac).coerceAtLeast(if (amt > 0) 8.dp.toPx() else 3.dp.toPx())
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = if (idx == trendSeries.lastIndex) ClearSpendColors.SoftIndigo else ClearSpendColors.SoftIndigo.copy(alpha = 0.42f),
                            topLeft = Offset(left, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    trendSeries.forEach { (label, _) ->
                        Text(label, style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                    }
                }
            }
        }

        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Category Breakdown", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(14.dp))
                if (categorySlices.isEmpty()) {
                    Text(
                        "Add expenses in ${selectedPreset.label.lowercase()} to see your category distribution.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ClearSpendColors.NeutralGrey
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(modifier = Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                val strokePx = 22.dp.toPx()
                                var startAngle = -90f
                                val safeTotal = totalSpent.coerceAtLeast(1L).toFloat()
                                categorySlices.forEach { (_, amount, color) ->
                                    val sweep = (amount.toFloat() / safeTotal) * 360f * chartAnim
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                        useCenter = false,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Spent", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                                Text(
                                    MoneyUtils.formatCompactPaise(totalSpent, currency),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ClearSpendColors.NavyInk
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            categorySlices.take(5).forEach { (name, amt, color) ->
                                val pct = if (totalSpent > 0) ((amt * 100L) / totalSpent).toInt() else 0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
                                        Spacer(Modifier.width(8.dp))
                                        Text(name, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NavyInk, maxLines = 1)
                                    }
                                    Text("$pct%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = ClearSpendColors.NeutralGrey)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = ClearSpendColors.BorderSand)
                    Spacer(Modifier.height(10.dp))
                    Text("Highest Spending Categories", style = MaterialTheme.typography.labelLarge, color = ClearSpendColors.NavyInk)
                    Spacer(Modifier.height(6.dp))
                    categorySlices.take(5).forEach { (name, amt, color) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(color))
                                Spacer(Modifier.width(8.dp))
                                Text(name, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NavyInk)
                            }
                            Text(MoneyUtils.formatPaise(amt, currency), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = ClearSpendColors.NavyInk)
                        }
                    }
                }
            }
        }

        item {
            ClearSpendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Friends & Settlement Analytics", style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Receivable", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                        Text(MoneyUtils.formatPaise(state.dashboard.totalReceivableFromFriendsPaise, currency), style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.SoftIndigo)
                    }
                    Column {
                        Text("Payable", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                        Text(MoneyUtils.formatPaise(state.dashboard.totalPayableToFriendsPaise, currency), style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.DeepRose)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Total Settled", style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                        Text(MoneyUtils.formatPaise(totalSettledAll, currency), style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                    }
                }
                if (pendingFriends.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = ClearSpendColors.BorderSand)
                    Spacer(Modifier.height(8.dp))
                    pendingFriends.take(5).forEach { (friend, bal) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(friend.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = ClearSpendColors.NavyInk)
                                Text(bal.label.displayText, style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
                            }
                            Text(
                                MoneyUtils.formatPaise(abs(bal.netBalancePaise), currency),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (bal.netBalancePaise > 0) ClearSpendColors.SoftIndigo else ClearSpendColors.DeepRose
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonBarRow(
    label: String,
    amountPaise: Long,
    fraction: Float,
    color: androidx.compose.ui.graphics.Color,
    currencyCode: String
) {
    val anim by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "cmp_bar"
    )
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
            Text(MoneyUtils.formatPaise(amountPaise, currencyCode), style = MaterialTheme.typography.titleSmall, color = color)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { anim },
            modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
            color = color,
            trackColor = ClearSpendColors.SurfaceWarm
        )
    }
}
