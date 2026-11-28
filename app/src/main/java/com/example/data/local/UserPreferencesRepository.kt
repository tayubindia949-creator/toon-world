package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.CatalogFilterMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

private val Context.toonPrefsDataStore by preferencesDataStore(name = "toon_world_prefs")

data class UserSettings(
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val preferredAudioLanguage: String = "en",
    val preferredSubtitleLanguage: String = "en",
    val subtitlesEnabled: Boolean = true,
    val subtitleTextScale: Float = 1.0f,
    val autoPlayNextEpisode: Boolean = true,
    val wifiOnlyStreaming: Boolean = false,
    val offlineFriendlyMode: Boolean = true,
    val uiTextScale: Float = 1.0f,
    val highContrastFocus: Boolean = false,
    val catalogFilterMode: CatalogFilterMode = CatalogFilterMode.ALL,
    val remoteCmsUrl: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language_code")
        val PREFERRED_AUDIO = stringPreferencesKey("preferred_audio_language")
        val PREFERRED_SUBTITLE = stringPreferencesKey("preferred_subtitle_language")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val SUBTITLE_TEXT_SCALE = floatPreferencesKey("subtitle_text_scale")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next_episode")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_streaming")
        val OFFLINE_FRIENDLY = booleanPreferencesKey("offline_friendly_mode")
        val UI_TEXT_SCALE = floatPreferencesKey("ui_text_scale")
        val HIGH_CONTRAST_FOCUS = booleanPreferencesKey("high_contrast_focus")
        val CATALOG_FILTER = stringPreferencesKey("catalog_filter_mode")
        val REMOTE_CMS_URL = stringPreferencesKey("remote_cms_url")
    }

    val settingsFlow: Flow<UserSettings> = context.toonPrefsDataStore.data.map { prefs ->
        val filterName = prefs[Keys.CATALOG_FILTER] ?: CatalogFilterMode.ALL.name
        val filterMode = runCatching { CatalogFilterMode.valueOf(filterName) }
            .getOrDefault(CatalogFilterMode.ALL)
        val appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
        UserSettings(
            appLanguage = appLanguage,
            preferredAudioLanguage = prefs[Keys.PREFERRED_AUDIO] ?: appLanguage.code,
            preferredSubtitleLanguage = prefs[Keys.PREFERRED_SUBTITLE] ?: appLanguage.code,
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            subtitleTextScale = prefs[Keys.SUBTITLE_TEXT_SCALE] ?: 1.0f,
            autoPlayNextEpisode = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            wifiOnlyStreaming = prefs[Keys.WIFI_ONLY] ?: false,
            offlineFriendlyMode = prefs[Keys.OFFLINE_FRIENDLY] ?: true,
            uiTextScale = prefs[Keys.UI_TEXT_SCALE] ?: 1.0f,
            highContrastFocus = prefs[Keys.HIGH_CONTRAST_FOCUS] ?: false,
            catalogFilterMode = filterMode,
            remoteCmsUrl = prefs[Keys.REMOTE_CMS_URL] ?: ""
        )
    }

    fun getInitialSettingsBlocking(): UserSettings = runBlocking {
        settingsFlow.first()
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.toonPrefsDataStore.edit {
            it[Keys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun setPreferredAudioLanguage(code: String) {
        context.toonPrefsDataStore.edit { it[Keys.PREFERRED_AUDIO] = code }
    }

    suspend fun setPreferredSubtitleLanguage(code: String) {
        context.toonPrefsDataStore.edit { it[Keys.PREFERRED_SUBTITLE] = code }
    }

    suspend fun setSubtitlesEnabled(enabled: Boolean) {
        context.toonPrefsDataStore.edit { it[Keys.SUBTITLES_ENABLED] = enabled }
    }

    suspend fun setSubtitleTextScale(scale: Float) {
        context.toonPrefsDataStore.edit { it[Keys.SUBTITLE_TEXT_SCALE] = scale }
    }

    suspend fun setAutoPlayNextEpisode(enabled: Boolean) {
        context.toonPrefsDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setWifiOnlyStreaming(enabled: Boolean) {
        context.toonPrefsDataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun setOfflineFriendlyMode(enabled: Boolean) {
        context.toonPrefsDataStore.edit { it[Keys.OFFLINE_FRIENDLY] = enabled }
    }

    suspend fun setUiTextScale(scale: Float) {
        context.toonPrefsDataStore.edit { it[Keys.UI_TEXT_SCALE] = scale }
    }

    suspend fun setHighContrastFocus(enabled: Boolean) {
        context.toonPrefsDataStore.edit { it[Keys.HIGH_CONTRAST_FOCUS] = enabled }
    }

    suspend fun setCatalogFilterMode(mode: CatalogFilterMode) {
        context.toonPrefsDataStore.edit { it[Keys.CATALOG_FILTER] = mode.name }
    }

    suspend fun setRemoteCmsUrl(url: String) {
        context.toonPrefsDataStore.edit { it[Keys.REMOTE_CMS_URL] = url.trim() }
    }
}
