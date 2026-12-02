/** Persists user preferences: theme, resume-on-launch, and show reminders. Mirrors iOS's @AppStorage. */
package com.radmon.radmonradio.data.repository

import android.annotation.SuppressLint
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@SuppressLint("StaticFieldLeak")
class SettingsRepository private constructor(private val context: Context) {

    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { prefs ->
        when (prefs[KEY_THEME_MODE]) {
            "light" -> ThemeMode.LIGHT
            "dark" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val resumeOnLaunch: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[KEY_RESUME_ON_LAUNCH] ?: false
    }

    val showRemindersEnabled: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[KEY_SHOW_REMINDERS] ?: true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = when (mode) {
                ThemeMode.LIGHT -> "light"
                ThemeMode.DARK -> "dark"
                ThemeMode.SYSTEM -> "system"
            }
        }
    }

    suspend fun setResumeOnLaunch(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_RESUME_ON_LAUNCH] = enabled
        }
    }

    suspend fun setShowRemindersEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_SHOW_REMINDERS] = enabled
        }
    }

    suspend fun showRemindersEnabledNow(): Boolean =
        showRemindersEnabled.first()

    companion object {
        private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings_store")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_RESUME_ON_LAUNCH = booleanPreferencesKey("resume_on_launch")
        private val KEY_SHOW_REMINDERS = booleanPreferencesKey("show_reminders_enabled")

        @Volatile
        private var INSTANCE: SettingsRepository? = null
        fun getInstance(context: Context): SettingsRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SettingsRepository(context.applicationContext).also { INSTANCE = it }
            }
    }
}
