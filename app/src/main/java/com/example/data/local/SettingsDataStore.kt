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

private val Context.kinetikDataStore: DataStore<Preferences> by preferencesDataStore(name = "kinetik_settings")

data class PlayerSettings(
    val backgroundAudioEnabled: Boolean = true,
    val autoPlayNext: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val skipIntervalSeconds: Int = 10,
    val preferAudioDeck: Boolean = false,
    val vaultLimitMb: Int = 1024,
    val streamCacheLimitMb: Int = 256,
    val autoPruneCache: Boolean = true,
    val skipSilenceEnabled: Boolean = false
)

data class ResumptionSnapshot(
    val mediaId: String,
    val positionMs: Long
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val BACKGROUND_AUDIO = booleanPreferencesKey("background_audio")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val SKIP_SECONDS = intPreferencesKey("skip_seconds")
        val PREFER_AUDIO_DECK = booleanPreferencesKey("prefer_audio_deck")
        val VAULT_LIMIT_MB = intPreferencesKey("vault_limit_mb")
        val STREAM_CACHE_LIMIT_MB = intPreferencesKey("stream_cache_limit_mb")
        val AUTO_PRUNE_CACHE = booleanPreferencesKey("auto_prune_cache")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val LAST_MEDIA_ID = stringPreferencesKey("last_media_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    }

    val settingsFlow: Flow<PlayerSettings> = context.kinetikDataStore.data.map { prefs ->
        PlayerSettings(
            backgroundAudioEnabled = prefs[Keys.BACKGROUND_AUDIO] ?: true,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            skipIntervalSeconds = prefs[Keys.SKIP_SECONDS] ?: 10,
            preferAudioDeck = prefs[Keys.PREFER_AUDIO_DECK] ?: false,
            vaultLimitMb = prefs[Keys.VAULT_LIMIT_MB] ?: 1024,
            streamCacheLimitMb = prefs[Keys.STREAM_CACHE_LIMIT_MB] ?: 256,
            autoPruneCache = prefs[Keys.AUTO_PRUNE_CACHE] ?: true,
            skipSilenceEnabled = prefs[Keys.SKIP_SILENCE] ?: false
        )
    }

    suspend fun getSettingsSnapshot(): PlayerSettings = settingsFlow.first()

    suspend fun saveResumption(mediaId: String, positionMs: Long) {
        context.kinetikDataStore.edit {
            it[Keys.LAST_MEDIA_ID] = mediaId
            it[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
        }
    }

    suspend fun getResumptionSnapshot(): ResumptionSnapshot? {
        val prefs = context.kinetikDataStore.data.first()
        val id = prefs[Keys.LAST_MEDIA_ID] ?: return null
        return ResumptionSnapshot(
            mediaId = id,
            positionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L
        )
    }

    suspend fun setBackgroundAudio(enabled: Boolean) {
        context.kinetikDataStore.edit { it[Keys.BACKGROUND_AUDIO] = enabled }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.kinetikDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setDefaultSpeed(speed: Float) {
        context.kinetikDataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setSkipInterval(seconds: Int) {
        context.kinetikDataStore.edit { it[Keys.SKIP_SECONDS] = seconds }
    }

    suspend fun setPreferAudioDeck(enabled: Boolean) {
        context.kinetikDataStore.edit { it[Keys.PREFER_AUDIO_DECK] = enabled }
    }

    suspend fun setVaultLimitMb(limitMb: Int) {
        context.kinetikDataStore.edit { it[Keys.VAULT_LIMIT_MB] = limitMb }
    }

    suspend fun setStreamCacheLimitMb(limitMb: Int) {
        context.kinetikDataStore.edit { it[Keys.STREAM_CACHE_LIMIT_MB] = limitMb }
    }

    suspend fun setAutoPruneCache(enabled: Boolean) {
        context.kinetikDataStore.edit { it[Keys.AUTO_PRUNE_CACHE] = enabled }
    }

    suspend fun setSkipSilence(enabled: Boolean) {
        context.kinetikDataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    }
}
