package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics_cache WHERE trackKey = :trackKey LIMIT 1")
    fun observeLyrics(trackKey: String): Flow<LyricsCacheEntity?>

    @Query("SELECT * FROM lyrics_cache WHERE trackKey = :trackKey LIMIT 1")
    suspend fun getLyrics(trackKey: String): LyricsCacheEntity?

    @Query("SELECT COUNT(*) FROM lyrics_cache WHERE syncedLyrics IS NOT NULL AND syncedLyrics != ''")
    fun observeSyncedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM lyrics_cache")
    fun observeTotalCachedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLyrics(entity: LyricsCacheEntity)

    @Query("DELETE FROM lyrics_cache")
    suspend fun clearAll()
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun removeFavorite(songId: Long)

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT 50")
    fun observePlayHistory(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history WHERE songId = :songId LIMIT 1")
    suspend fun getHistoryEntry(songId: Long): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entity: PlayHistoryEntity)

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deletePlaylistTracks(playlistId: Long)

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC, addedAt ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC, addedAt ASC")
    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(entry: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, songId: Long)
}

@Dao
interface FolderRuleDao {
    @Query("SELECT * FROM folder_rules")
    fun observeFolderRules(): Flow<List<FolderRuleEntity>>

    @Query("SELECT * FROM folder_rules")
    suspend fun getFolderRulesOnce(): List<FolderRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: FolderRuleEntity)

    @Query("DELETE FROM folder_rules WHERE folderPath = :folderPath")
    suspend fun deleteRule(folderPath: String)

    @Query("SELECT songId FROM excluded_tracks")
    suspend fun getExcludedTrackIdsOnce(): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun excludeTrack(entity: ExcludedTrackEntity)

    @Query("DELETE FROM excluded_tracks")
    suspend fun clearExcludedTracks()
}

@Dao
interface ArtworkDao {
    @Query("SELECT * FROM artwork_cache")
    fun observeAllArtwork(): Flow<List<ArtworkCacheEntity>>

    @Query("SELECT * FROM artwork_cache WHERE songId = :songId LIMIT 1")
    suspend fun getArtwork(songId: Long): ArtworkCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArtwork(entity: ArtworkCacheEntity)

    @Query("DELETE FROM artwork_cache WHERE localFilePath IS NULL AND hasLocalArt = 0")
    suspend fun clearMissingEntries()
}
