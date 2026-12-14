package com.vasant.clearspend.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ExpenseEntity::class,
        IncomeEntity::class,
        FriendEntity::class,
        FriendLedgerEntryEntity::class,
        SettlementEntity::class,
        GroupEntity::class,
        GroupMemberEntity::class,
        GroupExpenseEntity::class,
        BudgetEntity::class,
        CategoryEntity::class,
        SavingsGoalEntity::class,
        GoalContributionEntity::class,
        RecurringTransactionEntity::class,
        ReminderEntity::class,
        AuditLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ClearSpendDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun incomeDao(): IncomeDao
    abstract fun friendDao(): FriendDao
    abstract fun friendLedgerDao(): FriendLedgerDao
    abstract fun settlementDao(): SettlementDao
    abstract fun groupDao(): GroupDao
    abstract fun budgetDao(): BudgetDao
    abstract fun categoryDao(): CategoryDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun recurringDao(): RecurringDao
    abstract fun reminderDao(): ReminderDao
    abstract fun auditLogDao(): AuditLogDao

    companion object {
        const val DATABASE_NAME = "clearspend_database.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` INTEGER NOT NULL,
                        `action` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_audit_logs_entityType_entityId` ON `audit_logs` (`entityType`, `entityId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_audit_logs_timestamp` ON `audit_logs` (`timestamp`)"
                )
            }
        }

        val defaultCategories: List<CategoryEntity> = listOf(
            CategoryEntity(name = "Transport", iconKey = "directions_bus", colorHex = "#6658B5", type = "EXPENSE", sortOrder = 1),
            CategoryEntity(name = "Food", iconKey = "restaurant", colorHex = "#C25963", type = "EXPENSE", sortOrder = 2),
            CategoryEntity(name = "Breakfast", iconKey = "free_breakfast", colorHex = "#D99B4E", type = "EXPENSE", sortOrder = 3),
            CategoryEntity(name = "Lunch", iconKey = "lunch_dining", colorHex = "#B87A52", type = "EXPENSE", sortOrder = 4),
            CategoryEntity(name = "Dinner", iconKey = "dinner_dining", colorHex = "#8C5E8A", type = "EXPENSE", sortOrder = 5),
            CategoryEntity(name = "Shopping", iconKey = "shopping_bag", colorHex = "#A16298", type = "EXPENSE", sortOrder = 6),
            CategoryEntity(name = "Education", iconKey = "school", colorHex = "#4B5D8C", type = "EXPENSE", sortOrder = 7),
            CategoryEntity(name = "College Fees", iconKey = "account_balance", colorHex = "#29364D", type = "EXPENSE", sortOrder = 8),
            CategoryEntity(name = "Books and Stationery", iconKey = "menu_book", colorHex = "#7B6FD0", type = "EXPENSE", sortOrder = 9),
            CategoryEntity(name = "Entertainment", iconKey = "movie", colorHex = "#C47582", type = "EXPENSE", sortOrder = 10),
            CategoryEntity(name = "Mobile Recharge", iconKey = "smartphone", colorHex = "#5A6FA8", type = "EXPENSE", sortOrder = 11),
            CategoryEntity(name = "Internet", iconKey = "wifi", colorHex = "#6C7AA1", type = "EXPENSE", sortOrder = 12),
            CategoryEntity(name = "Personal", iconKey = "person", colorHex = "#9B7AB8", type = "EXPENSE", sortOrder = 13),
            CategoryEntity(name = "Health", iconKey = "medical_services", colorHex = "#D1717B", type = "EXPENSE", sortOrder = 14),
            CategoryEntity(name = "Other", iconKey = "category", colorHex = "#8A8A95", type = "EXPENSE", sortOrder = 15),
            CategoryEntity(name = "Pocket Money", iconKey = "account_balance_wallet", colorHex = "#6658B5", type = "INCOME", sortOrder = 101),
            CategoryEntity(name = "Scholarship", iconKey = "workspace_premium", colorHex = "#4B5D8C", type = "INCOME", sortOrder = 102),
            CategoryEntity(name = "Family Allowance", iconKey = "family_restroom", colorHex = "#7B6FD0", type = "INCOME", sortOrder = 103),
            CategoryEntity(name = "Part-time Work", iconKey = "work", colorHex = "#29364D", type = "INCOME", sortOrder = 104),
            CategoryEntity(name = "Freelancing", iconKey = "laptop", colorHex = "#8C5E8A", type = "INCOME", sortOrder = 105),
            CategoryEntity(name = "Gift", iconKey = "card_giftcard", colorHex = "#D99B4E", type = "INCOME", sortOrder = 106),
            CategoryEntity(name = "Refund", iconKey = "replay", colorHex = "#5A6FA8", type = "INCOME", sortOrder = 107),
            CategoryEntity(name = "Other Income", iconKey = "payments", colorHex = "#8A8A95", type = "INCOME", sortOrder = 108)
        )

        @Volatile
        private var INSTANCE: ClearSpendDatabase? = null

        fun getInstance(context: Context): ClearSpendDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): ClearSpendDatabase {
            return Room.databaseBuilder(
                context,
                ClearSpendDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            INSTANCE?.categoryDao()?.insertAll(defaultCategories)
                        }
                    }
                })
                .build()
        }
    }
}
