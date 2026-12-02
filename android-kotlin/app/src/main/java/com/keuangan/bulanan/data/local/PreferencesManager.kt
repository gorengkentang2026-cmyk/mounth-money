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
    }

    val userIdFlow: Flow<Int?> = context.dataStore.data.map { it[KEY_USER_ID] }
    val themeFlow: Flow<String> = context.dataStore.data.map { it[KEY_THEME] ?: "system" }
    val langFlow: Flow<String> = context.dataStore.data.map { it[KEY_LANG] ?: "id" }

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
}
