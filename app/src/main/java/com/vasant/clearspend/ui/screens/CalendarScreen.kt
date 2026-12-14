package com.vasant.clearspend.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vasant.clearspend.data.local.SettlementDirection
import com.vasant.clearspend.ui.ClearSpendUiState
import com.vasant.clearspend.ui.components.ClearSpendCard
import com.vasant.clearspend.ui.components.ClearSpendEmptyState
import com.vasant.clearspend.ui.components.StatusPill
import com.vasant.clearspend.ui.theme.ClearSpendColors
import com.vasant.clearspend.util.DateUtils
import com.vasant.clearspend.util.MoneyUtils
import java.util.Calendar

@Composable
fun CalendarScreen(
    state: ClearSpendUiState,
    onBack: () -> Unit
) {
    val currency = state.settings.currencyCode
    val dateFormat = state.settings.dateFormat
    val todayCal = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(todayCal.get(Calendar.DAY_OF_MONTH)) }

    val daysInMonth = remember(currentYear, currentMonth) { DateUtils.daysInMonth(currentYear, currentMonth) }
    val firstOffset = remember(currentYear, currentMonth, state.settings.firstDayOfWeek) {
        DateUtils.firstDayOfMonthOffset(currentYear, currentMonth, state.settings.firstDayOfWeek)
    }

    val weekdayHeaders = remember(state.settings.firstDayOfWeek) {
        if (state.settings.firstDayOfWeek == Calendar.SUNDAY) {
            listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
        } else {
            listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
        }
    }

    val expensesByDay = remember(state.expenses) { state.expenses.groupBy { DateUtils.dayKey(it.dateMillis) } }
    val incomesByDay = remember(state.incomes) { state.incomes.groupBy { DateUtils.dayKey(it.dateMillis) } }
    val ledgerByDay = remember(state.ledgerEntries) { state.ledgerEntries.groupBy { DateUtils.dayKey(it.dateMillis) } }
    val settlementsByDay = remember(state.settlements) { state.settlements.groupBy { DateUtils.dayKey(it.dateMillis) } }
    val friendsMap = remember(state.friends) { state.friends.associateBy { it.id } }

    val safeSelectedDay = selectedDay.coerceAtMost(daysInMonth)
    val selectedDateMillis = remember(currentYear, currentMonth, safeSelectedDay) {
        DateUtils.millisForDate(currentYear, currentMonth, safeSelectedDay)
    }
    val selectedKey = remember(selectedDateMillis) { DateUtils.dayKey(selectedDateMillis) }

    val dayExpenses = expensesByDay[selectedKey].orEmpty()
    val dayIncomes = incomesByDay[selectedKey].orEmpty()
    val dayLedger = ledgerByDay[selectedKey].orEmpty()
    val daySettlements = settlementsByDay[selectedKey].orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClearSpendColors.WarmIvory)
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back", tint = ClearSpendColors.NavyInk)
                }
                Column {
                    Text("Financial Calendar", style = MaterialTheme.typography.headlineMedium, color = ClearSpendColors.NavyInk)
                    Text("Tap any date to inspect full activity", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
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
                    IconButton(onClick = {
                        if (currentMonth == 0) {
                            currentMonth = 11; currentYear--
                        } else currentMonth--
                        selectedDay = 1
                    }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = ClearSpendColors.NavyInk)
                    }
                    Text(
                        DateUtils.formatMonthYear(currentYear, currentMonth),
                        style = MaterialTheme.typography.titleLarge,
                        color = ClearSpendColors.NavyInk
                    )
                    IconButton(onClick = {
                        if (currentMonth == 11) {
                            currentMonth = 0; currentYear++
                        } else currentMonth++
                        selectedDay = 1
                    }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = ClearSpendColors.NavyInk)
                    }
                }
                Spacer(Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdayHeaders.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = ClearSpendColors.NeutralGrey,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                val totalCells = firstOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val key = DateUtils.dayKey(DateUtils.millisForDate(currentYear, currentMonth, dayNum))
                                    val expSum = expensesByDay[key]?.sumOf { it.amountPaise } ?: 0L
                                    val hasInc = !incomesByDay[key].isNullOrEmpty()
                                    val hasFriend = !ledgerByDay[key].isNullOrEmpty() || !settlementsByDay[key].isNullOrEmpty()
                                    val isSelected = dayNum == safeSelectedDay

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedDay = dayNum },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) ClearSpendColors.SoftIndigo else if (expSum > 0) ClearSpendColors.LavenderSoft else ClearSpendColors.PureWhite,
                                        border = BorderStroke(1.dp, if (isSelected) ClearSpendColors.SoftIndigo else ClearSpendColors.BorderSand.copy(alpha = 0.6f))
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(3.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isSelected) ClearSpendColors.PureWhite else ClearSpendColors.NavyInk
                                            )
                                            if (expSum > 0L) {
                                                Text(
                                                    text = MoneyUtils.formatCompactPaise(expSum, currency),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSelected) ClearSpendColors.Lavender else ClearSpendColors.DeepRose,
                                                    maxLines = 1
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                if (expSum > 0L) Box(Modifier.size(4.dp).clip(CircleShape).background(if (isSelected) ClearSpendColors.PureWhite else ClearSpendColors.DeepRose))
                                                if (hasInc) Box(Modifier.size(4.dp).clip(CircleShape).background(if (isSelected) ClearSpendColors.Lavender else ClearSpendColors.SoftIndigo))
                                                if (hasFriend) Box(Modifier.size(4.dp).clip(CircleShape).background(ClearSpendColors.WarmAmber))
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).height(54.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendDot("Expense", ClearSpendColors.DeepRose)
                    LegendDot("Income", ClearSpendColors.SoftIndigo)
                    LegendDot("Friends / Settlement", ClearSpendColors.WarmAmber)
                }
            }
        }

        item {
            val dayExpSum = dayExpenses.sumOf { it.amountPaise }
            val dayIncSum = dayIncomes.sumOf { it.amountPaise }
            ClearSpendCard(modifier = Modifier.fillMaxWidth(), containerColor = ClearSpendColors.LavenderSoft) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(DateUtils.formatDate(selectedDateMillis, dateFormat), style = MaterialTheme.typography.titleMedium, color = ClearSpendColors.NavyInk)
                        Text("${dayExpenses.size} expenses • ${dayIncomes.size} incomes • ${dayLedger.size + daySettlements.size} friend entries", style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (dayExpSum > 0) Text("-${MoneyUtils.formatPaise(dayExpSum, currency)}", style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.DeepRose)
                        if (dayIncSum > 0) Text("+${MoneyUtils.formatPaise(dayIncSum, currency)}", style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.SoftIndigo)
                    }
                }
            }
        }

        if (dayExpenses.isEmpty() && dayIncomes.isEmpty() && dayLedger.isEmpty() && daySettlements.isEmpty()) {
            item {
                ClearSpendEmptyState(
                    icon = Icons.Rounded.EventAvailable,
                    title = "No Activity on This Day",
                    message = "No expenses, income, friend entries, or settlements recorded for ${DateUtils.formatDate(selectedDateMillis, dateFormat)}."
                )
            }
        } else {
            items(dayExpenses, key = { "cal_exp_${it.id}" }) { exp ->
                CalendarActivityRow(
                    title = exp.title,
                    subtitle = "Expense • ${exp.categoryName} • ${exp.paymentMethod}",
                    amountText = "-${MoneyUtils.formatPaise(exp.amountPaise, currency)}",
                    badgeText = "Expense",
                    badgeBg = ClearSpendColors.RoseTint,
                    badgeFg = ClearSpendColors.DeepRose
                )
            }
            items(dayIncomes, key = { "cal_inc_${it.id}" }) { inc ->
                CalendarActivityRow(
                    title = inc.title,
                    subtitle = "Income • ${inc.category} • ${inc.paymentMethod}",
                    amountText = "+${MoneyUtils.formatPaise(inc.amountPaise, currency)}",
                    badgeText = "Income",
                    badgeBg = ClearSpendColors.Lavender,
                    badgeFg = ClearSpendColors.DeepIndigo
                )
            }
            items(dayLedger, key = { "cal_led_${it.id}" }) { entry ->
                val fName = friendsMap[entry.friendId]?.name ?: "Friend"
                CalendarActivityRow(
                    title = "$fName — ${entry.description}",
                    subtitle = "Friends Ledger • ${entry.paymentMethod}",
                    amountText = MoneyUtils.formatPaise(entry.amountPaise, currency),
                    badgeText = "Friend",
                    badgeBg = ClearSpendColors.AmberTint,
                    badgeFg = ClearSpendColors.WarmAmber
                )
            }
            items(daySettlements, key = { "cal_set_${it.id}" }) { s ->
                val fName = friendsMap[s.friendId]?.name ?: "Friend"
                val desc = if (s.direction == SettlementDirection.FRIEND_PAID_ME) "$fName returned settlement" else "Paid settlement to $fName"
                CalendarActivityRow(
                    title = desc,
                    subtitle = "Settlement • ${s.paymentMethod}",
                    amountText = MoneyUtils.formatPaise(s.amountPaise, currency),
                    badgeText = "Settled",
                    badgeBg = ClearSpendColors.Lavender,
                    badgeFg = ClearSpendColors.DeepIndigo
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ClearSpendColors.NeutralGrey)
    }
}

@Composable
private fun CalendarActivityRow(
    title: String,
    subtitle: String,
    amountText: String,
    badgeText: String,
    badgeBg: androidx.compose.ui.graphics.Color,
    badgeFg: androidx.compose.ui.graphics.Color
) {
    ClearSpendCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = ClearSpendColors.NavyInk)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ClearSpendColors.NeutralGrey)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(amountText, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = badgeFg)
                Spacer(Modifier.height(3.dp))
                StatusPill(badgeText, badgeBg, badgeFg)
            }
        }
    }
}
