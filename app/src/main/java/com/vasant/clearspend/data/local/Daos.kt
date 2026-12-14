package com.vasant.clearspend.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM expenses WHERE title = :title AND amountPaise = :amountPaise AND dateMillis = :dateMillis AND categoryName = :categoryName")
    suspend fun countMatching(title: String, amountPaise: Long, dateMillis: Long, categoryName: String): Int
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM incomes ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<IncomeEntity>>

    @Query("SELECT * FROM incomes ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<IncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(income: IncomeEntity): Long

    @Update
    suspend fun update(income: IncomeEntity)

    @Delete
    suspend fun delete(income: IncomeEntity)

    @Query("DELETE FROM incomes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM incomes WHERE title = :title AND amountPaise = :amountPaise AND dateMillis = :dateMillis AND category = :category")
    suspend fun countMatching(title: String, amountPaise: Long, dateMillis: Long, category: String): Int
}

@Dao
interface FriendDao {
    @Query("SELECT * FROM friends ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<FriendEntity>>

    @Query("SELECT * FROM friends ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllOnce(): List<FriendEntity>

    @Query("SELECT * FROM friends WHERE id = :id")
    fun observeById(id: Long): Flow<FriendEntity?>

    @Query("SELECT * FROM friends WHERE id = :id")
    suspend fun getById(id: Long): FriendEntity?

    @Query("SELECT * FROM friends WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): FriendEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(friend: FriendEntity): Long

    @Update
    suspend fun update(friend: FriendEntity)

    @Delete
    suspend fun delete(friend: FriendEntity)

    @Query("DELETE FROM friends WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FriendLedgerDao {
    @Query("SELECT * FROM friend_ledger_entries ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<FriendLedgerEntryEntity>>

    @Query("SELECT * FROM friend_ledger_entries ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<FriendLedgerEntryEntity>

    @Query("SELECT * FROM friend_ledger_entries WHERE friendId = :friendId ORDER BY dateMillis DESC, id DESC")
    fun observeByFriend(friendId: Long): Flow<List<FriendLedgerEntryEntity>>

    @Query("SELECT * FROM friend_ledger_entries WHERE friendId = :friendId ORDER BY dateMillis DESC, id DESC")
    suspend fun getByFriendOnce(friendId: Long): List<FriendLedgerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: FriendLedgerEntryEntity): Long

    @Update
    suspend fun update(entry: FriendLedgerEntryEntity)

    @Delete
    suspend fun delete(entry: FriendLedgerEntryEntity)

    @Query("DELETE FROM friend_ledger_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE friend_ledger_entries SET status = :status, updatedAt = :updatedAt WHERE friendId = :friendId AND status != :status")
    suspend fun updateStatusesForFriend(friendId: Long, status: String, updatedAt: Long)

    @Query("SELECT COUNT(*) FROM friend_ledger_entries WHERE friendId = :friendId AND amountPaise = :amountPaise AND entryType = :entryType AND dateMillis = :dateMillis AND description = :description")
    suspend fun countMatching(friendId: Long, amountPaise: Long, entryType: String, dateMillis: Long, description: String): Int
}

@Dao
interface SettlementDao {
    @Query("SELECT * FROM settlements ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<SettlementEntity>

    @Query("SELECT * FROM settlements WHERE friendId = :friendId ORDER BY dateMillis DESC, id DESC")
    fun observeByFriend(friendId: Long): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlements WHERE friendId = :friendId ORDER BY dateMillis DESC, id DESC")
    suspend fun getByFriendOnce(friendId: Long): List<SettlementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(settlement: SettlementEntity): Long

    @Delete
    suspend fun delete(settlement: SettlementEntity)

    @Query("DELETE FROM settlements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM settlements WHERE friendId = :friendId AND amountPaise = :amountPaise AND direction = :direction AND dateMillis = :dateMillis")
    suspend fun countMatching(friendId: Long, amountPaise: Long, direction: String, dateMillis: Long): Int
}

@Dao
interface GroupDao {
    @Query("SELECT * FROM groups ORDER BY createdAt DESC")
    fun observeAllGroups(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups ORDER BY createdAt DESC")
    suspend fun getAllGroupsOnce(): List<GroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: GroupEntity): Long

    @Update
    suspend fun updateGroup(group: GroupEntity)

    @Query("DELETE FROM groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Query("SELECT * FROM group_members ORDER BY isCurrentUser DESC, memberName ASC")
    fun observeAllMembers(): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY isCurrentUser DESC, memberName ASC")
    fun observeMembers(groupId: Long): Flow<List<GroupMemberEntity>>

    @Query("SELECT * FROM group_members ORDER BY id ASC")
    suspend fun getAllMembersOnce(): List<GroupMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: GroupMemberEntity): Long

    @Query("DELETE FROM group_members WHERE id = :memberId")
    suspend fun deleteMemberById(memberId: Long)

    @Query("SELECT * FROM group_expenses ORDER BY dateMillis DESC, id DESC")
    fun observeAllGroupExpenses(): Flow<List<GroupExpenseEntity>>

    @Query("SELECT * FROM group_expenses WHERE groupId = :groupId ORDER BY dateMillis DESC, id DESC")
    fun observeGroupExpenses(groupId: Long): Flow<List<GroupExpenseEntity>>

    @Query("SELECT * FROM group_expenses ORDER BY dateMillis DESC")
    suspend fun getAllGroupExpensesOnce(): List<GroupExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroupExpense(expense: GroupExpenseEntity): Long

    @Update
    suspend fun updateGroupExpense(expense: GroupExpenseEntity)

    @Query("DELETE FROM group_expenses WHERE id = :id")
    suspend fun deleteGroupExpenseById(id: Long)

    @Query("UPDATE group_expenses SET isSettled = 1 WHERE groupId = :groupId")
    suspend fun markAllGroupExpensesSettled(groupId: Long)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY categoryName IS NOT NULL, name ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY id ASC")
    suspend fun getAllOnce(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Update
    suspend fun update(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllOnce(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY sortOrder ASC, name ASC")
    fun observeByType(type: String): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Query("DELETE FROM categories WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomById(id: Long)
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC")
    fun observeAllGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC")
    suspend fun getAllGoalsOnce(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getGoalById(id: Long): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoalEntity): Long

    @Update
    suspend fun updateGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("SELECT * FROM goal_contributions ORDER BY dateMillis DESC, id DESC")
    fun observeAllContributions(): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions WHERE goalId = :goalId ORDER BY dateMillis DESC, id DESC")
    fun observeContributions(goalId: Long): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM goal_contributions ORDER BY dateMillis DESC")
    suspend fun getAllContributionsOnce(): List<GoalContributionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContribution(contribution: GoalContributionEntity): Long
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_transactions ORDER BY nextDueDateMillis ASC")
    fun observeAll(): Flow<List<RecurringTransactionEntity>>

    @Query("SELECT * FROM recurring_transactions WHERE isActive = 1 ORDER BY nextDueDateMillis ASC")
    suspend fun getActiveOnce(): List<RecurringTransactionEntity>

    @Query("SELECT * FROM recurring_transactions ORDER BY id ASC")
    suspend fun getAllOnce(): List<RecurringTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RecurringTransactionEntity): Long

    @Update
    suspend fun update(item: RecurringTransactionEntity)

    @Query("DELETE FROM recurring_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, dueDateMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY dueDateMillis ASC")
    suspend fun getAllOnce(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE isCompleted = 0 AND isEnabled = 1 AND dueDateMillis <= :nowMillis")
    suspend fun getDueReminders(nowMillis: Long): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE entityType = :entityType AND entityId = :entityId ORDER BY timestamp DESC")
    fun observeForEntity(entityType: String, entityId: Long): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLogEntity): Long
}
