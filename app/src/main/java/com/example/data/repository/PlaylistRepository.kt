package com.example.data.repository

import com.example.data.local.FavoriteEntity
import com.example.data.local.LibraryDao
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlaylistRepository(private val libraryDao: LibraryDao) {

    val favoriteIds: Flow<Set<Long>> = libraryDao.observeFavorites()
        .map { list -> list.map { it.songId }.toSet() }

    val recentHistoryIds: Flow<List<Long>> = libraryDao.observePlayHistory()
        .map { list -> list.map { it.songId } }

    val playlists: Flow<List<PlaylistEntity>> = libraryDao.observePlaylists()

    val allPlaylistTracks: Flow<List<PlaylistTrackEntity>> = libraryDao.observeAllPlaylistTracks()

    fun observeTracksForPlaylist(playlistId: Long): Flow<List<PlaylistTrackEntity>> =
        libraryDao.observePlaylistTracks(playlistId)

    suspend fun toggleFavorite(songId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            libraryDao.removeFavorite(songId)
        } else {
            libraryDao.addFavorite(FavoriteEntity(songId = songId))
        }
    }

    suspend fun recordPlayback(songId: Long) {
        val existing = libraryDao.getHistoryEntry(songId)
        libraryDao.upsertHistory(
            PlayHistoryEntity(
                songId = songId,
                playedAt = System.currentTimeMillis(),
                playCount = (existing?.playCount ?: 0) + 1,
            )
        )
    }

    suspend fun createPlaylist(name: String): Long {
        return libraryDao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        libraryDao.renamePlaylist(playlistId, newName.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        libraryDao.deletePlaylistTracks(playlistId)
        libraryDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, songId: Long, position: Int) {
        libraryDao.addTrackToPlaylist(
            PlaylistTrackEntity(
                playlistId = playlistId,
                songId = songId,
                position = position,
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, songId: Long) {
        libraryDao.removeTrackFromPlaylist(playlistId, songId)
    }
}
