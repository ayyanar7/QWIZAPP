package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "testpulse_prefs")

data class UserPrefsSnapshot(
    val languageCode: String = "en",
    val themeMode: String = "system",
    val colorTheme: String = "pink",
    val audioEnabled: Boolean = true,
    val speechRate: Float = 0.95f,
    val fontScale: Float = 1.0f,
    val selectedSubjectId: String = "ALL",
    val freeSeedDone: Boolean = false,
    val proSeedDone: Boolean = false,
    // Remote Firebase control fields cached locally for instant/offline launch checks
    val proEnabled: Boolean = true,
    val contributeEnabled: Boolean = true,
    val defaultTrialDays: Int = 7,
    val supportUpiId: String = "testpulse@upi",
    val installDeviceFallbackId: String = "",
    val trialStartMillis: Long = 0L,
    val showNewsTicker: Boolean = true,
    val newsTitle: String = "",
    val newsItems: List<String> = emptyList(),
    val customSectionEnabled: Boolean = true,
    val customSectionBadge: String = "",
    val customSectionTitle: String = "",
    val customSectionBody: String = "",
    val customSectionCtaLabel: String = "",
    val customSectionUrl: String = ""
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME = stringPreferencesKey("theme_mode")
        val COLOR_THEME = stringPreferencesKey("color_theme")
        val AUDIO_ENABLED = booleanPreferencesKey("audio_enabled")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val SELECTED_SUBJECT = stringPreferencesKey("selected_subject_id")
        val FREE_SEED_DONE = booleanPreferencesKey("free_seed_completed_v2")
        val PRO_SEED_DONE = booleanPreferencesKey("pro_seed_completed_v2")
        val PRO_ENABLED = booleanPreferencesKey("remote_pro_enabled")
        val CONTRIBUTE_ENABLED = booleanPreferencesKey("remote_contribute_enabled")
        val DEFAULT_TRIAL_DAYS = intPreferencesKey("remote_default_trial_days")
        val SUPPORT_UPI_ID = stringPreferencesKey("remote_support_upi_id")
        val DEVICE_FALLBACK = stringPreferencesKey("device_fallback_uuid")
        val TRIAL_START_MILLIS = longPreferencesKey("trial_start_millis")
        val SHOW_NEWS_TICKER = booleanPreferencesKey("remote_show_news_ticker")
        val NEWS_TITLE = stringPreferencesKey("remote_news_title")
        val NEWS_ITEMS_JSON = stringPreferencesKey("remote_news_items_json")
        val CUSTOM_SECTION_ENABLED = booleanPreferencesKey("remote_custom_section_enabled")
        val CUSTOM_SECTION_BADGE = stringPreferencesKey("remote_custom_section_badge")
        val CUSTOM_SECTION_TITLE = stringPreferencesKey("remote_custom_section_title")
        val CUSTOM_SECTION_BODY = stringPreferencesKey("remote_custom_section_body")
        val CUSTOM_SECTION_CTA = stringPreferencesKey("remote_custom_section_cta")
        val CUSTOM_SECTION_URL = stringPreferencesKey("remote_custom_section_url")
    }

    val prefsFlow: Flow<UserPrefsSnapshot> = context.dataStore.data.map { prefs ->
        UserPrefsSnapshot(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            themeMode = prefs[Keys.THEME] ?: "system",
            colorTheme = prefs[Keys.COLOR_THEME] ?: "pink",
            audioEnabled = prefs[Keys.AUDIO_ENABLED] ?: true,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 0.95f,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            selectedSubjectId = prefs[Keys.SELECTED_SUBJECT] ?: "ALL",
            freeSeedDone = prefs[Keys.FREE_SEED_DONE] ?: false,
            proSeedDone = prefs[Keys.PRO_SEED_DONE] ?: false,
            proEnabled = prefs[Keys.PRO_ENABLED] ?: true,
            contributeEnabled = prefs[Keys.CONTRIBUTE_ENABLED] ?: true,
            defaultTrialDays = prefs[Keys.DEFAULT_TRIAL_DAYS] ?: 7,
            supportUpiId = prefs[Keys.SUPPORT_UPI_ID] ?: "testpulse@upi",
            installDeviceFallbackId = prefs[Keys.DEVICE_FALLBACK] ?: "",
            trialStartMillis = prefs[Keys.TRIAL_START_MILLIS] ?: 0L,
            showNewsTicker = prefs[Keys.SHOW_NEWS_TICKER] ?: true,
            newsTitle = prefs[Keys.NEWS_TITLE] ?: "",
            newsItems = decodeStringList(prefs[Keys.NEWS_ITEMS_JSON]),
            customSectionEnabled = prefs[Keys.CUSTOM_SECTION_ENABLED] ?: true,
            customSectionBadge = prefs[Keys.CUSTOM_SECTION_BADGE] ?: "",
            customSectionTitle = prefs[Keys.CUSTOM_SECTION_TITLE] ?: "",
            customSectionBody = prefs[Keys.CUSTOM_SECTION_BODY] ?: "",
            customSectionCtaLabel = prefs[Keys.CUSTOM_SECTION_CTA] ?: "",
            customSectionUrl = prefs[Keys.CUSTOM_SECTION_URL] ?: ""
        )
    }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME] = mode }
    }

    suspend fun setColorTheme(code: String) {
        context.dataStore.edit { it[Keys.COLOR_THEME] = code }
    }

    suspend fun setAudioEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUDIO_ENABLED] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.45f) }
    }

    suspend fun setSelectedSubject(topicId: String) {
        context.dataStore.edit { it[Keys.SELECTED_SUBJECT] = topicId.ifBlank { "ALL" } }
    }

    suspend fun updateRemoteConfig(
        proEnabled: Boolean,
        contributeEnabled: Boolean,
        defaultTrialDays: Int,
        supportUpiId: String,
        showNewsTicker: Boolean,
        newsTitle: String,
        newsItems: List<String>,
        customSectionEnabled: Boolean,
        customSectionBadge: String,
        customSectionTitle: String,
        customSectionBody: String,
        customSectionCtaLabel: String,
        customSectionUrl: String
    ) {
        context.dataStore.edit {
            it[Keys.PRO_ENABLED] = proEnabled
            it[Keys.CONTRIBUTE_ENABLED] = contributeEnabled
            it[Keys.DEFAULT_TRIAL_DAYS] = defaultTrialDays.coerceIn(0, 365)
            if (supportUpiId.isNotBlank()) it[Keys.SUPPORT_UPI_ID] = supportUpiId
            it[Keys.SHOW_NEWS_TICKER] = showNewsTicker
            it[Keys.NEWS_TITLE] = newsTitle
            it[Keys.NEWS_ITEMS_JSON] = encodeStringList(newsItems)
            it[Keys.CUSTOM_SECTION_ENABLED] = customSectionEnabled
            it[Keys.CUSTOM_SECTION_BADGE] = customSectionBadge
            it[Keys.CUSTOM_SECTION_TITLE] = customSectionTitle
            it[Keys.CUSTOM_SECTION_BODY] = customSectionBody
            it[Keys.CUSTOM_SECTION_CTA] = customSectionCtaLabel
            it[Keys.CUSTOM_SECTION_URL] = customSectionUrl
        }
    }

    private fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.filter { it.isNotBlank() }.forEach { arr.put(it.trim()) }
        return arr.toString()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i).trim()
                    if (value.isNotEmpty()) add(value)
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun ensureDeviceFallbackId(generated: String): String {
        val current = context.dataStore.data.first()[Keys.DEVICE_FALLBACK]
        if (!current.isNullOrBlank()) return current
        context.dataStore.edit { it[Keys.DEVICE_FALLBACK] = generated }
        return generated
    }

    suspend fun setTrialStartMillis(millis: Long) {
        context.dataStore.edit { it[Keys.TRIAL_START_MILLIS] = millis }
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
