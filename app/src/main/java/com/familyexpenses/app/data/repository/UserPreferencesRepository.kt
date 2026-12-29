package com.familyexpenses.app.data.repository

import android.content.Context
import androidx.core.content.edit
import com.familyexpenses.app.core.model.AppThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf

interface UserPreferencesRepository {
    fun observePrivacyModeEnabled(): Flow<Boolean>
    fun setPrivacyModeEnabled(enabled: Boolean)
    fun observeNotificationsEnabled(): Flow<Boolean>
    fun setNotificationsEnabled(enabled: Boolean)
    fun getLastNotifiedPendingFingerprint(): String
    fun setLastNotifiedPendingFingerprint(fingerprint: String)
    fun getLastExpensePayingAccountId(): String?
    fun setLastExpensePayingAccountId(accountId: String)
    fun getLastExpenseResponsibleAccountId(): String?
    fun setLastExpenseResponsibleAccountId(accountId: String)
    fun getLastExpenseCategoryId(): String?
    fun setLastExpenseCategoryId(categoryId: String)
    fun getLastIncomeAccountId(): String?
    fun setLastIncomeAccountId(accountId: String)
    fun getLastIncomeCategoryId(): String?
    fun setLastIncomeCategoryId(categoryId: String)
    fun getAccountIcon(accountId: String): String?
    fun setAccountIcon(accountId: String, icon: String)
    fun observeAccountIcons(): Flow<Map<String, String>> = flowOf(emptyMap())
    fun hasAppliedIconV61Migration(): Boolean = false
    fun setIconV61MigrationApplied() = Unit
    fun observeThemeMode(): Flow<AppThemeMode> = flowOf(AppThemeMode.SYSTEM)
    fun setThemeMode(mode: AppThemeMode) = Unit
    fun observeLastBackupTimestamp(): Flow<Long?> = flowOf(null)
    fun setLastBackupTimestamp(timestampMillis: Long) = Unit
    fun observePaymentDetectionEnabled(): Flow<Boolean> = flowOf(false)
    fun isPaymentDetectionEnabled(): Boolean = false
    fun setPaymentDetectionEnabled(enabled: Boolean) = Unit
    fun isPaymentSourceEnabled(sourceKey: String): Boolean = true
    fun setPaymentSourceEnabled(sourceKey: String, enabled: Boolean) = Unit
    fun getPaymentSourceDefaultAccountId(sourceKey: String): String? = null
    fun setPaymentSourceDefaultAccountId(sourceKey: String, accountId: String) = Unit
    fun getLastDetectedPayingAccountId(): String? = null
    fun setLastDetectedPayingAccountId(accountId: String) = Unit
    fun getLastDetectedResponsibleAccountId(): String? = null
    fun setLastDetectedResponsibleAccountId(accountId: String) = Unit
    fun getLastDetectedCategoryId(): String? = null
    fun setLastDetectedCategoryId(categoryId: String) = Unit
}

@Singleton
class UserPreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : UserPreferencesRepository {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val privacyModeState = MutableStateFlow(
        prefs.getBoolean(KEY_PRIVACY_MODE_ENABLED, false),
    )

    private val notificationsState = MutableStateFlow(
        prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true),
    )

    private val themeModeState = MutableStateFlow(
        prefs.getString(KEY_THEME_MODE, null)
            ?.let { raw -> runCatching { AppThemeMode.valueOf(raw) }.getOrNull() }
            ?: AppThemeMode.SYSTEM,
    )

    private val lastBackupTimestampState = MutableStateFlow(
        prefs.getLong(KEY_LAST_BACKUP_TIMESTAMP, -1L).takeIf { it > 0L },
    )

    private val paymentDetectionState = MutableStateFlow(
        prefs.getBoolean(KEY_PAYMENT_DETECTION_ENABLED, false),
    )

    private val accountIconsState = MutableStateFlow(loadAccountIcons())

    private fun loadAccountIcons(): Map<String, String> =
        prefs.all.entries.mapNotNull { (key, value) ->
            if (key.startsWith(KEY_ACCOUNT_ICON_PREFIX) && value is String) {
                key.removePrefix(KEY_ACCOUNT_ICON_PREFIX) to value
            } else {
                null
            }
        }.toMap()

    override fun observePrivacyModeEnabled(): Flow<Boolean> = privacyModeState.asStateFlow()

    override fun setPrivacyModeEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_PRIVACY_MODE_ENABLED, enabled) }
        privacyModeState.value = enabled
    }

    override fun observeNotificationsEnabled(): Flow<Boolean> = notificationsState.asStateFlow()

    override fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled) }
        notificationsState.value = enabled
    }

    override fun getLastNotifiedPendingFingerprint(): String = prefs.getString(KEY_LAST_NOTIFIED_PENDING_FINGERPRINT, "").orEmpty()

    override fun setLastNotifiedPendingFingerprint(fingerprint: String) {
        prefs.edit { putString(KEY_LAST_NOTIFIED_PENDING_FINGERPRINT, fingerprint) }
    }

    override fun getLastExpensePayingAccountId(): String? = prefs.getString(KEY_LAST_EXPENSE_PAYING_ACCOUNT_ID, null)

    override fun setLastExpensePayingAccountId(accountId: String) {
        prefs.edit { putString(KEY_LAST_EXPENSE_PAYING_ACCOUNT_ID, accountId) }
    }

    override fun getLastExpenseResponsibleAccountId(): String? = prefs.getString(KEY_LAST_EXPENSE_RESPONSIBLE_ACCOUNT_ID, null)

    override fun setLastExpenseResponsibleAccountId(accountId: String) {
        prefs.edit { putString(KEY_LAST_EXPENSE_RESPONSIBLE_ACCOUNT_ID, accountId) }
    }

    override fun getLastExpenseCategoryId(): String? = prefs.getString(KEY_LAST_EXPENSE_CATEGORY_ID, null)

    override fun setLastExpenseCategoryId(categoryId: String) {
        prefs.edit { putString(KEY_LAST_EXPENSE_CATEGORY_ID, categoryId) }
    }

    override fun getLastIncomeAccountId(): String? = prefs.getString(KEY_LAST_INCOME_ACCOUNT_ID, null)

    override fun setLastIncomeAccountId(accountId: String) {
        prefs.edit { putString(KEY_LAST_INCOME_ACCOUNT_ID, accountId) }
    }

    override fun getLastIncomeCategoryId(): String? = prefs.getString(KEY_LAST_INCOME_CATEGORY_ID, null)

    override fun setLastIncomeCategoryId(categoryId: String) {
        prefs.edit { putString(KEY_LAST_INCOME_CATEGORY_ID, categoryId) }
    }

    override fun getAccountIcon(accountId: String): String? = prefs.getString("$KEY_ACCOUNT_ICON_PREFIX$accountId", null)

    override fun setAccountIcon(accountId: String, icon: String) {
        prefs.edit { putString("$KEY_ACCOUNT_ICON_PREFIX$accountId", icon) }
        accountIconsState.value = accountIconsState.value + (accountId to icon)
    }

    override fun observeAccountIcons(): Flow<Map<String, String>> = accountIconsState.asStateFlow()

    override fun hasAppliedIconV61Migration(): Boolean = prefs.getBoolean(KEY_ICON_V61_MIGRATION_APPLIED, false)

    override fun setIconV61MigrationApplied() {
        prefs.edit { putBoolean(KEY_ICON_V61_MIGRATION_APPLIED, true) }
    }

    override fun observeThemeMode(): Flow<AppThemeMode> = themeModeState.asStateFlow()

    override fun setThemeMode(mode: AppThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
        themeModeState.value = mode
    }

    override fun observeLastBackupTimestamp(): Flow<Long?> = lastBackupTimestampState.asStateFlow()

    override fun setLastBackupTimestamp(timestampMillis: Long) {
        prefs.edit { putLong(KEY_LAST_BACKUP_TIMESTAMP, timestampMillis) }
        lastBackupTimestampState.value = timestampMillis
    }

    override fun observePaymentDetectionEnabled(): Flow<Boolean> = paymentDetectionState.asStateFlow()

    override fun isPaymentDetectionEnabled(): Boolean = paymentDetectionState.value

    override fun setPaymentDetectionEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_PAYMENT_DETECTION_ENABLED, enabled) }
        paymentDetectionState.value = enabled
    }

    override fun isPaymentSourceEnabled(sourceKey: String): Boolean =
        prefs.getBoolean("$KEY_PAYMENT_SOURCE_ENABLED_PREFIX$sourceKey", true)

    override fun setPaymentSourceEnabled(sourceKey: String, enabled: Boolean) {
        prefs.edit { putBoolean("$KEY_PAYMENT_SOURCE_ENABLED_PREFIX$sourceKey", enabled) }
    }

    override fun getPaymentSourceDefaultAccountId(sourceKey: String): String? =
        prefs.getString("$KEY_PAYMENT_SOURCE_ACCOUNT_PREFIX$sourceKey", null)

    override fun setPaymentSourceDefaultAccountId(sourceKey: String, accountId: String) {
        prefs.edit { putString("$KEY_PAYMENT_SOURCE_ACCOUNT_PREFIX$sourceKey", accountId) }
    }

    override fun getLastDetectedPayingAccountId(): String? =
        prefs.getString(KEY_LAST_DETECTED_PAYING_ACCOUNT_ID, null)

    override fun setLastDetectedPayingAccountId(accountId: String) {
        prefs.edit { putString(KEY_LAST_DETECTED_PAYING_ACCOUNT_ID, accountId) }
    }

    override fun getLastDetectedResponsibleAccountId(): String? =
        prefs.getString(KEY_LAST_DETECTED_RESPONSIBLE_ACCOUNT_ID, null)

    override fun setLastDetectedResponsibleAccountId(accountId: String) {
        prefs.edit { putString(KEY_LAST_DETECTED_RESPONSIBLE_ACCOUNT_ID, accountId) }
    }

    override fun getLastDetectedCategoryId(): String? =
        prefs.getString(KEY_LAST_DETECTED_CATEGORY_ID, null)

    override fun setLastDetectedCategoryId(categoryId: String) {
        prefs.edit { putString(KEY_LAST_DETECTED_CATEGORY_ID, categoryId) }
    }

    companion object {
        private const val PREFS_NAME = "family_expenses_user_prefs"
        private const val KEY_PRIVACY_MODE_ENABLED = "privacy_mode_enabled"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_LAST_NOTIFIED_PENDING_FINGERPRINT = "last_notified_pending_fingerprint"
        private const val KEY_LAST_EXPENSE_PAYING_ACCOUNT_ID = "last_expense_paying_account_id"
        private const val KEY_LAST_EXPENSE_RESPONSIBLE_ACCOUNT_ID = "last_expense_responsible_account_id"
        private const val KEY_LAST_EXPENSE_CATEGORY_ID = "last_expense_category_id"
        private const val KEY_LAST_INCOME_ACCOUNT_ID = "last_income_account_id"
        private const val KEY_LAST_INCOME_CATEGORY_ID = "last_income_category_id"
        private const val KEY_ACCOUNT_ICON_PREFIX = "account_icon_"
        private const val KEY_ICON_V61_MIGRATION_APPLIED = "icon_v61_migration_applied_v2"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_BACKUP_TIMESTAMP = "last_backup_timestamp"
        private const val KEY_PAYMENT_DETECTION_ENABLED = "payment_detection_enabled"
        private const val KEY_PAYMENT_SOURCE_ENABLED_PREFIX = "payment_source_enabled_"
        private const val KEY_PAYMENT_SOURCE_ACCOUNT_PREFIX = "payment_source_account_"
        private const val KEY_LAST_DETECTED_PAYING_ACCOUNT_ID = "last_detected_paying_account_id"
        private const val KEY_LAST_DETECTED_RESPONSIBLE_ACCOUNT_ID = "last_detected_responsible_account_id"
        private const val KEY_LAST_DETECTED_CATEGORY_ID = "last_detected_category_id"
    }
}
