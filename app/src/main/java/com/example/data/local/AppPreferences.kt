package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "testpulse_prefs")

data class UserPrefsSnapshot(
    val languageCode: String = "en",
    val themeMode: String = "system",
    val audioEnabled: Boolean = true,
    val speechRate: Float = 0.95f,
    val selectedSubjectId: String = "ALL",
    val freeSeedDone: Boolean = false,
    val proSeedDone: Boolean = false
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME = stringPreferencesKey("theme_mode")
        val AUDIO_ENABLED = booleanPreferencesKey("audio_enabled")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SELECTED_SUBJECT = stringPreferencesKey("selected_subject_id")
        val FREE_SEED_DONE = booleanPreferencesKey("free_seed_completed_v2")
        val PRO_SEED_DONE = booleanPreferencesKey("pro_seed_completed_v2")
    }

    val prefsFlow: Flow<UserPrefsSnapshot> = context.dataStore.data.map { prefs ->
        UserPrefsSnapshot(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = prefs[Keys.THEME] ?: "system",
            audioEnabled = prefs[Keys.AUDIO_ENABLED] ?: true,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 0.95f,
            selectedSubjectId = prefs[Keys.SELECTED_SUBJECT] ?: "ALL",
            freeSeedDone = prefs[Keys.FREE_SEED_DONE] ?: false,
            proSeedDone = prefs[Keys.PRO_SEED_DONE] ?: false
        )
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME] = mode }
    }

    suspend fun setAudioEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUDIO_ENABLED] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setSelectedSubject(topicId: String) {
        context.dataStore.edit { it[Keys.SELECTED_SUBJECT] = topicId.ifBlank { "ALL" } }
    }

    suspend fun isFreeSeedCompleted(): Boolean = context.dataStore.data.first()[Keys.FREE_SEED_DONE] ?: false

    suspend fun isProSeedCompleted(): Boolean = context.dataStore.data.first()[Keys.PRO_SEED_DONE] ?: false

    suspend fun setFreeSeedCompleted(done: Boolean) {
        context.dataStore.edit { it[Keys.FREE_SEED_DONE] = done }
    }

    suspend fun setProSeedCompleted(done: Boolean) {
        context.dataStore.edit { it[Keys.PRO_SEED_DONE] = done }
    }
}
