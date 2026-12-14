package com.vasant.clearspend.util

import com.vasant.clearspend.data.local.BudgetEntity
import com.vasant.clearspend.data.local.BudgetPeriod
import com.vasant.clearspend.data.local.ExpenseEntity
import com.vasant.clearspend.data.local.FriendLedgerEntryEntity
import com.vasant.clearspend.data.local.GroupExpenseEntity
import com.vasant.clearspend.data.local.GroupMemberEntity
import com.vasant.clearspend.data.local.IncomeEntity
import com.vasant.clearspend.data.local.LedgerEntryType
import com.vasant.clearspend.data.local.SettlementDirection
import com.vasant.clearspend.data.local.SettlementEntity
import kotlin.math.min

enum class FriendBalanceLabel(val displayText: String) {
    THEY_OWE_YOU("They Owe You"),
    YOU_OWE_THEM("You Owe Them"),
    SETTLED("Settled"),
    NO_PENDING_BALANCE("No Pending Balance")
}

data class FriendBalanceSummary(
    val friendId: Long,
    val totalIGaveThemPaise: Long,
    val totalTheyGaveMePaise: Long,
    val totalISpentOnThemPaise: Long,
    val totalTheySpentOnMePaise: Long,
    val totalSettlementsFromFriendPaise: Long,
    val totalSettlementsToFriendPaise: Long,
    val grossReceivablePaise: Long,
    val grossPayablePaise: Long,
    val netBalancePaise: Long,
    val pendingReceivablePaise: Long,
    val pendingPayablePaise: Long,
    val settledAmountPaise: Long,
    val label: FriendBalanceLabel,
    val transactionCount: Int
)

data class GroupMemberBalance(
    val member: GroupMemberEntity,
    val paidPaise: Long,
    val sharePaise: Long,
    val netPaise: Long
)

data class SimplifiedTransfer(
    val fromMember: GroupMemberEntity,
    val toMember: GroupMemberEntity,
    val amountPaise: Long
)

enum class BudgetAlertLevel {
    NORMAL,
    INFO_50,
    WARNING_75,
    CRITICAL_90,
    EXCEEDED_100
}

data class BudgetProgress(
    val budget: BudgetEntity,
    val spentPaise: Long,
    val remainingPaise: Long,
    val percentUsed: Int,
    val alertLevel: BudgetAlertLevel,
    val triggeredThresholds: List<Int>
)

data class DashboardSummary(
    val totalSpentPaise: Long,
    val todaySpentPaise: Long,
    val weekSpentPaise: Long,
    val monthSpentPaise: Long,
    val lastMonthSpentPaise: Long,
    val rangeSpentPaise: Long,
    val totalIncomePaise: Long,
    val rangeIncomePaise: Long,
    val availableBalancePaise: Long,
    val cashInHandPaise: Long,
    val totalReceivableFromFriendsPaise: Long,
    val totalPayableToFriendsPaise: Long
)

object AccountingEngine {

    fun calculateFriendBalance(
        friendId: Long,
        entries: List<FriendLedgerEntryEntity>,
        settlements: List<SettlementEntity>
    ): FriendBalanceSummary {
        var totalIGave = 0L
        var totalTheyGave = 0L
        var totalISpentOnThem = 0L
        var totalTheySpentOnMe = 0L

        for (entry in entries) {
            if (entry.friendId != friendId) continue
            when (entry.entryType) {
                LedgerEntryType.GIVE_MONEY -> totalIGave += entry.amountPaise
                LedgerEntryType.RECEIVE_MONEY -> totalTheyGave += entry.amountPaise
                LedgerEntryType.EXPENSE_FOR_FRIEND -> totalISpentOnThem += entry.amountPaise
                LedgerEntryType.EXPENSE_PAID_BY_FRIEND -> totalTheySpentOnMe += entry.amountPaise
            }
        }

        var settlementsFromFriend = 0L
        var settlementsToFriend = 0L
        var settlementCount = 0

        for (s in settlements) {
            if (s.friendId != friendId) continue
            settlementCount++
            when (s.direction) {
                SettlementDirection.FRIEND_PAID_ME -> settlementsFromFriend += s.amountPaise
                SettlementDirection.I_PAID_FRIEND -> settlementsToFriend += s.amountPaise
            }
        }

        val grossReceivable = totalIGave + totalISpentOnThem
        val grossPayable = totalTheyGave + totalTheySpentOnMe
        val effectiveReceivableSide = grossReceivable + settlementsToFriend
        val effectivePayableSide = grossPayable + settlementsFromFriend
        val netBalance = effectiveReceivableSide - effectivePayableSide

        val pendingReceivable = if (netBalance > 0L) netBalance else 0L
        val pendingPayable = if (netBalance < 0L) -netBalance else 0L
        val totalSettled = settlementsFromFriend + settlementsToFriend
        val txCount = entries.count { it.friendId == friendId } + settlementCount

        val label = when {
            netBalance > 0L -> FriendBalanceLabel.THEY_OWE_YOU
            netBalance < 0L -> FriendBalanceLabel.YOU_OWE_THEM
            txCount > 0 -> FriendBalanceLabel.SETTLED
            else -> FriendBalanceLabel.NO_PENDING_BALANCE
        }

        return FriendBalanceSummary(
            friendId = friendId,
            totalIGaveThemPaise = totalIGave,
            totalTheyGaveMePaise = totalTheyGave,
            totalISpentOnThemPaise = totalISpentOnThem,
            totalTheySpentOnMePaise = totalTheySpentOnMe,
            totalSettlementsFromFriendPaise = settlementsFromFriend,
            totalSettlementsToFriendPaise = settlementsToFriend,
            grossReceivablePaise = grossReceivable,
            grossPayablePaise = grossPayable,
            netBalancePaise = netBalance,
            pendingReceivablePaise = pendingReceivable,
            pendingPayablePaise = pendingPayable,
            settledAmountPaise = totalSettled,
            label = label,
            transactionCount = txCount
        )
    }

    fun splitEqualPaise(totalPaise: Long, participantIds: List<Long>): Map<Long, Long> {
        if (participantIds.isEmpty()) return emptyMap()
        val count = participantIds.size.toLong()
        val base = totalPaise / count
        val remainder = (totalPaise % count).toInt()
        return participantIds.mapIndexed { index, memberId ->
            memberId to (base + if (index < remainder) 1L else 0L)
        }.toMap()
    }

    fun splitByPercentagePaise(totalPaise: Long, percentagesByMember: Map<Long, Int>): Map<Long, Long> {
        if (percentagesByMember.isEmpty()) return emptyMap()
        val totalPct = percentagesByMember.values.sum()
        if (totalPct <= 0) return splitEqualPaise(totalPaise, percentagesByMember.keys.toList())

        val result = LinkedHashMap<Long, Long>()
        var allocated = 0L
        val entries = percentagesByMember.entries.toList()
        for (i in entries.indices) {
            val (memberId, pct) = entries[i]
            val share = if (i == entries.lastIndex) {
                totalPaise - allocated
            } else {
                (totalPaise * pct.toLong()) / totalPct.toLong()
            }
            result[memberId] = share
            allocated += share
        }
        return result
    }

    fun encodeSplitsJson(splits: Map<Long, Long>): String {
        return splits.entries.joinToString(prefix = "{", postfix = "}") { (k, v) -> "\"$k\":$v" }
    }

    fun decodeSplitsJson(json: String): Map<Long, Long> {
        val result = LinkedHashMap<Long, Long>()
        val trimmed = json.trim().removePrefix("{").removeSuffix("}").trim()
        if (trimmed.isEmpty()) return result
        trimmed.split(",").forEach { pair ->
            val parts = pair.split(":")
            if (parts.size == 2) {
                val key = parts[0].trim().trim('"').toLongOrNull()
                val value = parts[1].trim().toLongOrNull()
                if (key != null && value != null) {
                    result[key] = value
                }
            }
        }
        return result
    }

    fun calculateGroupBalances(
        members: List<GroupMemberEntity>,
        expenses: List<GroupExpenseEntity>
    ): List<GroupMemberBalance> {
        val paidMap = mutableMapOf<Long, Long>()
        val shareMap = mutableMapOf<Long, Long>()

        for (expense in expenses) {
            if (expense.isSettled) continue
            paidMap[expense.paidByMemberId] = (paidMap[expense.paidByMemberId] ?: 0L) + expense.totalAmountPaise
            val splits = decodeSplitsJson(expense.splitsJson)
            for ((memberId, sharePaise) in splits) {
                shareMap[memberId] = (shareMap[memberId] ?: 0L) + sharePaise
            }
        }

        return members.map { member ->
            val paid = paidMap[member.id] ?: 0L
            val share = shareMap[member.id] ?: 0L
            GroupMemberBalance(
                member = member,
                paidPaise = paid,
                sharePaise = share,
                netPaise = paid - share
            )
        }
    }

    fun simplifyGroupDebts(balances: List<GroupMemberBalance>): List<SimplifiedTransfer> {
        val creditors = balances.filter { it.netPaise > 0L }
            .map { it.member to it.netPaise }
            .sortedByDescending { it.second }
            .toMutableList()
        val debtors = balances.filter { it.netPaise < 0L }
            .map { it.member to -it.netPaise }
            .sortedByDescending { it.second }
            .toMutableList()

        val transfers = mutableListOf<SimplifiedTransfer>()
        var cIdx = 0
        var dIdx = 0

        while (cIdx < creditors.size && dIdx < debtors.size) {
            val (creditor, credAmt) = creditors[cIdx]
            val (debtor, debtAmt) = debtors[dIdx]
            val settleAmt = min(credAmt, debtAmt)

            if (settleAmt > 0L) {
                transfers.add(SimplifiedTransfer(fromMember = debtor, toMember = creditor, amountPaise = settleAmt))
            }

            val remCred = credAmt - settleAmt
            val remDebt = debtAmt - settleAmt
            creditors[cIdx] = creditor to remCred
            debtors[dIdx] = debtor to remDebt

            if (remCred == 0L) cIdx++
            if (remDebt == 0L) dIdx++
        }
        return transfers
    }

    fun calculateBudgetProgress(
        budget: BudgetEntity,
        expenses: List<ExpenseEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): BudgetProgress {
        val (start, end) = when (budget.periodType) {
            BudgetPeriod.WEEKLY -> DateUtils.startOfWeek(nowMillis) to DateUtils.endOfWeek(nowMillis)
            BudgetPeriod.CUSTOM -> (budget.startDateMillis ?: DateUtils.startOfMonth(nowMillis)) to
                (budget.endDateMillis ?: DateUtils.endOfMonth(nowMillis))
            else -> DateUtils.startOfMonth(nowMillis) to DateUtils.endOfMonth(nowMillis)
        }

        val spent = expenses.filter { exp ->
            exp.dateMillis in start..end &&
                (budget.categoryName.isNullOrBlank() || exp.categoryName.equals(budget.categoryName, ignoreCase = true))
        }.sumOf { it.amountPaise }

        val remaining = budget.limitPaise - spent
        val percent = if (budget.limitPaise <= 0L) 0 else ((spent * 100L) / budget.limitPaise).toInt()
        val configuredThresholds = budget.alertThresholds
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .sorted()

        val triggered = configuredThresholds.filter { percent >= it }
        val level = when {
            percent >= 100 -> BudgetAlertLevel.EXCEEDED_100
            percent >= 90 -> BudgetAlertLevel.CRITICAL_90
            percent >= 75 -> BudgetAlertLevel.WARNING_75
            percent >= 50 -> BudgetAlertLevel.INFO_50
            else -> BudgetAlertLevel.NORMAL
        }

        return BudgetProgress(
            budget = budget,
            spentPaise = spent,
            remainingPaise = remaining,
            percentUsed = percent,
            alertLevel = level,
            triggeredThresholds = triggered
        )
    }

    fun calculateDashboardSummary(
        expenses: List<ExpenseEntity>,
        incomes: List<IncomeEntity>,
        friendBalances: List<FriendBalanceSummary>,
        ledgerEntries: List<FriendLedgerEntryEntity>,
        settlements: List<SettlementEntity>,
        selectedRangeStart: Long,
        selectedRangeEnd: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardSummary {
        val todayRange = DateUtils.rangeForPreset(DateRangePreset.TODAY, nowMillis)
        val weekRange = DateUtils.rangeForPreset(DateRangePreset.THIS_WEEK, nowMillis)
        val monthRange = DateUtils.rangeForPreset(DateRangePreset.THIS_MONTH, nowMillis)
        val lastMonthRange = DateUtils.rangeForPreset(DateRangePreset.LAST_MONTH, nowMillis)

        val totalSpent = expenses.sumOf { it.amountPaise }
        val todaySpent = expenses.filter { it.dateMillis in todayRange.first..todayRange.second }.sumOf { it.amountPaise }
        val weekSpent = expenses.filter { it.dateMillis in weekRange.first..weekRange.second }.sumOf { it.amountPaise }
        val monthSpent = expenses.filter { it.dateMillis in monthRange.first..monthRange.second }.sumOf { it.amountPaise }
        val lastMonthSpent = expenses.filter { it.dateMillis in lastMonthRange.first..lastMonthRange.second }.sumOf { it.amountPaise }
        val rangeSpent = expenses.filter { it.dateMillis in selectedRangeStart..selectedRangeEnd }.sumOf { it.amountPaise }

        val totalIncome = incomes.sumOf { it.amountPaise }
        val rangeIncome = incomes.filter { it.dateMillis in selectedRangeStart..selectedRangeEnd }.sumOf { it.amountPaise }

        val availableBalance = totalIncome - totalSpent

        val cashIncome = incomes.filter { it.paymentMethod.equals("Cash", ignoreCase = true) }.sumOf { it.amountPaise }
        val cashExpense = expenses.filter { it.paymentMethod.equals("Cash", ignoreCase = true) }.sumOf { it.amountPaise }
        val cashGivenToFriends = ledgerEntries
            .filter {
                it.paymentMethod.equals("Cash", ignoreCase = true) &&
                    (it.entryType == LedgerEntryType.GIVE_MONEY || it.entryType == LedgerEntryType.EXPENSE_FOR_FRIEND)
            }
            .sumOf { it.amountPaise } +
            settlements
                .filter { it.paymentMethod.equals("Cash", ignoreCase = true) && it.direction == SettlementDirection.I_PAID_FRIEND }
                .sumOf { it.amountPaise }
        val cashReceivedFromFriends = ledgerEntries
            .filter {
                it.paymentMethod.equals("Cash", ignoreCase = true) &&
                    it.entryType == LedgerEntryType.RECEIVE_MONEY
            }
            .sumOf { it.amountPaise } +
            settlements
                .filter { it.paymentMethod.equals("Cash", ignoreCase = true) && it.direction == SettlementDirection.FRIEND_PAID_ME }
                .sumOf { it.amountPaise }

        val cashInHand = cashIncome - cashExpense - cashGivenToFriends + cashReceivedFromFriends

        val totalReceivable = friendBalances.sumOf { it.pendingReceivablePaise }
        val totalPayable = friendBalances.sumOf { it.pendingPayablePaise }

        return DashboardSummary(
            totalSpentPaise = totalSpent,
            todaySpentPaise = todaySpent,
            weekSpentPaise = weekSpent,
            monthSpentPaise = monthSpent,
            lastMonthSpentPaise = lastMonthSpent,
            rangeSpentPaise = rangeSpent,
            totalIncomePaise = totalIncome,
            rangeIncomePaise = rangeIncome,
            availableBalancePaise = availableBalance,
            cashInHandPaise = cashInHand,
            totalReceivableFromFriendsPaise = totalReceivable,
            totalPayableToFriendsPaise = totalPayable
        )
    }

    fun percentageDelta(current: Long, previous: Long): Int? {
        if (previous <= 0L) return null
        return (((current - previous) * 100L) / previous).toInt()
    }
}
