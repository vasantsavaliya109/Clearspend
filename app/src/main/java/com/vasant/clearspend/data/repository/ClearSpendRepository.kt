package com.vasant.clearspend.data.repository

import androidx.room.withTransaction
import com.vasant.clearspend.data.local.*
import com.vasant.clearspend.util.AccountingEngine
import com.vasant.clearspend.util.DateUtils
import com.vasant.clearspend.util.MoneyUtils
import kotlinx.coroutines.flow.Flow

class ClearSpendRepository(private val db: ClearSpendDatabase) {

    private val expenseDao = db.expenseDao()
    private val incomeDao = db.incomeDao()
    private val friendDao = db.friendDao()
    private val ledgerDao = db.friendLedgerDao()
    private val settlementDao = db.settlementDao()
    private val groupDao = db.groupDao()
    private val budgetDao = db.budgetDao()
    private val categoryDao = db.categoryDao()
    private val goalDao = db.savingsGoalDao()
    private val recurringDao = db.recurringDao()
    private val reminderDao = db.reminderDao()
    private val auditLogDao = db.auditLogDao()

    val expenses: Flow<List<ExpenseEntity>> = expenseDao.observeAll()
    val incomes: Flow<List<IncomeEntity>> = incomeDao.observeAll()
    val friends: Flow<List<FriendEntity>> = friendDao.observeAll()
    val allLedgerEntries: Flow<List<FriendLedgerEntryEntity>> = ledgerDao.observeAll()
    val allSettlements: Flow<List<SettlementEntity>> = settlementDao.observeAll()
    val groups: Flow<List<GroupEntity>> = groupDao.observeAllGroups()
    val allGroupMembers: Flow<List<GroupMemberEntity>> = groupDao.observeAllMembers()
    val allGroupExpenses: Flow<List<GroupExpenseEntity>> = groupDao.observeAllGroupExpenses()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = goalDao.observeAllGoals()
    val allGoalContributions: Flow<List<GoalContributionEntity>> = goalDao.observeAllContributions()
    val recurringTransactions: Flow<List<RecurringTransactionEntity>> = recurringDao.observeAll()
    val reminders: Flow<List<ReminderEntity>> = reminderDao.observeAll()
    val recentAuditLogs: Flow<List<AuditLogEntity>> = auditLogDao.observeRecent()

    suspend fun ensureDefaultCategories() {
        val existing = categoryDao.getAllOnce()
        if (existing.isEmpty()) {
            categoryDao.insertAll(ClearSpendDatabase.defaultCategories)
        }
    }

    // --- Expenses ---
    suspend fun addExpense(expense: ExpenseEntity): Long {
        val now = System.currentTimeMillis()
        val id = expenseDao.insert(expense.copy(createdAt = now, updatedAt = now))
        auditLogDao.insert(
            AuditLogEntity(
                entityType = "EXPENSE",
                entityId = id,
                action = "CREATED",
                summary = "Expense '${expense.title}' (${MoneyUtils.formatPaise(expense.amountPaise)})"
            )
        )
        return id
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        val updated = expense.copy(updatedAt = System.currentTimeMillis())
        expenseDao.update(updated)
        auditLogDao.insert(
            AuditLogEntity(
                entityType = "EXPENSE",
                entityId = expense.id,
                action = "UPDATED",
                summary = "Updated expense '${expense.title}' (${MoneyUtils.formatPaise(expense.amountPaise)})"
            )
        )
    }

    suspend fun duplicateExpense(expense: ExpenseEntity): Long {
        val now = System.currentTimeMillis()
        return addExpense(
            expense.copy(
                id = 0,
                dateMillis = now,
                isRecurringGenerated = false,
                recurringId = null,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.delete(expense)
        auditLogDao.insert(
            AuditLogEntity(
                entityType = "EXPENSE",
                entityId = expense.id,
                action = "DELETED",
                summary = "Deleted expense '${expense.title}' (${MoneyUtils.formatPaise(expense.amountPaise)})"
            )
        )
    }

    // --- Incomes ---
    suspend fun addIncome(income: IncomeEntity): Long {
        val now = System.currentTimeMillis()
        return incomeDao.insert(income.copy(createdAt = now, updatedAt = now))
    }

    suspend fun updateIncome(income: IncomeEntity) {
        incomeDao.update(income.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteIncome(income: IncomeEntity) {
        incomeDao.delete(income)
    }

    // --- Friends & Ledger ---
    suspend fun addFriend(friend: FriendEntity): Long {
        val now = System.currentTimeMillis()
        val id = friendDao.insert(friend.copy(createdAt = now, updatedAt = now))
        auditLogDao.insert(
            AuditLogEntity(
                entityType = "FRIEND",
                entityId = id,
                action = "CREATED",
                summary = "Added friend profile '${friend.name}'"
            )
        )
        return id
    }

    suspend fun updateFriend(friend: FriendEntity) {
        friendDao.update(friend.copy(updatedAt = System.currentTimeMillis()))
        auditLogDao.insert(
            AuditLogEntity(
                entityType = "FRIEND",
                entityId = friend.id,
                action = "UPDATED",
                summary = "Updated friend profile '${friend.name}'"
            )
        )
    }

    suspend fun deleteFriend(friend: FriendEntity) {
        friendDao.delete(friend)
    }

    suspend fun addFriendLedgerEntry(entry: FriendLedgerEntryEntity, createReminder: Boolean = false): Long {
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val entryId = ledgerDao.insert(entry.copy(createdAt = now, updatedAt = now))
            val friend = friendDao.getById(entry.friendId)
            val directionLabel = when (entry.entryType) {
                LedgerEntryType.GIVE_MONEY -> "Gave money to"
                LedgerEntryType.RECEIVE_MONEY -> "Received money from"
                LedgerEntryType.EXPENSE_FOR_FRIEND -> "Spent on"
                LedgerEntryType.EXPENSE_PAID_BY_FRIEND -> "Paid by"
                else -> "Ledger entry for"
            }
            auditLogDao.insert(
                AuditLogEntity(
                    entityType = "FRIEND",
                    entityId = entry.friendId,
                    action = "CREATED",
                    summary = "$directionLabel ${friend?.name ?: "Friend"}: ${MoneyUtils.formatPaise(entry.amountPaise)} — ${entry.description}"
                )
            )
            if (createReminder && entry.dueDateMillis != null) {
                reminderDao.insert(
                    ReminderEntity(
                        title = "Repayment: ${friend?.name ?: "Friend"}",
                        message = "${entry.description} (${MoneyUtils.formatPaise(entry.amountPaise)})",
                        type = ReminderType.FRIEND_REPAYMENT,
                        dueDateMillis = entry.dueDateMillis,
                        friendId = entry.friendId,
                        amountPaise = entry.amountPaise
                    )
                )
            }
            recomputeFriendLedgerStatuses(entry.friendId)
            entryId
        }
    }

    suspend fun updateFriendLedgerEntry(entry: FriendLedgerEntryEntity) {
        db.withTransaction {
            ledgerDao.update(entry.copy(updatedAt = System.currentTimeMillis()))
            recomputeFriendLedgerStatuses(entry.friendId)
            auditLogDao.insert(
                AuditLogEntity(
                    entityType = "FRIEND",
                    entityId = entry.friendId,
                    action = "UPDATED",
                    summary = "Edited ledger entry '${entry.description}' (${MoneyUtils.formatPaise(entry.amountPaise)})"
                )
            )
        }
    }

    suspend fun deleteFriendLedgerEntry(entry: FriendLedgerEntryEntity) {
        db.withTransaction {
            ledgerDao.delete(entry)
            recomputeFriendLedgerStatuses(entry.friendId)
            auditLogDao.insert(
                AuditLogEntity(
                    entityType = "FRIEND",
                    entityId = entry.friendId,
                    action = "DELETED",
                    summary = "Deleted ledger entry '${entry.description}' (${MoneyUtils.formatPaise(entry.amountPaise)})"
                )
            )
        }
    }

    suspend fun recordSettlement(settlement: SettlementEntity): Long {
        return db.withTransaction {
            val id = settlementDao.insert(settlement.copy(createdAt = System.currentTimeMillis()))
            val friend = friendDao.getById(settlement.friendId)
            val directionText = if (settlement.direction == SettlementDirection.FRIEND_PAID_ME) {
                "${friend?.name ?: "Friend"} returned"
            } else {
                "You paid ${friend?.name ?: "Friend"}"
            }
            recomputeFriendLedgerStatuses(settlement.friendId)
            auditLogDao.insert(
                AuditLogEntity(
                    entityType = "FRIEND",
                    entityId = settlement.friendId,
                    action = "SETTLED",
                    summary = "Settlement: $directionText ${MoneyUtils.formatPaise(settlement.amountPaise)} via ${settlement.paymentMethod}"
                )
            )
            id
        }
    }

    suspend fun deleteSettlement(settlement: SettlementEntity) {
        db.withTransaction {
            settlementDao.delete(settlement)
            recomputeFriendLedgerStatuses(settlement.friendId)
            auditLogDao.insert(
                AuditLogEntity(
                    entityType = "FRIEND",
                    entityId = settlement.friendId,
                    action = "DELETED",
                    summary = "Removed settlement of ${MoneyUtils.formatPaise(settlement.amountPaise)}"
                )
            )
        }
    }

    private suspend fun recomputeFriendLedgerStatuses(friendId: Long) {
        val entries = ledgerDao.getByFriendOnce(friendId)
        val settlements = settlementDao.getByFriendOnce(friendId)
        val summary = AccountingEngine.calculateFriendBalance(friendId, entries, settlements)
        val newStatus = when {
            summary.netBalancePaise == 0L && entries.isNotEmpty() -> LedgerStatus.SETTLED
            summary.settledAmountPaise > 0L -> LedgerStatus.PARTIAL
            else -> LedgerStatus.PENDING
        }
        ledgerDao.updateStatusesForFriend(friendId, newStatus, System.currentTimeMillis())
    }

    // --- Groups & Split Expenses ---
    suspend fun createGroup(name: String, description: String, selectedFriends: List<FriendEntity>, currentUserName: String): Long {
        return db.withTransaction {
            val groupId = groupDao.insertGroup(GroupEntity(name = name.trim(), description = description.trim()))
            groupDao.insertMember(
                GroupMemberEntity(
                    groupId = groupId,
                    friendId = null,
                    memberName = currentUserName.ifBlank { "Me" },
                    isCurrentUser = true
                )
            )
            for (friend in selectedFriends) {
                groupDao.insertMember(
                    GroupMemberEntity(
                        groupId = groupId,
                        friendId = friend.id,
                        memberName = friend.name,
                        isCurrentUser = false
                    )
                )
            }
            groupId
        }
    }

    suspend fun deleteGroup(groupId: Long) = groupDao.deleteGroupById(groupId)

    suspend fun addMemberToGroup(groupId: Long, friend: FriendEntity): Long =
        groupDao.insertMember(GroupMemberEntity(groupId = groupId, friendId = friend.id, memberName = friend.name, isCurrentUser = false))

    suspend fun addGroupExpense(expense: GroupExpenseEntity): Long = groupDao.insertGroupExpense(expense)

    suspend fun deleteGroupExpense(expenseId: Long) = groupDao.deleteGroupExpenseById(expenseId)

    suspend fun settleGroupAll(groupId: Long) = groupDao.markAllGroupExpensesSettled(groupId)

    // --- Budgets ---
    suspend fun saveBudget(budget: BudgetEntity): Long = budgetDao.insert(budget)
    suspend fun updateBudget(budget: BudgetEntity) = budgetDao.update(budget)
    suspend fun deleteBudget(budgetId: Long) = budgetDao.deleteById(budgetId)

    // --- Categories ---
    suspend fun addCustomCategory(name: String, iconKey: String, colorHex: String, type: String): Long {
        return categoryDao.insert(
            CategoryEntity(
                name = name.trim(),
                iconKey = iconKey,
                colorHex = colorHex,
                type = type,
                isCustom = true,
                sortOrder = 500
            )
        )
    }

    suspend fun deleteCustomCategory(id: Long) = categoryDao.deleteCustomById(id)

    // --- Savings Goals ---
    suspend fun addSavingsGoal(goal: SavingsGoalEntity): Long = goalDao.insertGoal(goal)
    suspend fun updateSavingsGoal(goal: SavingsGoalEntity) = goalDao.updateGoal(goal)
    suspend fun deleteSavingsGoal(id: Long) = goalDao.deleteGoalById(id)

    suspend fun recordGoalContribution(goalId: Long, amountPaise: Long, type: String, notes: String) {
        db.withTransaction {
            val goal = goalDao.getGoalById(goalId) ?: return@withTransaction
            val delta = if (type == GoalContributionType.DEPOSIT) amountPaise else -amountPaise
            val newSaved = (goal.currentSavedPaise + delta).coerceAtLeast(0L)
            goalDao.insertContribution(
                GoalContributionEntity(
                    goalId = goalId,
                    amountPaise = amountPaise,
                    type = type,
                    dateMillis = System.currentTimeMillis(),
                    notes = notes.trim()
                )
            )
            goalDao.updateGoal(goal.copy(currentSavedPaise = newSaved))
        }
    }

    // --- Recurring Transactions (Idempotent, zero duplicates) ---
    suspend fun saveRecurring(item: RecurringTransactionEntity): Long = recurringDao.insert(item)
    suspend fun updateRecurring(item: RecurringTransactionEntity) = recurringDao.update(item)
    suspend fun deleteRecurring(id: Long) = recurringDao.deleteById(id)

    suspend fun processDueRecurringTransactions(nowMillis: Long = System.currentTimeMillis()): Int {
        var createdCount = 0
        val activeList = recurringDao.getActiveOnce()
        for (rule in activeList) {
            if (rule.nextDueDateMillis > nowMillis) continue
            db.withTransaction {
                var cursorDue = rule.nextDueDateMillis
                var lastKey = rule.lastProcessedKey
                var safetyGuard = 0
                while (cursorDue <= nowMillis && safetyGuard < 31) {
                    val periodKey = DateUtils.periodKeyForFrequency(rule.frequency, cursorDue)
                    if (periodKey != lastKey) {
                        expenseDao.insert(
                            ExpenseEntity(
                                title = rule.title,
                                amountPaise = rule.amountPaise,
                                categoryId = rule.categoryId,
                                categoryName = rule.categoryName,
                                dateMillis = cursorDue,
                                paymentMethod = rule.paymentMethod,
                                description = "Recurring (${rule.frequency.lowercase()})",
                                notes = rule.notes,
                                isRecurringGenerated = true,
                                recurringId = rule.id,
                                createdAt = nowMillis,
                                updatedAt = nowMillis
                            )
                        )
                        lastKey = periodKey
                        createdCount++
                    }
                    cursorDue = DateUtils.nextDueDate(cursorDue, rule.frequency)
                    safetyGuard++
                }
                recurringDao.update(
                    rule.copy(
                        nextDueDateMillis = cursorDue,
                        lastProcessedKey = lastKey
                    )
                )
            }
        }
        return createdCount
    }

    // --- Reminders ---
    suspend fun saveReminder(reminder: ReminderEntity): Long = reminderDao.insert(reminder)
    suspend fun updateReminder(reminder: ReminderEntity) = reminderDao.update(reminder)
    suspend fun deleteReminder(id: Long) = reminderDao.deleteById(id)
    suspend fun getDueReminders(nowMillis: Long = System.currentTimeMillis()): List<ReminderEntity> =
        reminderDao.getDueReminders(nowMillis)

    // --- Snapshot helpers for Backup/Export ---
    suspend fun getFullSnapshot(): DatabaseSnapshot = DatabaseSnapshot(
        expenses = expenseDao.getAllOnce(),
        incomes = incomeDao.getAllOnce(),
        friends = friendDao.getAllOnce(),
        ledgerEntries = ledgerDao.getAllOnce(),
        settlements = settlementDao.getAllOnce(),
        groups = groupDao.getAllGroupsOnce(),
        groupMembers = groupDao.getAllMembersOnce(),
        groupExpenses = groupDao.getAllGroupExpensesOnce(),
        budgets = budgetDao.getAllOnce(),
        categories = categoryDao.getAllOnce(),
        savingsGoals = goalDao.getAllGoalsOnce(),
        goalContributions = goalDao.getAllContributionsOnce(),
        recurring = recurringDao.getAllOnce(),
        reminders = reminderDao.getAllOnce()
    )

    suspend fun restoreFromSnapshot(snapshot: DatabaseSnapshot, replaceExisting: Boolean): RestoreResult {
        return db.withTransaction {
            if (replaceExisting) {
                db.clearAllTables()
                categoryDao.insertAll(ClearSpendDatabase.defaultCategories)
            }

            var importedCount = 0
            var skippedCount = 0

            for (cat in snapshot.categories) {
                if (cat.isCustom) {
                    categoryDao.insert(cat.copy(id = 0))
                    importedCount++
                }
            }

            for (exp in snapshot.expenses) {
                val exists = expenseDao.countMatching(exp.title, exp.amountPaise, exp.dateMillis, exp.categoryName) > 0
                if (!exists) {
                    expenseDao.insert(exp.copy(id = 0))
                    importedCount++
                } else {
                    skippedCount++
                }
            }

            for (inc in snapshot.incomes) {
                val exists = incomeDao.countMatching(inc.title, inc.amountPaise, inc.dateMillis, inc.category) > 0
                if (!exists) {
                    incomeDao.insert(inc.copy(id = 0))
                    importedCount++
                } else {
                    skippedCount++
                }
            }

            val friendIdMap = mutableMapOf<Long, Long>()
            for (f in snapshot.friends) {
                val existing = friendDao.findByName(f.name)
                if (existing != null) {
                    friendIdMap[f.id] = existing.id
                    skippedCount++
                } else {
                    val newId = friendDao.insert(f.copy(id = 0))
                    friendIdMap[f.id] = newId
                    importedCount++
                }
            }

            for (e in snapshot.ledgerEntries) {
                val mappedFriendId = friendIdMap[e.friendId] ?: continue
                val exists = ledgerDao.countMatching(mappedFriendId, e.amountPaise, e.entryType, e.dateMillis, e.description) > 0
                if (!exists) {
                    ledgerDao.insert(e.copy(id = 0, friendId = mappedFriendId))
                    importedCount++
                } else {
                    skippedCount++
                }
            }

            for (s in snapshot.settlements) {
                val mappedFriendId = friendIdMap[s.friendId] ?: continue
                val exists = settlementDao.countMatching(mappedFriendId, s.amountPaise, s.direction, s.dateMillis) > 0
                if (!exists) {
                    settlementDao.insert(s.copy(id = 0, friendId = mappedFriendId, ledgerEntryId = null))
                    importedCount++
                } else {
                    skippedCount++
                }
            }

            // Groups, Members & Group Expenses with relational ID remapping
            val existingGroups = groupDao.getAllGroupsOnce()
            val groupIdMap = mutableMapOf<Long, Long>()
            val memberIdMap = mutableMapOf<Long, Long>()
            for (g in snapshot.groups) {
                val dup = existingGroups.firstOrNull { it.name.equals(g.name, ignoreCase = true) }
                if (dup != null) {
                    groupIdMap[g.id] = dup.id
                    skippedCount++
                } else {
                    val newGroupId = groupDao.insertGroup(g.copy(id = 0))
                    groupIdMap[g.id] = newGroupId
                    importedCount++
                    val oldMembers = snapshot.groupMembers.filter { it.groupId == g.id }
                    for (m in oldMembers) {
                        val newMemberId = groupDao.insertMember(
                            m.copy(
                                id = 0,
                                groupId = newGroupId,
                                friendId = m.friendId?.let { friendIdMap[it] }
                            )
                        )
                        memberIdMap[m.id] = newMemberId
                    }
                    val oldExpenses = snapshot.groupExpenses.filter { it.groupId == g.id }
                    for (ge in oldExpenses) {
                        val remappedPayer = memberIdMap[ge.paidByMemberId] ?: continue
                        val oldSplits = AccountingEngine.decodeSplitsJson(ge.splitsJson)
                        val newSplits = oldSplits.mapNotNull { (oldMemId, share) ->
                            memberIdMap[oldMemId]?.let { it to share }
                        }.toMap()
                        groupDao.insertGroupExpense(
                            ge.copy(
                                id = 0,
                                groupId = newGroupId,
                                paidByMemberId = remappedPayer,
                                splitsJson = AccountingEngine.encodeSplitsJson(newSplits)
                            )
                        )
                        importedCount++
                    }
                }
            }

            val existingBudgets = budgetDao.getAllOnce()
            for (b in snapshot.budgets) {
                val dup = existingBudgets.any { it.name == b.name && it.limitPaise == b.limitPaise && it.categoryName == b.categoryName }
                if (!dup) {
                    budgetDao.insert(b.copy(id = 0))
                    importedCount++
                } else {
                    skippedCount++
                }
            }

            val existingGoals = goalDao.getAllGoalsOnce()
            val goalIdMap = mutableMapOf<Long, Long>()
            for (g in snapshot.savingsGoals) {
                val dup = existingGoals.firstOrNull { it.name.equals(g.name, ignoreCase = true) }
                if (dup != null) {
                    goalIdMap[g.id] = dup.id
                    skippedCount++
                } else {
                    val newId = goalDao.insertGoal(g.copy(id = 0))
                    goalIdMap[g.id] = newId
                    importedCount++
                }
            }
            for (c in snapshot.goalContributions) {
                val mappedGoalId = goalIdMap[c.goalId] ?: continue
                goalDao.insertContribution(c.copy(id = 0, goalId = mappedGoalId))
                importedCount++
            }

            for (r in snapshot.recurring) {
                recurringDao.insert(r.copy(id = 0))
                importedCount++
            }
            for (rem in snapshot.reminders) {
                val mappedFriend = rem.friendId?.let { friendIdMap[it] }
                reminderDao.insert(rem.copy(id = 0, friendId = mappedFriend))
                importedCount++
            }

            for (newFriendId in friendIdMap.values.distinct()) {
                recomputeFriendLedgerStatuses(newFriendId)
            }

            RestoreResult(importedCount = importedCount, skippedDuplicates = skippedCount)
        }
    }
}

data class DatabaseSnapshot(
    val expenses: List<ExpenseEntity>,
    val incomes: List<IncomeEntity>,
    val friends: List<FriendEntity>,
    val ledgerEntries: List<FriendLedgerEntryEntity>,
    val settlements: List<SettlementEntity>,
    val groups: List<GroupEntity>,
    val groupMembers: List<GroupMemberEntity>,
    val groupExpenses: List<GroupExpenseEntity>,
    val budgets: List<BudgetEntity>,
    val categories: List<CategoryEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val goalContributions: List<GoalContributionEntity>,
    val recurring: List<RecurringTransactionEntity>,
    val reminders: List<ReminderEntity>
)

data class RestoreResult(
    val importedCount: Int,
    val skippedDuplicates: Int
)
