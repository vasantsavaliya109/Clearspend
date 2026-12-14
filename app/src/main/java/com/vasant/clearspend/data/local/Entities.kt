package com.vasant.clearspend.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object LedgerEntryType {
    const val GIVE_MONEY = "GIVE_MONEY"
    const val RECEIVE_MONEY = "RECEIVE_MONEY"
    const val EXPENSE_FOR_FRIEND = "EXPENSE_FOR_FRIEND"
    const val EXPENSE_PAID_BY_FRIEND = "EXPENSE_PAID_BY_FRIEND"
}

object SettlementDirection {
    const val FRIEND_PAID_ME = "FRIEND_PAID_ME"
    const val I_PAID_FRIEND = "I_PAID_FRIEND"
}

object LedgerStatus {
    const val PENDING = "PENDING"
    const val PARTIAL = "PARTIAL"
    const val SETTLED = "SETTLED"
}

object SplitType {
    const val EQUAL = "EQUAL"
    const val EXACT = "EXACT"
    const val PERCENTAGE = "PERCENTAGE"
}

object BudgetPeriod {
    const val MONTHLY = "MONTHLY"
    const val WEEKLY = "WEEKLY"
    const val CUSTOM = "CUSTOM"
}

object RecurringFrequency {
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
}

object ReminderType {
    const val FRIEND_REPAYMENT = "FRIEND_REPAYMENT"
    const val PAYMENT_DUE = "PAYMENT_DUE"
    const val BUDGET_ALERT = "BUDGET_ALERT"
    const val RECURRING = "RECURRING"
    const val CUSTOM = "CUSTOM"
}

object GoalContributionType {
    const val DEPOSIT = "DEPOSIT"
    const val WITHDRAW = "WITHDRAW"
}

object PaymentMethods {
    val defaults = listOf("Cash", "UPI", "Bank Transfer", "Debit Card", "Credit Card", "Other")
}

@Entity(
    tableName = "expenses",
    indices = [
        Index("dateMillis"),
        Index("categoryName"),
        Index("paymentMethod"),
        Index("recurringId")
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountPaise: Long,
    val categoryId: Long = 0,
    val categoryName: String,
    val dateMillis: Long,
    val paymentMethod: String = "UPI",
    val upiRefId: String = "",
    val description: String = "",
    val notes: String = "",
    val receiptUri: String? = null,
    val tags: String = "",
    val paidBy: String = "Me",
    val isRecurringGenerated: Boolean = false,
    val recurringId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "incomes",
    indices = [Index("dateMillis"), Index("category")]
)
data class IncomeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountPaise: Long,
    val category: String,
    val source: String = "",
    val dateMillis: Long,
    val paymentMethod: String = "Bank Transfer",
    val upiRefId: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "friends",
    indices = [Index("name")]
)
data class FriendEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val photoUri: String? = null,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "friend_ledger_entries",
    foreignKeys = [
        ForeignKey(
            entity = FriendEntity::class,
            parentColumns = ["id"],
            childColumns = ["friendId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("friendId"), Index("dateMillis"), Index("status")]
)
data class FriendLedgerEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val friendId: Long,
    val amountPaise: Long,
    val entryType: String,
    val dateMillis: Long,
    val dueDateMillis: Long? = null,
    val description: String,
    val category: String = "Personal",
    val paymentMethod: String = "UPI",
    val upiRefId: String = "",
    val notes: String = "",
    val receiptUri: String? = null,
    val status: String = LedgerStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "settlements",
    foreignKeys = [
        ForeignKey(
            entity = FriendEntity::class,
            parentColumns = ["id"],
            childColumns = ["friendId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("friendId"), Index("dateMillis")]
)
data class SettlementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val friendId: Long,
    val ledgerEntryId: Long? = null,
    val amountPaise: Long,
    val direction: String,
    val dateMillis: Long,
    val paymentMethod: String = "UPI",
    val upiRefId: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val iconKey: String = "groups",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "group_members",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId"), Index("friendId")]
)
data class GroupMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val friendId: Long? = null,
    val memberName: String,
    val isCurrentUser: Boolean = false
)

@Entity(
    tableName = "group_expenses",
    foreignKeys = [
        ForeignKey(
            entity = GroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId"), Index("dateMillis")]
)
data class GroupExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long,
    val title: String,
    val totalAmountPaise: Long,
    val paidByMemberId: Long,
    val splitType: String = SplitType.EQUAL,
    val splitsJson: String,
    val dateMillis: Long,
    val notes: String = "",
    val isSettled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "budgets",
    indices = [Index("categoryName"), Index("isActive")]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val limitPaise: Long,
    val periodType: String = BudgetPeriod.MONTHLY,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val alertThresholds: String = "50,75,90,100",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "categories",
    indices = [Index("type"), Index(value = ["name", "type"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val colorHex: String,
    val type: String,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmountPaise: Long,
    val currentSavedPaise: Long = 0,
    val targetDateMillis: Long? = null,
    val notes: String = "",
    val iconKey: String = "savings",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goal_contributions",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId"), Index("dateMillis")]
)
data class GoalContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amountPaise: Long,
    val type: String = GoalContributionType.DEPOSIT,
    val dateMillis: Long,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recurring_transactions",
    indices = [Index("isActive"), Index("nextDueDateMillis")]
)
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountPaise: Long,
    val categoryId: Long = 0,
    val categoryName: String,
    val paymentMethod: String = "UPI",
    val frequency: String = RecurringFrequency.MONTHLY,
    val nextDueDateMillis: Long,
    val lastProcessedKey: String = "",
    val isActive: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "reminders",
    indices = [Index("dueDateMillis"), Index("isCompleted"), Index("friendId")]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String = "",
    val type: String = ReminderType.CUSTOM,
    val dueDateMillis: Long,
    val friendId: Long? = null,
    val amountPaise: Long? = null,
    val isCompleted: Boolean = false,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("entityType", "entityId"), Index("timestamp")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: Long,
    val action: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis()
)
