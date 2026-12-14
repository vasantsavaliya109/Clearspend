package com.vasant.clearspend.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vasant.clearspend.data.local.PaymentMethods
import com.vasant.clearspend.security.SecurityManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.clearSpendDataStore: DataStore<Preferences> by preferencesDataStore(name = "clearspend_settings")

data class UserSettings(
    val profileName: String = "Student Account",
    val profileSubtitle: String = "Personal & College Ledger",
    val currencyCode: String = "INR",
    val dateFormat: String = "dd MMM yyyy",
    val firstDayOfWeek: Int = Calendar.MONDAY,
    val notificationsEnabled: Boolean = true,
    val budgetAlertsEnabled: Boolean = true,
    val defaultBudgetThresholds: String = "50,75,90,100",
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val lockOnReopen: Boolean = true,
    val autoLockTimeoutSeconds: Int = 60,
    val pinHashRecord: String = "",
    val customPaymentMethods: List<String> = emptyList()
) {
    val allPaymentMethods: List<String>
        get() = (PaymentMethods.defaults + customPaymentMethods).distinct()

    val hasPinConfigured: Boolean
        get() = pinHashRecord.isNotBlank()
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_SUBTITLE = stringPreferencesKey("profile_subtitle")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val FIRST_DAY_OF_WEEK = intPreferencesKey("first_day_of_week")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val BUDGET_ALERTS_ENABLED = booleanPreferencesKey("budget_alerts_enabled")
        val BUDGET_THRESHOLDS = stringPreferencesKey("budget_thresholds")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val LOCK_ON_REOPEN = booleanPreferencesKey("lock_on_reopen")
        val AUTO_LOCK_TIMEOUT = intPreferencesKey("auto_lock_timeout")
        val PIN_HASH = stringPreferencesKey("pin_hash_record")
        val CUSTOM_PAYMENT_METHODS = stringPreferencesKey("custom_payment_methods")
    }

    val settingsFlow: Flow<UserSettings> = context.clearSpendDataStore.data.map { prefs ->
        val customMethodsRaw = prefs[Keys.CUSTOM_PAYMENT_METHODS].orEmpty()
        val customMethods = if (customMethodsRaw.isBlank()) {
            emptyList()
        } else {
            customMethodsRaw.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        }
        UserSettings(
            profileName = prefs[Keys.PROFILE_NAME] ?: "Student Account",
            profileSubtitle = prefs[Keys.PROFILE_SUBTITLE] ?: "Personal & College Ledger",
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "INR",
            dateFormat = prefs[Keys.DATE_FORMAT] ?: "dd MMM yyyy",
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK] ?: Calendar.MONDAY,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            budgetAlertsEnabled = prefs[Keys.BUDGET_ALERTS_ENABLED] ?: true,
            defaultBudgetThresholds = prefs[Keys.BUDGET_THRESHOLDS] ?: "50,75,90,100",
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            lockOnReopen = prefs[Keys.LOCK_ON_REOPEN] ?: true,
            autoLockTimeoutSeconds = prefs[Keys.AUTO_LOCK_TIMEOUT] ?: 60,
            pinHashRecord = prefs[Keys.PIN_HASH] ?: "",
            customPaymentMethods = customMethods
        )
    }

    suspend fun updateProfile(name: String, subtitle: String) {
        context.clearSpendDataStore.edit {
            it[Keys.PROFILE_NAME] = name.trim().ifBlank { "Student Account" }
            it[Keys.PROFILE_SUBTITLE] = subtitle.trim().ifBlank { "Personal & College Ledger" }
        }
    }

    suspend fun updateCurrency(code: String) {
        context.clearSpendDataStore.edit { it[Keys.CURRENCY_CODE] = code }
    }

    suspend fun updateDateFormat(pattern: String) {
        context.clearSpendDataStore.edit { it[Keys.DATE_FORMAT] = pattern }
    }

    suspend fun updateFirstDayOfWeek(dayConstant: Int) {
        context.clearSpendDataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = dayConstant }
    }

    suspend fun updateNotifications(enabled: Boolean, budgetAlerts: Boolean) {
        context.clearSpendDataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = enabled
            it[Keys.BUDGET_ALERTS_ENABLED] = budgetAlerts
        }
    }

    suspend fun updateBudgetThresholds(thresholdsCsv: String) {
        context.clearSpendDataStore.edit { it[Keys.BUDGET_THRESHOLDS] = thresholdsCsv }
    }

    suspend fun setPin(rawPin: String) {
        val protectedRecord = SecurityManager.hashAndProtectPin(rawPin)
        context.clearSpendDataStore.edit {
            it[Keys.PIN_HASH] = protectedRecord
            it[Keys.APP_LOCK_ENABLED] = true
        }
    }

    suspend fun clearPin() {
        context.clearSpendDataStore.edit {
            it[Keys.PIN_HASH] = ""
            it[Keys.APP_LOCK_ENABLED] = false
            it[Keys.BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun updateAppLockSettings(
        appLockEnabled: Boolean,
        biometricEnabled: Boolean,
        lockOnReopen: Boolean,
        timeoutSeconds: Int
    ) {
        context.clearSpendDataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = appLockEnabled
            it[Keys.BIOMETRIC_ENABLED] = biometricEnabled
            it[Keys.LOCK_ON_REOPEN] = lockOnReopen
            it[Keys.AUTO_LOCK_TIMEOUT] = timeoutSeconds
        }
    }

    suspend fun addCustomPaymentMethod(name: String) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        context.clearSpendDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_PAYMENT_METHODS].orEmpty()
                .split("|").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
            if (current.none { it.equals(cleaned, ignoreCase = true) } &&
                PaymentMethods.defaults.none { it.equals(cleaned, ignoreCase = true) }
            ) {
                current.add(cleaned)
                prefs[Keys.CUSTOM_PAYMENT_METHODS] = current.joinToString("|")
            }
        }
    }

    suspend fun removeCustomPaymentMethod(name: String) {
        context.clearSpendDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_PAYMENT_METHODS].orEmpty()
                .split("|").map { it.trim() }.filter { it.isNotEmpty() && !it.equals(name, ignoreCase = true) }
            prefs[Keys.CUSTOM_PAYMENT_METHODS] = current.joinToString("|")
        }
    }
}
