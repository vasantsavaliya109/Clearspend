package com.vasant.clearspend

import android.app.Application
import com.vasant.clearspend.data.local.ClearSpendDatabase
import com.vasant.clearspend.data.preferences.UserPreferencesRepository
import com.vasant.clearspend.data.repository.ClearSpendRepository
import com.vasant.clearspend.worker.NotificationHelper
import com.vasant.clearspend.worker.RecurringAndReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ClearSpendApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: ClearSpendDatabase by lazy { ClearSpendDatabase.getInstance(this) }
    val repository: ClearSpendRepository by lazy { ClearSpendRepository(database) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        RecurringAndReminderWorker.schedule(this)
        applicationScope.launch {
            repository.ensureDefaultCategories()
            repository.processDueRecurringTransactions()
        }
    }
}
