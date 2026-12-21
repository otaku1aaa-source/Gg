package com.example.data

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class VideoItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val folderName: String,
    val relativePath: String,
    val mimeType: String,
    val dateAddedSec: Long,
    val width: Int = 0,
    val height: Int = 0,
    val isUserAdded: Boolean = false
)

@Immutable
data class AudioItem(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtUri: Uri?,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val dateAddedSec: Long,
    val folderName: String,
    val isUserAdded: Boolean = false
)

@Immutable
data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

enum class ThemeMode(val id: String) {
    DARK("dark"),
    LIGHT("light"),
    AMOLED("amoled"),
    CUSTOM("custom")
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    ARABIC("ar")
}

enum class AudioSortOption {
    NAME, DATE, SIZE, DURATION
}

enum class AudioFilterTab {
    ALL, FAVORITES, RECENT, MOST_PLAYED, PLAYLISTS
}

enum class ConvertQuality(val kbps: Int, val label: String) {
    LOW(128, "128 kbps"),
    MEDIUM(192, "192 kbps"),
    HIGH(320, "320 kbps")
}

enum class VideoScaleMode {
    FIT, FILL, ZOOM
}

enum class RepeatModeOption {
    OFF, ONE, ALL
}

enum class EqualizerPreset(val labelEn: String, val labelAr: String, val levelsMb: List<Int>) {
    FLAT("Flat", "عادي", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass", "تعزيز البيس", listOf(600, 400, 100, 0, 100)),
    VOCAL("Vocal", "صوت غنائي", listOf(-100, 100, 450, 350, 100)),
    ELECTRONIC("EDM", "إلكتروني", listOf(500, 200, -100, 250, 500)),
    ROCK("Rock", "روك", listOf(450, 200, -150, 250, 450)),
    CINEMA("Cinema", "سينما", listOf(400, 150, 150, 300, 350))
}

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val customAccentHex: Long = 0xFFFF4D6D,
    val backgroundImageUri: String? = null,
    val useDefaultAmbientBg: Boolean = true,
    val backgroundBlur: Float = 16f,
    val backgroundOpacity: Float = 0.28f,
    val autoThemeFromBackground: Boolean = false,
    val autoPlay: Boolean = true,
    val autoReplay: Boolean = true,
    val autoNext: Boolean = false,
    val convertQuality: ConvertQuality = ConvertQuality.HIGH,
    val downloadFolder: String = "PulseReel",
    val videoQualityLabel: String = "Original",
    val pipEnabled: Boolean = true,
    val lockScreenSwipeEnabled: Boolean = true,
    val subtitleSizeSp: Float = 16f,
    val subtitleColorHex: Long = 0xFFFFFFFF,
    val subtitleSyncMs: Long = 0L,
    val language: AppLanguage = AppLanguage.ENGLISH
)

@Immutable
data class MediaOperationStatus(
    val isRunning: Boolean = false,
    val label: String = "",
    val progress: Float = 0f,
    val message: String? = null,
    val isError: Boolean = false
)

enum class AppTab {
    REELS, MP3, SETTINGS
}
