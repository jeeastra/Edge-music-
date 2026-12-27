package com.example.data.artwork

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.local.ArtworkCacheEntity
import com.example.data.local.ArtworkDao
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

class ArtworkRepository(
    private val context: Context,
    private val artworkDao: ArtworkDao,
) {
    private val httpClient: OkHttpClient = ArtworkApi.buildHttpClient()
    private val artworkApi: ArtworkApi = ArtworkApi.create(httpClient)
    private val artDir: File by lazy {
        File(context.filesDir, "album_art").apply { mkdirs() }
    }

    val downloadedArtworkMap: Flow<Map<Long, Uri>> = artworkDao.observeAllArtwork()
        .map { rows ->
            rows.mapNotNull { row ->
                val path = row.localFilePath ?: return@mapNotNull null
                val f = File(path)
                if (f.exists() && f.length() > 0L) row.songId to Uri.fromFile(f) else null
            }.toMap()
        }

    suspend fun resolveMissingArtworkBatch(songs: List<Song>) = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(3)
        val retryCooldownMs = 12L * 60 * 60 * 1000L
        val now = System.currentTimeMillis()

        coroutineScope {
            songs.forEach { song ->
                launch {
                    semaphore.withPermit {
                        val existing = artworkDao.getArtwork(song.id)
                        if (existing != null) {
                            val existingPath = existing.localFilePath
                            if (existing.hasLocalArt || (existingPath != null && File(existingPath).exists())) {
                                return@withPermit
                            }
                            if (now - existing.updatedAt < retryCooldownMs) {
                                return@withPermit
                            }
                        }

                        if (hasEmbeddedOrMediaStoreArt(song)) {
                            artworkDao.upsertArtwork(
                                ArtworkCacheEntity(
                                    songId = song.id,
                                    localFilePath = null,
                                    hasLocalArt = true,
                                    updatedAt = now,
                                )
                            )
                            return@withPermit
                        }

                        val downloadedFile = fetchAndSaveCover(song)
                        artworkDao.upsertArtwork(
                            ArtworkCacheEntity(
                                songId = song.id,
                                localFilePath = downloadedFile?.absolutePath,
                                hasLocalArt = false,
                                updatedAt = now,
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun forceRefreshMissingArtwork(songs: List<Song>) {
        withContext(Dispatchers.IO) {
            artworkDao.clearMissingEntries()
        }
        resolveMissingArtworkBatch(songs)
    }

    private fun hasEmbeddedOrMediaStoreArt(song: Song): Boolean {
        // 1. Check MediaStore album art stream quickly
        song.albumArtUri?.let { uri ->
            val canOpen = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.read() != -1
                } ?: false
            }.getOrDefault(false)
            if (canOpen) return true
        }

        // 2. Check embedded artwork picture inside the audio file
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, song.contentUri)
            mmr.embeddedPicture != null
        } catch (_: Exception) {
            false
        } finally {
            runCatching { mmr.release() }
        }
    }

    private suspend fun fetchAndSaveCover(song: Song): File? {
        val cleanTitle = cleanQuery(song.title)
        val cleanArtist = cleanQuery(song.artist)
        val query = if (cleanArtist.equals("unknown artist", ignoreCase = true) || cleanArtist.isBlank()) {
            cleanTitle
        } else {
            "$cleanArtist $cleanTitle"
        }
        if (query.isBlank()) return null

        val artUrl = runCatching {
            val resp = artworkApi.searchTrackArtwork(term = query)
            if (!resp.isSuccessful) return@runCatching null
            val rawUrl = resp.body()?.results?.firstOrNull()?.artworkUrl100 ?: return@runCatching null
            rawUrl.replace("100x100bb", "600x600bb").replace("http://", "https://")
        }.getOrNull() ?: return null

        return runCatching {
            val request = Request.Builder().url(artUrl).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val bytes = response.body?.bytes() ?: return@runCatching null
                if (bytes.size < 1024) return@runCatching null
                val outFile = File(artDir, "cover_${song.id}.jpg")
                outFile.writeBytes(bytes)
                outFile
            }
        }.getOrNull()
    }

    private fun cleanQuery(raw: String): String {
        return raw
            .replace(Regex("""\([^)]*(official|lyric|audio|mp3|flac|hd|remaster|320|kbps|video)[^)]*\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[[^\]]*]"""), "")
            .replace(Regex("""[_]+"""), " ")
            .trim()
    }
}
