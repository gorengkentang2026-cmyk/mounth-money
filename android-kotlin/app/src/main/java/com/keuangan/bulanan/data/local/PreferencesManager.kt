package com.keuangan.bulanan.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "keuangan_prefs")

class PreferencesManager(private val context: Context) {
    companion object {
        private val KEY_USER_ID = intPreferencesKey("logged_in_user_id")
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_LANG = stringPreferencesKey("app_lang")
        private val KEY_CUSTOM_BG = stringPreferencesKey("custom_bg_hex")
        private val KEY_CUSTOM_ACCENT = stringPreferencesKey("custom_accent_hex")
        private val KEY_CUSTOM_TEXT = stringPreferencesKey("custom_text_hex")
        private val KEY_LAST_DAILY_BACKUP = stringPreferencesKey("last_daily_backup_date")
        private val KEY_FONT_SIZE = stringPreferencesKey("font_size_key")
        private val KEY_FONT_FAMILY = stringPreferencesKey("font_family_key")
        private val KEY_LAST_SEEN_VERSION = intPreferencesKey("last_seen_version_code")
        private val KEY_APP_PIN_HASH = stringPreferencesKey("app_pin_hash")
    }

    val userIdFlow: Flow<Int?> = context.dataStore.data.map { it[KEY_USER_ID] }
    val themeFlow: Flow<String> = context.dataStore.data.map { it[KEY_THEME] ?: "system" }
    val langFlow: Flow<String> = context.dataStore.data.map { it[KEY_LANG] ?: "id" }
    val customBgFlow: Flow<String> = context.dataStore.data.map { it[KEY_CUSTOM_BG] ?: "" }
    val customAccentFlow: Flow<String> = context.dataStore.data.map { it[KEY_CUSTOM_ACCENT] ?: "" }
    val customTextFlow: Flow<String> = context.dataStore.data.map { it[KEY_CUSTOM_TEXT] ?: "" }
    val lastDailyBackupFlow: Flow<String> = context.dataStore.data.map { it[KEY_LAST_DAILY_BACKUP] ?: "" }
    val fontSizeFlow: Flow<String> = context.dataStore.data.map { it[KEY_FONT_SIZE] ?: "normal" }
    val fontFamilyFlow: Flow<String> = context.dataStore.data.map { it[KEY_FONT_FAMILY] ?: "default" }
    val lastSeenVersionFlow: Flow<Int> = context.dataStore.data.map { it[KEY_LAST_SEEN_VERSION] ?: 0 }
    val appPinHashFlow: Flow<String> = context.dataStore.data.map { it[KEY_APP_PIN_HASH] ?: "" }

    suspend fun saveUserId(userId: Int?) {
        context.dataStore.edit { prefs ->
            if (userId == null) prefs.remove(KEY_USER_ID) else prefs[KEY_USER_ID] = userId
        }
    }

    suspend fun saveThemeMode(mode: String) {
        context.dataStore.edit { it[KEY_THEME] = mode }
    }

    suspend fun saveLang(lang: String) {
        context.dataStore.edit { it[KEY_LANG] = lang }
    }

    suspend fun saveCustomColors(bgHex: String, accentHex: String, textHex: String) {
        context.dataStore.edit {
            it[KEY_CUSTOM_BG] = bgHex
            it[KEY_CUSTOM_ACCENT] = accentHex
            it[KEY_CUSTOM_TEXT] = textHex
        }
    }

    suspend fun saveLastDailyBackupDate(dateStr: String) {
        context.dataStore.edit { it[KEY_LAST_DAILY_BACKUP] = dateStr }
    }

    suspend fun saveFontSettings(fontSizeKey: String, fontFamilyKey: String) {
        context.dataStore.edit {
            it[KEY_FONT_SIZE] = fontSizeKey
            it[KEY_FONT_FAMILY] = fontFamilyKey
        }
    }

    suspend fun saveLastSeenVersion(versionCode: Int) {
        context.dataStore.edit { it[KEY_LAST_SEEN_VERSION] = versionCode }
    }

    suspend fun saveAppPinHash(pinHash: String) {
        context.dataStore.edit { it[KEY_APP_PIN_HASH] = pinHash }
    }
}
