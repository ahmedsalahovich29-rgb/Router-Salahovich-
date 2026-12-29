package com.example.core.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "router_salahovich_prefs")

data class UserPrefs(
    val language: AppLanguage = AppLanguage.AR,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val notifyNewDevice: Boolean = true,
    val notifyQuota: Boolean = true,
    val notifyOutage: Boolean = true,
    val notifyUpdates: Boolean = true
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANG = stringPreferencesKey("language_code")
        val THEME = stringPreferencesKey("theme_mode")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val NOTIFY_NEW_DEVICE = booleanPreferencesKey("notify_new_device")
        val NOTIFY_QUOTA = booleanPreferencesKey("notify_quota")
        val NOTIFY_OUTAGE = booleanPreferencesKey("notify_outage")
        val NOTIFY_UPDATES = booleanPreferencesKey("notify_updates")
    }

    val prefs: Flow<UserPrefs> = context.appPrefsDataStore.data.map { data ->
        UserPrefs(
            language = AppLanguage.fromCode(data[Keys.LANG] ?: "ar"),
            themeMode = AppThemeMode.fromCode(data[Keys.THEME] ?: "dark"),
            pinEnabled = data[Keys.PIN_ENABLED] ?: false,
            pinHash = data[Keys.PIN_HASH] ?: "",
            notifyNewDevice = data[Keys.NOTIFY_NEW_DEVICE] ?: true,
            notifyQuota = data[Keys.NOTIFY_QUOTA] ?: true,
            notifyOutage = data[Keys.NOTIFY_OUTAGE] ?: true,
            notifyUpdates = data[Keys.NOTIFY_UPDATES] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.appPrefsDataStore.edit { it[Keys.LANG] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.appPrefsDataStore.edit { it[Keys.THEME] = mode.code }
    }

    suspend fun setPinLock(enabled: Boolean, pinHash: String) {
        context.appPrefsDataStore.edit {
            it[Keys.PIN_ENABLED] = enabled
            it[Keys.PIN_HASH] = pinHash
        }
    }

    suspend fun updateNotificationSetting(
        newDevice: Boolean? = null,
        quota: Boolean? = null,
        outage: Boolean? = null,
        updates: Boolean? = null
    ) {
        context.appPrefsDataStore.edit { prefs ->
            newDevice?.let { prefs[Keys.NOTIFY_NEW_DEVICE] = it }
            quota?.let { prefs[Keys.NOTIFY_QUOTA] = it }
            outage?.let { prefs[Keys.NOTIFY_OUTAGE] = it }
            updates?.let { prefs[Keys.NOTIFY_UPDATES] = it }
        }
    }
}
