package com.example.data.lyrics

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.LyricsCacheEntity
import com.example.data.local.LyricsDao
import com.example.model.LrcParser
import com.example.model.LyricsSource
import com.example.model.Song
import com.example.model.TrackLyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class LyricsRepository(
    private val context: Context,
    private val lyricsDao: LyricsDao,
    private val lrclibApi: LrclibApi,
    private val localExtractor: LocalLyricsExtractor,
) {
    val syncedLyricsCount: Flow<Int> = lyricsDao.observeSyncedCount()
    val totalCachedCount: Flow<Int> = lyricsDao.observeTotalCachedCount()

    fun observeLyricsForSong(song: Song): Flow<TrackLyrics> {
        return lyricsDao.observeLyrics(song.normalizedLyricsKey).map { cached ->
            if (cached == null) {
                TrackLyrics(
                    trackKey = song.normalizedLyricsKey,
                    syncedLines = emptyList(),
                    plainText = null,
                    source = LyricsSource.NONE,
                )
            } else {
                val parsed = LrcParser.parse(cached.syncedLyrics)
                val sourceEnum = runCatching { LyricsSource.valueOf(cached.source) }
                    .getOrDefault(if (parsed.isNotEmpty()) LyricsSource.LRCLIB else LyricsSource.LRCLIB_PLAIN)
                TrackLyrics(
                    trackKey = cached.trackKey,
                    syncedLines = parsed,
                    plainText = cached.plainLyrics,
                    source = sourceEnum,
                    isInstrumental = cached.instrumental,
                )
            }
        }
    }

    suspend fun resolveAndCacheLyrics(song: Song, forceRemoteRefresh: Boolean = false): TrackLyrics =
        withContext(Dispatchers.IO) {
            val key = song.normalizedLyricsKey
            if (!forceRemoteRefresh) {
                lyricsDao.getLyrics(key)?.let { cached ->
                    val parsed = LrcParser.parse(cached.syncedLyrics)
                    if (parsed.isNotEmpty() || !cached.plainLyrics.isNullOrBlank()) {
                        return@withContext TrackLyrics(
                            trackKey = key,
                            syncedLines = parsed,
                            plainText = cached.plainLyrics,
                            source = runCatching { LyricsSource.valueOf(cached.source) }
                                .getOrDefault(LyricsSource.LRCLIB),
                            isInstrumental = cached.instrumental,
                        )
                    }
                }
            }

            // 1. Local sidecar .lrc or embedded audio tags first
            val local = localExtractor.extract(song)
            if (local != null) {
                val parsed = LrcParser.parse(local.content)
                val source = when {
                    local.isSidecarLrc && parsed.isNotEmpty() -> LyricsSource.LOCAL_LRC
                    parsed.isNotEmpty() -> LyricsSource.EMBEDDED
                    else -> LyricsSource.EMBEDDED
                }
                val entity = LyricsCacheEntity(
                    trackKey = key,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    durationSec = (song.durationMs / 1000L).toInt(),
                    syncedLyrics = if (parsed.isNotEmpty()) local.content else null,
                    plainLyrics = if (parsed.isEmpty()) local.content else null,
                    instrumental = false,
                    source = source.name,
                    updatedAt = System.currentTimeMillis(),
                )
                lyricsDao.upsertLyrics(entity)
                return@withContext TrackLyrics(
                    trackKey = key,
                    syncedLines = parsed,
                    plainText = entity.plainLyrics,
                    source = source,
                )
            }

            // 2. Fallback to LRCLIB API (and schedule background sync if offline)
            val remote = fetchFromLrclib(song)
            if (remote != null) {
                val parsed = LrcParser.parse(remote.syncedLyrics)
                val source = when {
                    parsed.isNotEmpty() -> LyricsSource.LRCLIB
                    !remote.plainLyrics.isNullOrBlank() -> LyricsSource.LRCLIB_PLAIN
                    else -> LyricsSource.NONE
                }
                val entity = LyricsCacheEntity(
                    trackKey = key,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    durationSec = (song.durationMs / 1000L).toInt(),
                    syncedLyrics = remote.syncedLyrics,
                    plainLyrics = remote.plainLyrics,
                    instrumental = remote.instrumental,
                    source = source.name,
                    updatedAt = System.currentTimeMillis(),
                )
                lyricsDao.upsertLyrics(entity)
                return@withContext TrackLyrics(
                    trackKey = key,
                    syncedLines = parsed,
                    plainText = remote.plainLyrics,
                    source = source,
                    isInstrumental = remote.instrumental,
                )
            } else {
                enqueueBackgroundSyncForSong(song)
            }

            TrackLyrics(
                trackKey = key,
                syncedLines = emptyList(),
                plainText = null,
                source = LyricsSource.NONE,
            )
        }

    suspend fun fetchFromLrclib(song: Song): LrclibTrackDto? = withContext(Dispatchers.IO) {
        val cleanTitle = cleanQueryText(song.title)
        val cleanArtist = cleanQueryText(song.artist)
        val durationSec = (song.durationMs / 1000L).toInt().takeIf { it > 0 }

        runCatching {
            if (cleanArtist != "unknown artist") {
                val direct = lrclibApi.getLyrics(
                    trackName = cleanTitle,
                    artistName = cleanArtist,
                    albumName = song.album.takeIf { it.isNotBlank() && it != "Single" },
                    durationSeconds = durationSec,
                )
                if (direct.isSuccessful && direct.body() != null) {
                    val body = direct.body()!!
                    if (!body.syncedLyrics.isNullOrBlank() || !body.plainLyrics.isNullOrBlank() || body.instrumental) {
                        return@withContext body
                    }
                }
            }
            val searchResp = lrclibApi.searchLyrics(
                trackName = cleanTitle,
                artistName = cleanArtist.takeIf { it != "unknown artist" },
            )
            if (searchResp.isSuccessful) {
                val list = searchResp.body().orEmpty()
                return@withContext list.firstOrNull { !it.syncedLyrics.isNullOrBlank() }
                    ?: list.firstOrNull { !it.plainLyrics.isNullOrBlank() }
            }
        }
        null
    }

    fun enqueueBackgroundSyncForLibrary(songs: List<Song>) {
        if (songs.isEmpty()) return
        val topBatch = songs.take(40)
        val keys = topBatch.map { it.normalizedLyricsKey }.toTypedArray()
        val titles = topBatch.map { it.title }.toTypedArray()
        val artists = topBatch.map { it.artist }.toTypedArray()
        val albums = topBatch.map { it.album }.toTypedArray()
        val durations = topBatch.map { (it.durationMs / 1000L).toInt() }.toIntArray()

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<LyricsSyncWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    LyricsSyncWorker.KEY_TRACK_KEYS to keys,
                    LyricsSyncWorker.KEY_TITLES to titles,
                    LyricsSyncWorker.KEY_ARTISTS to artists,
                    LyricsSyncWorker.KEY_ALBUMS to albums,
                    LyricsSyncWorker.KEY_DURATIONS to durations,
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "lrclib_library_sync",
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun enqueueBackgroundSyncForSong(song: Song) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<LyricsSyncWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    LyricsSyncWorker.KEY_TRACK_KEYS to arrayOf(song.normalizedLyricsKey),
                    LyricsSyncWorker.KEY_TITLES to arrayOf(song.title),
                    LyricsSyncWorker.KEY_ARTISTS to arrayOf(song.artist),
                    LyricsSyncWorker.KEY_ALBUMS to arrayOf(song.album),
                    LyricsSyncWorker.KEY_DURATIONS to intArrayOf((song.durationMs / 1000L).toInt()),
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "lrclib_track_${song.id}",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun cleanQueryText(input: String): String {
        return input
            .replace(Regex("""\s*\([^)]*(feat|ft|official|audio|remaster|lyric|flac)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[[^\]]*]"""), "")
            .trim()
            .ifBlank { input.trim() }
    }
}
