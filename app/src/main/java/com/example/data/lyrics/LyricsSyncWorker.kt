package com.example.data.lyrics

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.EdgeDatabase
import com.example.data.local.LyricsCacheEntity
import com.example.model.LrcParser
import com.example.model.LyricsSource
import kotlinx.coroutines.delay

class LyricsSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val keys = inputData.getStringArray(KEY_TRACK_KEYS) ?: return Result.success()
        val titles = inputData.getStringArray(KEY_TITLES) ?: return Result.success()
        val artists = inputData.getStringArray(KEY_ARTISTS) ?: return Result.success()
        val albums = inputData.getStringArray(KEY_ALBUMS) ?: return Result.success()
        val durations = inputData.getIntArray(KEY_DURATIONS) ?: IntArray(keys.size)

        val db = EdgeDatabase.getInstance(applicationContext)
        val dao = db.lyricsDao()
        val api = LrclibApi.create()

        var anyTransientFailure = false

        for (i in keys.indices) {
            val key = keys[i]
            val existing = dao.getLyrics(key)
            if (existing != null && (!existing.syncedLyrics.isNullOrBlank() || !existing.plainLyrics.isNullOrBlank())) {
                continue
            }

            val title = titles.getOrNull(i).orEmpty()
            val artist = artists.getOrNull(i).orEmpty()
            val album = albums.getOrNull(i)?.takeIf { it.isNotBlank() && it != "Single" }
            val durationSec = durations.getOrNull(i)?.takeIf { it > 0 }
            if (title.isBlank()) continue

            val cleanedTitle = title
                .replace(Regex("""\s*\([^)]*(feat|ft|official|audio|remaster)[^)]*\)""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { title }
            val cleanedArtist = artist.trim()

            try {
                var dto: LrclibTrackDto? = null
                if (!cleanedArtist.equals("Unknown Artist", ignoreCase = true)) {
                    val direct = api.getLyrics(cleanedTitle, cleanedArtist, album, durationSec)
                    if (direct.isSuccessful) {
                        dto = direct.body()
                    }
                }
                if (dto == null || (dto.syncedLyrics.isNullOrBlank() && dto.plainLyrics.isNullOrBlank())) {
                    val search = api.searchLyrics(
                        trackName = cleanedTitle,
                        artistName = cleanedArtist.takeUnless { it.equals("Unknown Artist", ignoreCase = true) },
                    )
                    if (search.isSuccessful) {
                        val list = search.body().orEmpty()
                        dto = list.firstOrNull { !it.syncedLyrics.isNullOrBlank() }
                            ?: list.firstOrNull { !it.plainLyrics.isNullOrBlank() }
                    }
                }

                if (dto != null) {
                    val parsed = LrcParser.parse(dto.syncedLyrics)
                    val source = when {
                        parsed.isNotEmpty() -> LyricsSource.LRCLIB.name
                        !dto.plainLyrics.isNullOrBlank() -> LyricsSource.LRCLIB_PLAIN.name
                        else -> LyricsSource.NONE.name
                    }
                    dao.upsertLyrics(
                        LyricsCacheEntity(
                            trackKey = key,
                            title = title,
                            artist = artist,
                            album = album ?: "",
                            durationSec = durationSec ?: 0,
                            syncedLyrics = dto.syncedLyrics,
                            plainLyrics = dto.plainLyrics,
                            instrumental = dto.instrumental,
                            source = source,
                            updatedAt = System.currentTimeMillis(),
                        )
                    )
                }
                delay(200)
            } catch (_: Exception) {
                anyTransientFailure = true
            }
        }

        return if (anyTransientFailure) Result.retry() else Result.success()
    }

    companion object {
        const val KEY_TRACK_KEYS = "track_keys"
        const val KEY_TITLES = "titles"
        const val KEY_ARTISTS = "artists"
        const val KEY_ALBUMS = "albums"
        const val KEY_DURATIONS = "durations"
    }
}
