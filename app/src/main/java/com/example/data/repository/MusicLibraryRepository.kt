package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.data.local.ExcludedTrackEntity
import com.example.data.local.FolderRuleDao
import com.example.data.local.FolderRuleEntity
import com.example.model.DiscoveredFolder
import com.example.model.FolderRuleMode
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MusicLibraryRepository(
    private val context: Context,
    private val folderRuleDao: FolderRuleDao,
) {
    data class ScanResult(
        val songs: List<Song>,
        val discoveredFolders: List<DiscoveredFolder>,
        val totalScannedCount: Int,
        val filteredOutCount: Int,
    )

    private val excludedPathSegments = listOf(
        // Messengers & Recorders
        "whatsapp audio",
        "whatsapp voice notes",
        "whatsapp/media/whatsapp audio",
        "whatsapp/media/whatsapp voice notes",
        "/call",
        "callrecording",
        "call_rec",
        "call recordings",
        "voice recorder",
        "voicerecorder",
        "soundrecorder",
        "sound_recorder",
        "audiorecorder",
        "recordings",
        "voicenotes",
        "voice notes",
        "/ringtones",
        "/notifications",
        "/alarms",
        "telegram audio",
        "telegram/telegram audio",
        "miui/sound_recorder",
        "system/media/audio",
        "screenrecord",
        // AI Voice Generators & TTS
        "elevenlabs",
        "eleven_labs",
        "eleven labs",
        "11labs",
        "text-to-speech",
        "text_to_speech",
        "/tts",
        "tts_audio",
        "voiceover",
        "voice-over",
        "voice_over",
        "narration",
        "narrator",
        "murf",
        "playht",
        "speechify",
        "wellsaid",
        "naturalreaders",
        "voicemaker",
        "openai_tts",
        // YouTube Audio Library, Stock SFX & Video Editors
        "youtube audio library",
        "yt audio library",
        "youtube_audio",
        "youtubelibrary",
        "yt_library",
        "audio library",
        "royalty free",
        "royalty-free",
        "sound effect",
        "sound_effect",
        "/sfx",
        "capcut",
        "inshot",
        "kinemaster",
        "powerdirector",
        "filmora",
        "alight motion",
        "vn video",
    )

    private val blockedMetadataKeywords = listOf(
        "elevenlabs",
        "eleven labs",
        "11labs",
        "youtube audio library",
        "yt audio library",
        "audio library",
        "youtube library",
        "text to speech",
        "text-to-speech",
        "voiceover",
        "voice-over",
        "voice note",
        "call recording",
        "sound effect",
        "royalty free",
        "no copyright sound",
        "speechify",
        "murf.ai",
        "play.ht",
    )

    private val voiceFilenameRegex = Regex(
        pattern = """^(ptt[-_]|aud[-_]\d+.*wa|call[_@-]|recording[_ -]|voice[_ -]|vn[-_]|record\d+|elevenlabs|eleven_labs|11labs|tts[_-]|speech[_-]|narration[_-]|yt[_-]?audio|audio[_-]\d{8,}|vid[_-]\d+)""",
        option = RegexOption.IGNORE_CASE,
    )

    private val genericNonMusicDirs = setOf(
        "download", "downloads", "documents", "dcim", "movies", "pictures", "temp", "tmp", "cache"
    )

    private val voiceMimeTypes = setOf(
        "audio/amr",
        "audio/amr-wb",
        "audio/3gpp",
        "audio/3gpp2",
        "audio/qcelp",
    )

    private val allowedExtensions = setOf("mp3", "flac", "m4a", "wav", "ogg", "aac", "alac", "opus")

    suspend fun scanDeviceLibrary(smartFilterEnabled: Boolean): ScanResult = withContext(Dispatchers.IO) {
        val rules = folderRuleDao.getFolderRulesOnce().associateBy { it.folderPath }
        val excludedTrackIds = folderRuleDao.getExcludedTrackIdsOnce().toSet()
        val songs = mutableListOf<Song>()
        val folderBuckets = linkedMapOf<String, MutableList<Pair<Song, Boolean>>>()
        var totalScanned = 0
        var filteredOut = 0

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATA)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.IS_MUSIC)
            add(MediaStore.Audio.Media.IS_RINGTONE)
            add(MediaStore.Audio.Media.IS_ALARM)
            add(MediaStore.Audio.Media.IS_NOTIFICATION)
            add(MediaStore.Audio.Media.IS_PODCAST)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.IS_AUDIOBOOK)
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.BITRATE)
                add(MediaStore.Audio.Media.IS_RECORDING)
            }
        }.toTypedArray()

        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val isMusicCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_MUSIC)
                val isRingtoneCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_RINGTONE)
                val isAlarmCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_ALARM)
                val isNotificationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_NOTIFICATION)
                val isPodcastCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.IS_PODCAST)
                val isAudiobookCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.IS_AUDIOBOOK)
                } else -1
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else -1
                val isRecordingCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.IS_RECORDING)
                } else -1

                while (cursor.moveToNext()) {
                    totalScanned++
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track"
                    val rawArtist = cursor.getString(artistCol)
                    val hasKnownArtist = !rawArtist.isNullOrBlank() && rawArtist != "<unknown>"
                    val artist = if (!hasKnownArtist) "Unknown Artist" else rawArtist!!
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Single" else rawAlbum
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol)
                    val dateAdded = cursor.getLong(dateAddedCol)
                    val filePath = cursor.getString(dataCol) ?: ""
                    val mimeType = cursor.getString(mimeCol) ?: ""
                    val sizeBytes = cursor.getLong(sizeCol)
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) ?: "" else ""
                    val bitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0

                    val file = if (filePath.isNotBlank()) File(filePath) else null
                    val ext = file?.extension?.lowercase().orEmpty()
                    val isSupportedExt = ext.isEmpty() || ext in allowedExtensions || mimeType.startsWith("audio/")
                    if (!isSupportedExt || sizeBytes <= 0L) {
                        filteredOut++
                        continue
                    }

                    val folderPath = file?.parent?.takeIf { it.isNotBlank() }
                        ?: relPath.trimEnd('/').ifBlank { "Internal Storage" }
                    val folderName = File(folderPath).name.ifBlank { folderPath }

                    val isMusic = cursor.getInt(isMusicCol) != 0
                    val isRingtone = cursor.getInt(isRingtoneCol) != 0
                    val isAlarm = cursor.getInt(isAlarmCol) != 0
                    val isNotification = cursor.getInt(isNotificationCol) != 0
                    val isPodcast = cursor.getInt(isPodcastCol) != 0
                    val isAudiobook = isAudiobookCol >= 0 && cursor.getInt(isAudiobookCol) != 0
                    val isRecording = isRecordingCol >= 0 && cursor.getInt(isRecordingCol) != 0

                    val lowerPath = "$filePath $relPath".lowercase()
                    val fileName = file?.nameWithoutExtension ?: title
                    val combinedMeta = "${title.lowercase()} ${artist.lowercase()} ${album.lowercase()} ${fileName.lowercase()}"

                    val isVoiceCodec = mimeType.lowercase() in voiceMimeTypes
                    val isExcludedFolder = excludedPathSegments.any { lowerPath.contains(it) }
                    val isVoiceFilename = voiceFilenameRegex.containsMatchIn(fileName)
                    val isBlockedKeyword = blockedMetadataKeywords.any { combinedMeta.contains(it) }
                    val isSystemTone = isRingtone || isAlarm || isNotification || isPodcast || isAudiobook || isRecording

                    // Untagged raw audio sitting in generic Download/Documents folders (typical of ElevenLabs,
                    // TTS generators, WhatsApp forwards, and screen/voice clips) is excluded unless it has
                    // song metadata ("Artist" tag or "Artist - Title" filename).
                    val isInGenericDir = folderName.lowercase() in genericNonMusicDirs
                    val hasArtistTitlePattern = fileName.contains(" - ") || title.contains(" - ")
                    val isUntaggedNonMusicClip = !hasKnownArtist && isInGenericDir && !hasArtistTitlePattern

                    val autoExcluded = isSystemTone ||
                        isVoiceCodec ||
                        isExcludedFolder ||
                        isVoiceFilename ||
                        isBlockedKeyword ||
                        isUntaggedNonMusicClip ||
                        !isMusic

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId,
                    )

                    val song = Song(
                        id = id,
                        contentUri = contentUri,
                        albumArtUri = albumArtUri,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        durationMs = durationMs,
                        dateAddedSec = dateAdded,
                        filePath = filePath,
                        folderPath = folderPath,
                        folderName = folderName,
                        mimeType = mimeType,
                        bitrate = bitrate,
                        sizeBytes = sizeBytes,
                    )

                    folderBuckets.getOrPut(folderPath) { mutableListOf() }.add(song to autoExcluded)

                    val isManuallyHiddenTrack = id in excludedTrackIds
                    val rule = rules[folderPath]?.mode
                    val shouldInclude = if (isManuallyHiddenTrack) {
                        false
                    } else when (rule) {
                        FolderRuleMode.INCLUDED.name -> !isVoiceCodec && !isBlockedKeyword
                        FolderRuleMode.EXCLUDED.name -> false
                        else -> if (smartFilterEnabled) !autoExcluded else true
                    }

                    if (shouldInclude) {
                        songs.add(song)
                    } else {
                        filteredOut++
                    }
                }
            }
        }

        val folders = folderBuckets.map { (path, entries) ->
            val name = File(path).name.ifBlank { path }
            val anyAutoExcluded = entries.all { it.second }
            val rule = rules[path]?.let {
                runCatching { FolderRuleMode.valueOf(it.mode) }.getOrNull()
            }
            DiscoveredFolder(
                folderPath = path,
                folderName = name,
                trackCount = entries.size,
                isAutoExcludedBySmartFilter = anyAutoExcluded,
                userRule = rule,
            )
        }.sortedWith(compareBy<DiscoveredFolder> { it.isAutoExcludedBySmartFilter }.thenByDescending { it.trackCount })

        ScanResult(
            songs = songs,
            discoveredFolders = folders,
            totalScannedCount = totalScanned,
            filteredOutCount = filteredOut,
        )
    }

    suspend fun setFolderRule(folderPath: String, folderName: String, mode: FolderRuleMode?) {
        if (mode == null) {
            folderRuleDao.deleteRule(folderPath)
        } else {
            folderRuleDao.upsertRule(
                FolderRuleEntity(
                    folderPath = folderPath,
                    folderName = folderName,
                    mode = mode.name,
                )
            )
        }
    }

    suspend fun hideTrack(song: Song) {
        folderRuleDao.excludeTrack(ExcludedTrackEntity(songId = song.id, title = song.title))
    }

    suspend fun restoreAllHiddenTracks() {
        folderRuleDao.clearExcludedTracks()
    }
}
