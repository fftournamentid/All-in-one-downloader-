package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SearchEngine
import com.example.data.model.StorageLocation
import com.example.data.model.ThemeMode
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "getit_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val STORAGE_LOCATION = stringPreferencesKey("storage_location")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val MAX_SIMULTANEOUS = intPreferencesKey("max_simultaneous")
        val SPEED_BOOST = booleanPreferencesKey("speed_boost")
        val ASK_SAVE_LOCATION = booleanPreferencesKey("ask_save_location")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val ADS_REMOVED = booleanPreferencesKey("ads_removed")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        UserSettings(
            storageLocation = runCatching {
                StorageLocation.valueOf(prefs[Keys.STORAGE_LOCATION] ?: StorageLocation.INTERNAL.name)
            }.getOrDefault(StorageLocation.INTERNAL),
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
            maxSimultaneousDownloads = (prefs[Keys.MAX_SIMULTANEOUS] ?: 3).coerceIn(1, 5),
            speedBoostEnabled = prefs[Keys.SPEED_BOOST] ?: true,
            askSaveLocation = prefs[Keys.ASK_SAVE_LOCATION] ?: false,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            language = prefs[Keys.LANGUAGE] ?: "English",
            searchEngine = runCatching {
                SearchEngine.valueOf(prefs[Keys.SEARCH_ENGINE] ?: SearchEngine.GOOGLE.name)
            }.getOrDefault(SearchEngine.GOOGLE),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            vaultPinHash = prefs[Keys.VAULT_PIN_HASH] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            adsRemoved = prefs[Keys.ADS_REMOVED] ?: false
        )
    }

    suspend fun setStorageLocation(location: StorageLocation) {
        context.settingsDataStore.edit { it[Keys.STORAGE_LOCATION] = location.name }
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun setMaxSimultaneous(count: Int) {
        context.settingsDataStore.edit { it[Keys.MAX_SIMULTANEOUS] = count.coerceIn(1, 5) }
    }

    suspend fun setSpeedBoost(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SPEED_BOOST] = enabled }
    }

    suspend fun setAskSaveLocation(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ASK_SAVE_LOCATION] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: String) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.settingsDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun setVaultPin(pin: String) {
        context.settingsDataStore.edit {
            it[Keys.VAULT_PIN_HASH] = if (pin.isEmpty()) "" else hashPin(pin)
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isEmpty()) return false
        return hashPin(pin) == storedHash
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest(("getit_vault_salt_v1:$pin").toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
