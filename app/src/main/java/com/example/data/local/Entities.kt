package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lyrics_cache")
data class LyricsCacheEntity(
    @PrimaryKey val trackKey: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationSec: Int,
    val syncedLyrics: String?,
    val plainLyrics: String?,
    val instrumental: Boolean,
    val source: String,
    val updatedAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "songId"],
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val songId: Long,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: Long,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey val songId: Long,
    val playedAt: Long = System.currentTimeMillis(),
    val playCount: Int = 1,
)

@Entity(tableName = "folder_rules")
data class FolderRuleEntity(
    @PrimaryKey val folderPath: String,
    val folderName: String,
    val mode: String, // "INCLUDED" or "EXCLUDED"
)

@Entity(tableName = "artwork_cache")
data class ArtworkCacheEntity(
    @PrimaryKey val songId: Long,
    val localFilePath: String?, // null if checked and unavailable
    val hasLocalArt: Boolean,
    val updatedAt: Long,
)

@Entity(tableName = "excluded_tracks")
data class ExcludedTrackEntity(
    @PrimaryKey val songId: Long,
    val title: String,
    val excludedAt: Long = System.currentTimeMillis(),
)
