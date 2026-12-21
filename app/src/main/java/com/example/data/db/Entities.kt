package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_history")
data class MediaHistoryEntity(
    @PrimaryKey val mediaUri: String,
    val mediaType: String, // "video" or "audio"
    val title: String,
    val subtitle: String,
    val durationMs: Long,
    val lastPositionMs: Long,
    val playCount: Int = 1,
    val lastPlayedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val mediaUri: String,
    val mediaType: String, // "video" or "audio"
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_items", primaryKeys = ["playlistId", "mediaUri"])
data class PlaylistItemEntity(
    val playlistId: Long,
    val mediaUri: String,
    val mediaType: String,
    val title: String,
    val artist: String = "",
    val durationMs: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_themes")
data class SavedThemeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val themeMode: String,
    val accentHex: Long,
    val backgroundUri: String?,
    val useDefaultBackdrop: Boolean,
    val blur: Float,
    val opacity: Float,
    val createdAt: Long = System.currentTimeMillis()
)
