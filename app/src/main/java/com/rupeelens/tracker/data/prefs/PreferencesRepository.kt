package com.rupeelens.tracker.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserPreferences(
    val monthlyBudgetPaise: Long = 40_000_00L, // ₹40,000
    val iciciBudgetPaise: Long = 18_000_00L,   // ₹18,000
    val axisBudgetPaise: Long = 12_000_00L,    // ₹12,000
    val upiBudgetPaise: Long = 10_000_00L,     // ₹10,000
    val smsLookbackDays: Int = 90,
    val autoSyncEnabled: Boolean = true,
    val gmailConnectedEmail: String? = null,
    val gmailLastTokenMillis: Long = 0L,
    val lastSmsSyncMillis: Long = 0L,
    val lastGmailSyncMillis: Long = 0L,
    val hasSeenOnboarding: Boolean = false
)

class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val securePrefs: SharedPreferences = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        context.getSharedPreferences(SECURE_PREFS_FALLBACK, Context.MODE_PRIVATE)
    }

    private val _state = MutableStateFlow(load())
    val state: StateFlow<UserPreferences> = _state.asStateFlow()

    private fun load(): UserPreferences = UserPreferences(
        monthlyBudgetPaise = prefs.getLong(KEY_MONTHLY_BUDGET, 40_000_00L),
        iciciBudgetPaise = prefs.getLong(KEY_ICICI_BUDGET, 18_000_00L),
        axisBudgetPaise = prefs.getLong(KEY_AXIS_BUDGET, 12_000_00L),
        upiBudgetPaise = prefs.getLong(KEY_UPI_BUDGET, 10_000_00L),
        smsLookbackDays = prefs.getInt(KEY_SMS_LOOKBACK, 90),
        autoSyncEnabled = prefs.getBoolean(KEY_AUTO_SYNC, true),
        gmailConnectedEmail = prefs.getString(KEY_GMAIL_EMAIL, null),
        gmailLastTokenMillis = prefs.getLong(KEY_GMAIL_TOKEN_TIME, 0L),
        lastSmsSyncMillis = prefs.getLong(KEY_LAST_SMS_SYNC, 0L),
        lastGmailSyncMillis = prefs.getLong(KEY_LAST_GMAIL_SYNC, 0L),
        hasSeenOnboarding = prefs.getBoolean(KEY_ONBOARDING, false)
    )

    fun updateBudgets(monthly: Long, icici: Long, axis: Long, upi: Long) {
        prefs.edit()
            .putLong(KEY_MONTHLY_BUDGET, monthly.coerceAtLeast(100_00L))
            .putLong(KEY_ICICI_BUDGET, icici.coerceAtLeast(0L))
            .putLong(KEY_AXIS_BUDGET, axis.coerceAtLeast(0L))
            .putLong(KEY_UPI_BUDGET, upi.coerceAtLeast(0L))
            .apply()
        _state.value = load()
    }

    fun setSmsLookbackDays(days: Int) {
        prefs.edit().putInt(KEY_SMS_LOOKBACK, days.coerceIn(7, 365)).apply()
        _state.value = load()
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
        _state.value = load()
    }

    fun setLastSmsSyncMillis(millis: Long) {
        prefs.edit().putLong(KEY_LAST_SMS_SYNC, millis).apply()
        _state.value = load()
    }

    fun setLastGmailSyncMillis(millis: Long) {
        prefs.edit().putLong(KEY_LAST_GMAIL_SYNC, millis).apply()
        _state.value = load()
    }

    fun setOnboardingSeen() {
        prefs.edit().putBoolean(KEY_ONBOARDING, true).apply()
        _state.value = load()
    }

    fun saveGmailSession(email: String?, accessToken: String) {
        securePrefs.edit().putString(KEY_GMAIL_TOKEN, accessToken).apply()
        prefs.edit()
            .putString(KEY_GMAIL_EMAIL, email ?: "Connected Gmail")
            .putLong(KEY_GMAIL_TOKEN_TIME, System.currentTimeMillis())
            .apply()
        _state.value = load()
    }

    fun getGmailAccessToken(): String? = securePrefs.getString(KEY_GMAIL_TOKEN, null)

    fun clearGmailSession() {
        securePrefs.edit().remove(KEY_GMAIL_TOKEN).apply()
        prefs.edit()
            .remove(KEY_GMAIL_EMAIL)
            .putLong(KEY_GMAIL_TOKEN_TIME, 0L)
            .apply()
        _state.value = load()
    }

    companion object {
        private const val PREFS_NAME = "rupeelens_prefs"
        private const val SECURE_PREFS_NAME = "rupeelens_secure_prefs"
        private const val SECURE_PREFS_FALLBACK = "rupeelens_secure_fallback"
        private const val KEY_MONTHLY_BUDGET = "monthly_budget_paise"
        private const val KEY_ICICI_BUDGET = "icici_budget_paise"
        private const val KEY_AXIS_BUDGET = "axis_budget_paise"
        private const val KEY_UPI_BUDGET = "upi_budget_paise"
        private const val KEY_SMS_LOOKBACK = "sms_lookback_days"
        private const val KEY_AUTO_SYNC = "auto_sync_enabled"
        private const val KEY_GMAIL_EMAIL = "gmail_email"
        private const val KEY_GMAIL_TOKEN = "gmail_access_token"
        private const val KEY_GMAIL_TOKEN_TIME = "gmail_token_time"
        private const val KEY_LAST_SMS_SYNC = "last_sms_sync"
        private const val KEY_LAST_GMAIL_SYNC = "last_gmail_sync"
        private const val KEY_ONBOARDING = "has_seen_onboarding"
    }
}
