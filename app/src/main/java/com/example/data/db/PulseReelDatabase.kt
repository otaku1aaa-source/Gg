package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MediaHistoryEntity::class,
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        SavedThemeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PulseReelDatabase : RoomDatabase() {
    abstract fun historyDao(): MediaHistoryDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun savedThemeDao(): SavedThemeDao

    companion object {
        @Volatile
        private var INSTANCE: PulseReelDatabase? = null

        fun getInstance(context: Context): PulseReelDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulseReelDatabase::class.java,
                    "pulsereel.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCE = it }
            }
        }
    }
}
