package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaHistoryDao {
    @Query("SELECT * FROM media_history WHERE mediaType = :type ORDER BY lastPlayedAt DESC LIMIT 100")
    fun observeHistory(type: String): Flow<List<MediaHistoryEntity>>

    @Query("SELECT * FROM media_history WHERE mediaType = :type ORDER BY playCount DESC, lastPlayedAt DESC LIMIT 100")
    fun observeMostPlayed(type: String): Flow<List<MediaHistoryEntity>>

    @Query("SELECT * FROM media_history WHERE mediaUri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): MediaHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: MediaHistoryEntity)

    @Query("DELETE FROM media_history WHERE mediaType = :type")
    suspend fun clearByType(type: String)

    @Query("DELETE FROM media_history WHERE mediaUri = :uri")
    suspend fun deleteByUri(uri: String)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT mediaUri FROM favorites WHERE mediaType = :type")
    fun observeUrisByType(type: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE mediaUri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaUri = :uri)")
    suspend fun isFavorite(uri: String): Boolean
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_items ORDER BY addedAt DESC")
    fun observeAllPlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY addedAt DESC")
    fun observeItemsForPlaylist(playlistId: Long): Flow<List<PlaylistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun clearPlaylistItems(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaUri = :uri")
    suspend fun removePlaylistItem(playlistId: Long, uri: String)
}

@Dao
interface SavedThemeDao {
    @Query("SELECT * FROM saved_themes ORDER BY createdAt DESC")
    fun observeThemes(): Flow<List<SavedThemeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(theme: SavedThemeEntity): Long

    @Query("DELETE FROM saved_themes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
