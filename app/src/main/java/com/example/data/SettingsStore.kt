package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val Context.settingsDataStore by preferencesDataStore(name = "pulsereel_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_HEX = longPreferencesKey("accent_hex")
        val BG_URI = stringPreferencesKey("bg_uri")
        val USE_DEFAULT_BG = booleanPreferencesKey("use_default_bg")
        val BG_BLUR = floatPreferencesKey("bg_blur")
        val BG_OPACITY = floatPreferencesKey("bg_opacity")
        val AUTO_THEME_BG = booleanPreferencesKey("auto_theme_bg")
        val AUTO_PLAY = booleanPreferencesKey("auto_play")
        val AUTO_REPLAY = booleanPreferencesKey("auto_replay")
        val AUTO_NEXT = booleanPreferencesKey("auto_next")
        val CONVERT_QUALITY = stringPreferencesKey("convert_quality")
        val DOWNLOAD_FOLDER = stringPreferencesKey("download_folder")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val PIP_ENABLED = booleanPreferencesKey("pip_enabled")
        val LOCK_SWIPE = booleanPreferencesKey("lock_swipe")
        val SUB_SIZE = floatPreferencesKey("sub_size")
        val SUB_COLOR = longPreferencesKey("sub_color")
        val SUB_SYNC = longPreferencesKey("sub_sync")
        val LANGUAGE = stringPreferencesKey("language")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.entries.find { it.id == prefs[Keys.THEME_MODE] } ?: ThemeMode.DARK,
            customAccentHex = prefs[Keys.ACCENT_HEX] ?: 0xFFFF4D6D,
            backgroundImageUri = prefs[Keys.BG_URI]?.takeIf { it.isNotBlank() },
            useDefaultAmbientBg = prefs[Keys.USE_DEFAULT_BG] ?: true,
            backgroundBlur = prefs[Keys.BG_BLUR] ?: 16f,
            backgroundOpacity = prefs[Keys.BG_OPACITY] ?: 0.28f,
            autoThemeFromBackground = prefs[Keys.AUTO_THEME_BG] ?: false,
            autoPlay = prefs[Keys.AUTO_PLAY] ?: true,
            autoReplay = prefs[Keys.AUTO_REPLAY] ?: true,
            autoNext = prefs[Keys.AUTO_NEXT] ?: false,
            convertQuality = ConvertQuality.entries.find { it.name == prefs[Keys.CONVERT_QUALITY] }
                ?: ConvertQuality.HIGH,
            downloadFolder = prefs[Keys.DOWNLOAD_FOLDER] ?: "PulseReel",
            videoQualityLabel = prefs[Keys.VIDEO_QUALITY] ?: "Original",
            pipEnabled = prefs[Keys.PIP_ENABLED] ?: true,
            lockScreenSwipeEnabled = prefs[Keys.LOCK_SWIPE] ?: true,
            subtitleSizeSp = prefs[Keys.SUB_SIZE] ?: 16f,
            subtitleColorHex = prefs[Keys.SUB_COLOR] ?: 0xFFFFFFFF,
            subtitleSyncMs = prefs[Keys.SUB_SYNC] ?: 0L,
            language = AppLanguage.entries.find { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.ENGLISH
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val current = settingsFlow.first()
        saveSettings(transform(current))
    }

    suspend fun saveSettings(s: AppSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = s.themeMode.id
            prefs[Keys.ACCENT_HEX] = s.customAccentHex
            prefs[Keys.BG_URI] = s.backgroundImageUri.orEmpty()
            prefs[Keys.USE_DEFAULT_BG] = s.useDefaultAmbientBg
            prefs[Keys.BG_BLUR] = s.backgroundBlur
            prefs[Keys.BG_OPACITY] = s.backgroundOpacity
            prefs[Keys.AUTO_THEME_BG] = s.autoThemeFromBackground
            prefs[Keys.AUTO_PLAY] = s.autoPlay
            prefs[Keys.AUTO_REPLAY] = s.autoReplay
            prefs[Keys.AUTO_NEXT] = s.autoNext
            prefs[Keys.CONVERT_QUALITY] = s.convertQuality.name
            prefs[Keys.DOWNLOAD_FOLDER] = s.downloadFolder
            prefs[Keys.VIDEO_QUALITY] = s.videoQualityLabel
            prefs[Keys.PIP_ENABLED] = s.pipEnabled
            prefs[Keys.LOCK_SWIPE] = s.lockScreenSwipeEnabled
            prefs[Keys.SUB_SIZE] = s.subtitleSizeSp
            prefs[Keys.SUB_COLOR] = s.subtitleColorHex
            prefs[Keys.SUB_SYNC] = s.subtitleSyncMs
            prefs[Keys.LANGUAGE] = s.language.code
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.Default) {
        val s = settingsFlow.first()
        JSONObject().apply {
            put("app", "PulseReel")
            put("version", 1)
            put("themeMode", s.themeMode.id)
            put("customAccentHex", s.customAccentHex)
            put("backgroundImageUri", s.backgroundImageUri ?: "")
            put("useDefaultAmbientBg", s.useDefaultAmbientBg)
            put("backgroundBlur", s.backgroundBlur.toDouble())
            put("backgroundOpacity", s.backgroundOpacity.toDouble())
            put("autoThemeFromBackground", s.autoThemeFromBackground)
            put("autoPlay", s.autoPlay)
            put("autoReplay", s.autoReplay)
            put("autoNext", s.autoNext)
            put("convertQuality", s.convertQuality.name)
            put("downloadFolder", s.downloadFolder)
            put("videoQualityLabel", s.videoQualityLabel)
            put("pipEnabled", s.pipEnabled)
            put("lockScreenSwipeEnabled", s.lockScreenSwipeEnabled)
            put("subtitleSizeSp", s.subtitleSizeSp.toDouble())
            put("subtitleColorHex", s.subtitleColorHex)
            put("subtitleSyncMs", s.subtitleSyncMs)
            put("language", s.language.code)
        }.toString(2)
    }

    suspend fun importBackupFromUri(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return@withContext false
            importBackupJson(raw)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun importBackupJson(raw: String): Boolean = withContext(Dispatchers.Default) {
        try {
            val obj = JSONObject(raw)
            val current = settingsFlow.first()
            val restored = current.copy(
                themeMode = ThemeMode.entries.find { it.id == obj.optString("themeMode") } ?: current.themeMode,
                customAccentHex = obj.optLong("customAccentHex", current.customAccentHex),
                backgroundImageUri = obj.optString("backgroundImageUri").takeIf { it.isNotBlank() },
                useDefaultAmbientBg = obj.optBoolean("useDefaultAmbientBg", current.useDefaultAmbientBg),
                backgroundBlur = obj.optDouble("backgroundBlur", current.backgroundBlur.toDouble()).toFloat()
                    .coerceIn(0f, 30f),
                backgroundOpacity = obj.optDouble("backgroundOpacity", current.backgroundOpacity.toDouble()).toFloat()
                    .coerceIn(0.05f, 0.85f),
                autoThemeFromBackground = obj.optBoolean("autoThemeFromBackground", current.autoThemeFromBackground),
                autoPlay = obj.optBoolean("autoPlay", current.autoPlay),
                autoReplay = obj.optBoolean("autoReplay", current.autoReplay),
                autoNext = obj.optBoolean("autoNext", current.autoNext),
                convertQuality = ConvertQuality.entries.find { it.name == obj.optString("convertQuality") }
                    ?: current.convertQuality,
                downloadFolder = obj.optString("downloadFolder", current.downloadFolder).ifBlank { "PulseReel" },
                videoQualityLabel = obj.optString("videoQualityLabel", current.videoQualityLabel),
                pipEnabled = obj.optBoolean("pipEnabled", current.pipEnabled),
                lockScreenSwipeEnabled = obj.optBoolean("lockScreenSwipeEnabled", current.lockScreenSwipeEnabled),
                subtitleSizeSp = obj.optDouble("subtitleSizeSp", current.subtitleSizeSp.toDouble()).toFloat()
                    .coerceIn(12f, 28f),
                subtitleColorHex = obj.optLong("subtitleColorHex", current.subtitleColorHex),
                subtitleSyncMs = obj.optLong("subtitleSyncMs", current.subtitleSyncMs),
                language = AppLanguage.entries.find { it.code == obj.optString("language") } ?: current.language
            )
            saveSettings(restored)
            true
        } catch (_: Exception) {
            false
        }
    }
}
