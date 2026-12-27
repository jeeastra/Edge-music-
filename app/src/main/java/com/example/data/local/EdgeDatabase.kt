package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LyricsCacheEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        FavoriteEntity::class,
        PlayHistoryEntity::class,
        FolderRuleEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class EdgeDatabase : RoomDatabase() {
    abstract fun lyricsDao(): LyricsDao
    abstract fun libraryDao(): LibraryDao
    abstract fun folderRuleDao(): FolderRuleDao

    companion object {
        @Volatile
        private var INSTANCE: EdgeDatabase? = null

        fun getInstance(context: Context): EdgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EdgeDatabase::class.java,
                    "edge_music.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
