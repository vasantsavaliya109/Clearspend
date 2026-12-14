package com.vasant.clearspend

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vasant.clearspend.data.export.BackupExportManager
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.data.preferences.UserPreferencesRepository
import com.vasant.clearspend.data.repository.ClearSpendRepository
import com.vasant.clearspend.ui.ClearSpendApp
import com.vasant.clearspend.ui.ClearSpendViewModel
import com.vasant.clearspend.ui.theme.ClearSpendTheme
import com.vasant.clearspend.util.AccountingEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClearSpendDatabaseAndUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: ClearSpendDatabase
    private lateinit var repository: ClearSpendRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ClearSpendDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ClearSpendRepository(db)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `room repository crud, recurring idempotency, groups backup, and restore skip duplicates`() = runBlocking {
        repository.ensureDefaultCategories()

        // Expense CRUD
        val expId = repository.addExpense(
            ExpenseEntity(title = "College Bus", amountPaise = 4_500L, categoryName = "Transport", dateMillis = 1_700_000_000_000L)
        )
        val saved = db.expenseDao().getById(expId)!!
        assertEquals("College Bus", saved.title)
        repository.updateExpense(saved.copy(amountPaise = 5_000L))
        assertEquals(5_000L, db.expenseDao().getById(expId)!!.amountPaise)

        // Friend Ledger + Partial Settlement (Rahul test case in Room)
        val rahulId = repository.addFriend(FriendEntity(name = "Rahul"))
        val rahul = db.friendDao().getById(rahulId)!!
        repository.addFriendLedgerEntry(
            FriendLedgerEntryEntity(friendId = rahulId, amountPaise = 150_000L, entryType = LedgerEntryType.GIVE_MONEY, dateMillis = 1000L, description = "Loan")
        )
        repository.addFriendLedgerEntry(
            FriendLedgerEntryEntity(friendId = rahulId, amountPaise = 50_000L, entryType = LedgerEntryType.RECEIVE_MONEY, dateMillis = 2000L, description = "Returned part")
        )
        repository.recordSettlement(
            SettlementEntity(friendId = rahulId, amountPaise = 40_000L, direction = SettlementDirection.FRIEND_PAID_ME, dateMillis = 3000L)
        )
        val rahulBalance = AccountingEngine.calculateFriendBalance(
            rahulId,
            db.friendLedgerDao().getByFriendOnce(rahulId),
            db.settlementDao().getByFriendOnce(rahulId)
        )
        assertEquals(60_000L, rahulBalance.pendingReceivablePaise)
        assertEquals(0L, rahulBalance.pendingPayablePaise)

        // Group creation for backup verification
        repository.createGroup("Goa Trip", "College trip", listOf(rahul), "Vasant")

        // Idempotent Recurring Processing (running twice must NOT duplicate)
        val now = System.currentTimeMillis()
        repository.saveRecurring(
            RecurringTransactionEntity(
                title = "Monthly Recharge",
                amountPaise = 29_900L,
                categoryName = "Mobile Recharge",
                frequency = RecurringFrequency.MONTHLY,
                nextDueDateMillis = now - 1000L
            )
        )
        val firstRun = repository.processDueRecurringTransactions(now)
        val secondRun = repository.processDueRecurringTransactions(now)
        assertEquals(1, firstRun)
        assertEquals(0, secondRun)

        // Backup & Restore duplicate prevention (including groups)
        val snapshot = repository.getFullSnapshot()
        assertEquals(1, snapshot.groups.size)
        val json = BackupExportManager.serializeBackupJson(snapshot)
        val parsed = BackupExportManager.parseAndValidateBackupJson(json)
        assertEquals(snapshot.expenses.size, parsed.expenses.size)
        assertEquals(snapshot.friends.size, parsed.friends.size)
        assertEquals(snapshot.groups.size, parsed.groups.size)

        val restoreResult = repository.restoreFromSnapshot(parsed, replaceExisting = false)
        assertTrue(restoreResult.skippedDuplicates >= 2)
    }

    @Test
    fun `compose ui renders clearspend dashboard, morphing quick add menu, and bottom tabs`() {
        val prefs = UserPreferencesRepository(context)
        val vm = ClearSpendViewModel(repository, prefs)

        composeTestRule.setContent {
            ClearSpendTheme {
                ClearSpendApp(
                    viewModel = vm,
                    isLocked = false,
                    onRequestBiometric = {},
                    onUnlocked = {},
                    skipSplash = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_add_fab").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Expense").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add Income").assertIsDisplayed()
        composeTestRule.onNodeWithText("Give Money to Friend").assertIsDisplayed()
        composeTestRule.onNodeWithText("Receive Money from Friend").assertIsDisplayed()
        composeTestRule.onNodeWithText("Record Settlement").assertIsDisplayed()

        composeTestRule.onNodeWithTag("quick_add_close").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_friends").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("friends_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_more").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("more_screen").assertIsDisplayed()
    }
}
