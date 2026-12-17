package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gamePrefsDataStore by preferencesDataStore(name = "kaledu_kaimas_prefs")

class PreferencesRepository(private val context: Context) {
    private val keyNightMode = booleanPreferencesKey("night_mode")
    private val keyHintSeen = booleanPreferencesKey("hint_seen")

    val nightMode: Flow<Boolean> = context.applicationContext.gamePrefsDataStore.data
        .map { prefs -> prefs[keyNightMode] ?: false }

    val hintSeen: Flow<Boolean> = context.applicationContext.gamePrefsDataStore.data
        .map { prefs -> prefs[keyHintSeen] ?: false }

    suspend fun setNightMode(enabled: Boolean) {
        context.applicationContext.gamePrefsDataStore.edit { prefs ->
            prefs[keyNightMode] = enabled
        }
    }

    suspend fun markHintSeen() {
        context.applicationContext.gamePrefsDataStore.edit { prefs ->
            prefs[keyHintSeen] = true
        }
    }
}
