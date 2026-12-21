package com.example.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.db.FavoriteEntity
import com.example.data.db.MediaHistoryEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistItemEntity
import com.example.data.db.PulseReelDatabase
import com.example.data.db.SavedThemeEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class MediaRepository(
    private val context: Context,
    private val database: PulseReelDatabase
) {
    val videoHistory: Flow<List<MediaHistoryEntity>> = database.historyDao().observeHistory("video")
    val audioHistory: Flow<List<MediaHistoryEntity>> = database.historyDao().observeHistory("audio")
    val mostPlayedAudio: Flow<List<MediaHistoryEntity>> = database.historyDao().observeMostPlayed("audio")
    val favoriteVideoUris: Flow<List<String>> = database.favoriteDao().observeUrisByType("video")
    val favoriteAudioUris: Flow<List<String>> = database.favoriteDao().observeUrisByType("audio")
    val playlists: Flow<List<PlaylistEntity>> = database.playlistDao().observePlaylists()
    val playlistItems: Flow<List<PlaylistItemEntity>> = database.playlistDao().observeAllPlaylistItems()
    val savedThemes: Flow<List<SavedThemeEntity>> = database.savedThemeDao().observeThemes()

    suspend fun scanDeviceVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<VideoItem>()
        val projection = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.TITLE)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.MIME_TYPE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                add(MediaStore.Video.Media.DATA)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        try {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val displayCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else {
                    cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(displayCol) ?: "Video $id"
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: displayName.substringBeforeLast('.')
                    val size = cursor.getLong(sizeCol)
                    if (size <= 0L) continue
                    val rawPath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else ""
                    val folder = cursor.getString(bucketCol)?.takeIf { it.isNotBlank() }
                        ?: rawPath.trim('/').substringBeforeLast('/').substringAfterLast('/').ifBlank { "Videos" }
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    result += VideoItem(
                        id = id,
                        uri = uri,
                        name = title,
                        displayName = displayName,
                        durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                        sizeBytes = size,
                        folderName = folder,
                        relativePath = rawPath,
                        mimeType = cursor.getString(mimeCol) ?: "video/mp4",
                        dateAddedSec = cursor.getLong(dateCol),
                        width = cursor.getInt(widthCol),
                        height = cursor.getInt(heightCol)
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission not granted yet
        } catch (_: Exception) {
            // Fallback cleanly on OEM query quirks
        }
        result
    }

    suspend fun scanDeviceAudio(): List<AudioItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<AudioItem>()
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.SIZE} > 0"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val displayCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(displayCol) ?: "Track $id"
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: displayName.substringBeforeLast('.')
                    val artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Artist"
                    val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Local Audio"
                    val albumId = cursor.getLong(albumIdCol)
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
                    } else null
                    val rawPath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else ""
                    val folder = rawPath.trim('/').substringBeforeLast('/').substringAfterLast('/').ifBlank { "Music" }
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val duration = cursor.getLong(durCol).coerceAtLeast(0L)
                    result += AudioItem(
                        id = id,
                        uri = uri,
                        title = title,
                        artist = artist,
                        album = album,
                        albumArtUri = artUri,
                        durationMs = duration,
                        sizeBytes = cursor.getLong(sizeCol),
                        mimeType = cursor.getString(mimeCol) ?: "audio/mpeg",
                        dateAddedSec = cursor.getLong(dateCol),
                        folderName = folder
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission not granted yet
        } catch (_: Exception) {
            // Ignore malformed rows
        }
        result
    }

    suspend fun videoFromPickedUri(uri: Uri): VideoItem = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri) ?: "Selected Video.mp4"
        val size = queryFileSize(uri)
        var duration = 0L
        var width = 0
        var height = 0
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }
        VideoItem(
            id = System.nanoTime(),
            uri = uri,
            name = displayName.substringBeforeLast('.'),
            displayName = displayName,
            durationMs = duration,
            sizeBytes = size,
            folderName = "Imported",
            relativePath = "Imported/",
            mimeType = context.contentResolver.getType(uri) ?: "video/mp4",
            dateAddedSec = System.currentTimeMillis() / 1000L,
            width = width,
            height = height,
            isUserAdded = true
        )
    }

    suspend fun audioFromPickedUri(uri: Uri): AudioItem = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri) ?: "Selected Track.mp3"
        var duration = 0L
        var title = displayName.substringBeforeLast('.')
        var artist = "Unknown Artist"
        var album = "Imported"
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }
        AudioItem(
            id = System.nanoTime(),
            uri = uri,
            title = title,
            artist = artist,
            album = album,
            albumArtUri = null,
            durationMs = duration,
            sizeBytes = queryFileSize(uri),
            mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg",
            dateAddedSec = System.currentTimeMillis() / 1000L,
            folderName = "Imported",
            isUserAdded = true
        )
    }

    suspend fun recordHistory(
        uri: String,
        mediaType: String,
        title: String,
        subtitle: String,
        durationMs: Long,
        positionMs: Long,
        incrementPlayCount: Boolean
    ) {
        val existing = database.historyDao().getByUri(uri)
        val count = if (incrementPlayCount) (existing?.playCount ?: 0) + 1 else (existing?.playCount ?: 1)
        database.historyDao().upsert(
            MediaHistoryEntity(
                mediaUri = uri,
                mediaType = mediaType,
                title = title,
                subtitle = subtitle,
                durationMs = durationMs.coerceAtLeast(existing?.durationMs ?: 0L),
                lastPositionMs = positionMs.coerceAtLeast(0L),
                playCount = count,
                lastPlayedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getResumePosition(uri: String): Long {
        return database.historyDao().getByUri(uri)?.lastPositionMs ?: 0L
    }

    suspend fun clearHistory(mediaType: String) {
        database.historyDao().clearByType(mediaType)
    }

    suspend fun toggleFavorite(uri: String, mediaType: String, title: String): Boolean {
        val exists = database.favoriteDao().isFavorite(uri)
        return if (exists) {
            database.favoriteDao().deleteByUri(uri)
            false
        } else {
            database.favoriteDao().insert(FavoriteEntity(uri, mediaType, title))
            true
        }
    }

    suspend fun createPlaylist(name: String): Long = database.playlistDao().insertPlaylist(
        PlaylistEntity(name = name.trim())
    )

    suspend fun deletePlaylist(id: Long) {
        database.playlistDao().clearPlaylistItems(id)
        database.playlistDao().deletePlaylist(id)
    }

    suspend fun addToPlaylist(
        playlistId: Long,
        mediaUri: String,
        mediaType: String,
        title: String,
        artist: String,
        durationMs: Long
    ) {
        database.playlistDao().insertPlaylistItem(
            PlaylistItemEntity(playlistId, mediaUri, mediaType, title, artist, durationMs)
        )
    }

    suspend fun removeFromPlaylist(playlistId: Long, mediaUri: String) {
        database.playlistDao().removePlaylistItem(playlistId, mediaUri)
    }

    suspend fun saveThemePreset(
        name: String,
        settings: AppSettings
    ) {
        database.savedThemeDao().insert(
            SavedThemeEntity(
                name = name.trim(),
                themeMode = settings.themeMode.id,
                accentHex = settings.customAccentHex,
                backgroundUri = settings.backgroundImageUri,
                useDefaultBackdrop = settings.useDefaultAmbientBg,
                blur = settings.backgroundBlur,
                opacity = settings.backgroundOpacity
            )
        )
    }

    suspend fun deleteThemePreset(id: Long) {
        database.savedThemeDao().deleteById(id)
    }

    suspend fun renameMedia(uri: Uri, newName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
            }
            context.contentResolver.update(uri, values, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }

    suspend fun deleteMedia(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val rows = context.contentResolver.delete(uri, null, null)
            if (rows > 0) {
                database.historyDao().deleteByUri(uri.toString())
                database.favoriteDao().deleteByUri(uri.toString())
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun saveCopyToFolder(uri: Uri, displayName: String, folderName: String, isVideo: Boolean): String? =
        withContext(Dispatchers.IO) {
            try {
                val safeName = displayName.ifBlank { if (isVideo) "video.mp4" else "audio.mp3" }
                val mime = context.contentResolver.getType(uri) ?: if (isVideo) "video/mp4" else "audio/mpeg"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val collection = if (isVideo) {
                        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else {
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    }
                    val relDir = if (isVideo) "Movies/$folderName" else "Music/$folderName"
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, "copy_$safeName")
                        put(MediaStore.MediaColumns.MIME_TYPE, mime)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
                    }
                    val dest = context.contentResolver.insert(collection, values) ?: return@withContext null
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        context.contentResolver.openOutputStream(dest)?.use { output ->
                            input.copyTo(output)
                        }
                    }
                    "$relDir/copy_$safeName"
                } else {
                    val baseDir = context.getExternalFilesDir(if (isVideo) "Movies" else "Music")
                        ?: context.filesDir
                    val outDir = File(baseDir, folderName).apply { mkdirs() }
                    val outFile = File(outDir, "copy_$safeName")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    outFile.absolutePath
                }
            } catch (_: Exception) {
                null
            }
        }

    fun calculateCacheSizeBytes(): Long {
        fun dirSize(file: File?): Long {
            if (file == null || !file.exists()) return 0L
            return if (file.isDirectory) {
                file.listFiles()?.sumOf { dirSize(it) } ?: 0L
            } else {
                file.length()
            }
        }
        return dirSize(context.cacheDir) + dirSize(context.externalCacheDir)
    }

    fun clearAppCache(): Boolean {
        return runCatching {
            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            context.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            true
        }.getOrDefault(false)
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun queryFileSize(uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getLong(0) else 0L
        } ?: 0L
    }.getOrDefault(0L)
}
