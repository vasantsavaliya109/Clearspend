package com.vasant.clearspend

import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.security.SecurityManager
import com.vasant.clearspend.util.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AccountingEngineTest {

    @Test
    fun `rahul partial settlement accounting test case`() {
        // I gave Rahul ₹1,500. Rahul gave me ₹500. Rahul returned ₹400.
        // Expected final receivable: ₹600. Expected payable: ₹0. Expected net balance: ₹600 receivable.
        val friendId = 1L
        val entries = listOf(
            FriendLedgerEntryEntity(
                id = 1,
                friendId = friendId,
                amountPaise = 150_000L, // ₹1,500
                entryType = LedgerEntryType.GIVE_MONEY,
                dateMillis = 1_000L,
                description = "Gave Rahul"
            ),
            FriendLedgerEntryEntity(
                id = 2,
                friendId = friendId,
                amountPaise = 50_000L, // ₹500
                entryType = LedgerEntryType.RECEIVE_MONEY,
                dateMillis = 2_000L,
                description = "Rahul gave me"
            )
        )
        val settlements = listOf(
            SettlementEntity(
                id = 1,
                friendId = friendId,
                amountPaise = 40_000L, // ₹400
                direction = SettlementDirection.FRIEND_PAID_ME,
                dateMillis = 3_000L,
                notes = "Partial repayment"
            )
        )

        val summary = AccountingEngine.calculateFriendBalance(friendId, entries, settlements)

        assertEquals(60_000L, summary.pendingReceivablePaise)
        assertEquals(0L, summary.pendingPayablePaise)
        assertEquals(60_000L, summary.netBalancePaise)
        assertEquals(40_000L, summary.settledAmountPaise)
        assertEquals(FriendBalanceLabel.THEY_OWE_YOU, summary.label)
        assertEquals(150_000L, summary.totalIGaveThemPaise)
        assertEquals(50_000L, summary.totalTheyGaveMePaise)
    }

    @Test
    fun `amit payable partial settlement accounting test case`() {
        // I owe Amit ₹800. I pay Amit ₹300. Expected payable: ₹500.
        val friendId = 2L
        val entries = listOf(
            FriendLedgerEntryEntity(
                id = 1,
                friendId = friendId,
                amountPaise = 80_000L, // ₹800
                entryType = LedgerEntryType.RECEIVE_MONEY,
                dateMillis = 1_000L,
                description = "Borrowed from Amit"
            )
        )
        val settlements = listOf(
            SettlementEntity(
                id = 1,
                friendId = friendId,
                amountPaise = 30_000L, // ₹300
                direction = SettlementDirection.I_PAID_FRIEND,
                dateMillis = 2_000L,
                notes = "Paid partial"
            )
        )

        val summary = AccountingEngine.calculateFriendBalance(friendId, entries, settlements)

        assertEquals(0L, summary.pendingReceivablePaise)
        assertEquals(50_000L, summary.pendingPayablePaise)
        assertEquals(-50_000L, summary.netBalancePaise)
        assertEquals(FriendBalanceLabel.YOU_OWE_THEM, summary.label)
    }

    @Test
    fun `full settlement clears pending balance without erasing history`() {
        val friendId = 3L
        val entries = listOf(
            FriendLedgerEntryEntity(
                id = 1,
                friendId = friendId,
                amountPaise = 100_000L,
                entryType = LedgerEntryType.EXPENSE_FOR_FRIEND,
                dateMillis = 1000L,
                description = "Movie tickets"
            )
        )
        val settlements = listOf(
            SettlementEntity(
                id = 1,
                friendId = friendId,
                amountPaise = 100_000L,
                direction = SettlementDirection.FRIEND_PAID_ME,
                dateMillis = 2000L
            )
        )
        val summary = AccountingEngine.calculateFriendBalance(friendId, entries, settlements)
        assertEquals(0L, summary.netBalancePaise)
        assertEquals(0L, summary.pendingReceivablePaise)
        assertEquals(0L, summary.pendingPayablePaise)
        assertEquals(100_000L, summary.settledAmountPaise)
        assertEquals(FriendBalanceLabel.SETTLED, summary.label)
    }

    @Test
    fun `group equal and percentage splits preserve every single paise and simplify debts`() {
        // ₹100.00 (10,000 paise) split equally 3 ways -> 3334 + 3333 + 3333 = 10,000
        val equal = AccountingEngine.splitEqualPaise(10_000L, listOf(1L, 2L, 3L))
        assertEquals(10_000L, equal.values.sum())
        assertEquals(3334L, equal[1L])
        assertEquals(3333L, equal[2L])

        // Percentage split 50 / 30 / 20 of ₹1,000
        val pct = AccountingEngine.splitByPercentagePaise(100_000L, mapOf(1L to 50, 2L to 30, 3L to 20))
        assertEquals(50_000L, pct[1L])
        assertEquals(30_000L, pct[2L])
        assertEquals(20_000L, pct[3L])

        val m1 = GroupMemberEntity(id = 1, groupId = 1, memberName = "Me", isCurrentUser = true)
        val m2 = GroupMemberEntity(id = 2, groupId = 1, memberName = "Rahul")
        val m3 = GroupMemberEntity(id = 3, groupId = 1, memberName = "Amit")
        val gExp = GroupExpenseEntity(
            id = 1,
            groupId = 1,
            title = "Dinner",
            totalAmountPaise = 90_000L,
            paidByMemberId = 1L,
            splitType = SplitType.EQUAL,
            splitsJson = AccountingEngine.encodeSplitsJson(AccountingEngine.splitEqualPaise(90_000L, listOf(1L, 2L, 3L))),
            dateMillis = 1000L
        )
        val balances = AccountingEngine.calculateGroupBalances(listOf(m1, m2, m3), listOf(gExp))
        assertEquals(60_000L, balances.first { it.member.id == 1L }.netPaise)
        assertEquals(-30_000L, balances.first { it.member.id == 2L }.netPaise)

        val transfers = AccountingEngine.simplifyGroupDebts(balances)
        assertEquals(2, transfers.size)
        assertEquals(60_000L, transfers.sumOf { it.amountPaise })
    }

    @Test
    fun `budget progress accurately computes thresholds and remaining amount`() {
        val now = System.currentTimeMillis()
        val budget = BudgetEntity(
            id = 1,
            name = "Food Budget",
            categoryName = "Food",
            limitPaise = 100_000L, // ₹1,000
            periodType = BudgetPeriod.MONTHLY,
            alertThresholds = "50,75,90,100"
        )
        val expenses = listOf(
            ExpenseEntity(id = 1, title = "Lunch", amountPaise = 80_000L, categoryName = "Food", dateMillis = now),
            ExpenseEntity(id = 2, title = "Bus", amountPaise = 20_000L, categoryName = "Transport", dateMillis = now)
        )
        val progress = AccountingEngine.calculateBudgetProgress(budget, expenses, now)
        assertEquals(80_000L, progress.spentPaise)
        assertEquals(20_000L, progress.remainingPaise)
        assertEquals(80, progress.percentUsed)
        assertEquals(BudgetAlertLevel.WARNING_75, progress.alertLevel)
        assertEquals(listOf(50, 75), progress.triggeredThresholds)
    }

    @Test
    fun `dashboard never mixes friend ledger into personal expenses`() {
        val now = System.currentTimeMillis()
        val expenses = listOf(
            ExpenseEntity(id = 1, title = "Bus", amountPaise = 10_000L, categoryName = "Transport", dateMillis = now, paymentMethod = "Cash")
        )
        val incomes = listOf(
            IncomeEntity(id = 1, title = "Pocket Money", amountPaise = 200_000L, category = "Pocket Money", dateMillis = now, paymentMethod = "Cash")
        )
        val friendEntries = listOf(
            FriendLedgerEntryEntity(id = 1, friendId = 1, amountPaise = 50_000L, entryType = LedgerEntryType.GIVE_MONEY, dateMillis = now, description = "Loan", paymentMethod = "Cash")
        )
        val friendBalances = listOf(AccountingEngine.calculateFriendBalance(1L, friendEntries, emptyList()))

        val dashboard = AccountingEngine.calculateDashboardSummary(
            expenses = expenses,
            incomes = incomes,
            friendBalances = friendBalances,
            ledgerEntries = friendEntries,
            settlements = emptyList(),
            selectedRangeStart = 0L,
            selectedRangeEnd = Long.MAX_VALUE,
            nowMillis = now
        )

        assertEquals(10_000L, dashboard.totalSpentPaise)
        assertEquals(200_000L, dashboard.totalIncomePaise)
        assertEquals(190_000L, dashboard.availableBalancePaise)
        assertEquals(140_000L, dashboard.cashInHandPaise) // 2000 - 100 - 500 cash given to friend
        assertEquals(50_000L, dashboard.totalReceivableFromFriendsPaise)
        assertEquals(0L, dashboard.totalPayableToFriendsPaise)
    }

    @Test
    fun `money utils parses and formats Indian currency accurately`() {
        assertEquals(150_050L, MoneyUtils.parseRupeesToPaise("1,500.50"))
        assertEquals(150_000L, MoneyUtils.parseRupeesToPaise("1500"))
        assertNull(MoneyUtils.parseRupeesToPaise("-50"))
        assertEquals("₹1,50,000", MoneyUtils.formatPaise(15_000_000L, "INR"))
        assertEquals("₹1,500.50", MoneyUtils.formatPaise(150_050L, "INR"))
    }

    @Test
    fun `pin hashing never stores plaintext and verifies accurately`() {
        val stored = SecurityManager.hashAndProtectPin("4829")
        assertFalse(stored.contains("4829"))
        assertTrue(SecurityManager.verifyPin("4829", stored))
        assertFalse(SecurityManager.verifyPin("0000", stored))
    }

    @Test
    fun `utc date picker conversion avoids off by one day drift across timezones`() {
        val originalTz = TimeZone.getDefault()
        try {
            // Test in negative UTC offset (America/Los_Angeles) where raw UTC midnight shifts to previous day
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
            val localDate = DateUtils.millisForDate(2026, Calendar.MARCH, 15)
            val utcPickerMillis = DateUtils.localMillisToUtcPickerMillis(localDate)
            val convertedBack = DateUtils.utcPickerMillisToLocalDate(utcPickerMillis, preserveTimeFromMillis = localDate)

            assertEquals("2026-03-15", DateUtils.dayKey(convertedBack))

            // Test in positive UTC offset (Asia/Kolkata)
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"))
            val localDateIst = DateUtils.millisForDate(2026, Calendar.DECEMBER, 31)
            val utcPickerIst = DateUtils.localMillisToUtcPickerMillis(localDateIst)
            val convertedIst = DateUtils.utcPickerMillisToLocalDate(utcPickerIst, preserveTimeFromMillis = localDateIst)

            assertEquals("2026-12-31", DateUtils.dayKey(convertedIst))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }
}
