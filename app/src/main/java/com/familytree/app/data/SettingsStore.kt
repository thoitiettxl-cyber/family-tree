package com.familytree.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

data class AppSettings(
    val editorUnlocked: Boolean = false,
    val simpleNavBar: Boolean = false,
    val remindersEnabled: Boolean = false,
    val perspectiveId: String? = null,
)

private val Context.familySettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "family_settings",
)

class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.familySettingsDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppSettings(
                editorUnlocked = preferences[KEY_EDITOR_UNLOCKED] ?: false,
                simpleNavBar = preferences[KEY_SIMPLE_NAV_BAR] ?: false,
                remindersEnabled = preferences[KEY_REMINDERS_ENABLED] ?: false,
                perspectiveId = preferences[KEY_PERSPECTIVE_ID],
            )
        }

    suspend fun setEditorUnlocked(value: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_EDITOR_UNLOCKED] = value
        }
    }

    suspend fun setSimpleNavBar(value: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_SIMPLE_NAV_BAR] = value
        }
    }

    suspend fun setRemindersEnabled(value: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_REMINDERS_ENABLED] = value
        }
    }

    suspend fun setPerspectiveId(id: String?) {
        dataStore.edit { preferences ->
            if (id == null) {
                preferences.remove(KEY_PERSPECTIVE_ID)
            } else {
                preferences[KEY_PERSPECTIVE_ID] = id
            }
        }
    }

    private companion object {
        val KEY_EDITOR_UNLOCKED = booleanPreferencesKey("editor_unlocked")
        val KEY_SIMPLE_NAV_BAR = booleanPreferencesKey("simple_nav_bar")
        val KEY_REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val KEY_PERSPECTIVE_ID = stringPreferencesKey("perspective_id")
    }
}
