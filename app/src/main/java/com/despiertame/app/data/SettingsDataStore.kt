package com.despiertame.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings_prefs")

class SettingsDataStore(private val context: Context) {

    companion object {
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_NICKNAME = stringPreferencesKey("nickname")
        private val KEY_AVATAR_PATH = stringPreferencesKey("avatar_path")
    }

    val themeModeFlow: Flow<String> = context.settingsStore.data.map { prefs ->
        prefs[KEY_THEME_MODE] ?: "system"
    }

    val nicknameFlow: Flow<String> = context.settingsStore.data.map { prefs ->
        prefs[KEY_NICKNAME] ?: ""
    }

    val avatarPathFlow: Flow<String> = context.settingsStore.data.map { prefs ->
        prefs[KEY_AVATAR_PATH] ?: ""
    }

    suspend fun setThemeMode(mode: String) {
        context.settingsStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode
        }
    }

    suspend fun setNickname(nickname: String) {
        context.settingsStore.edit { prefs ->
            prefs[KEY_NICKNAME] = nickname
        }
    }

    suspend fun setAvatarPath(path: String) {
        context.settingsStore.edit { prefs ->
            prefs[KEY_AVATAR_PATH] = path
        }
    }
}
