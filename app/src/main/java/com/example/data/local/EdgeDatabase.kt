package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LyricsCacheEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        FavoriteEntity::class,
        PlayHistoryEntity::class,
        FolderRuleEntity::class,
        ArtworkCacheEntity::class,
        ExcludedTrackEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class EdgeDatabase : RoomDatabase() {
    abstract fun lyricsDao(): LyricsDao
    abstract fun libraryDao(): LibraryDao
    abstract fun folderRuleDao(): FolderRuleDao
    abstract fun artworkDao(): ArtworkDao

    companion object {
        @Volatile
        private var INSTANCE: EdgeDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS artwork_cache (
                        songId INTEGER NOT NULL PRIMARY KEY,
                        localFilePath TEXT,
                        hasLocalArt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS excluded_tracks (
                        songId INTEGER NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        excludedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): EdgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EdgeDatabase::class.java,
                    "edge_music.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
