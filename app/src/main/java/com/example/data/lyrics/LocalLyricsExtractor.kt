package com.example.data.lyrics

import android.content.Context
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

data class LocalLyricsResult(
    val content: String,
    val isSidecarLrc: Boolean,
)

class LocalLyricsExtractor(private val context: Context) {

    suspend fun extract(song: Song): LocalLyricsResult? = withContext(Dispatchers.IO) {
        findSidecarLrc(song)?.let { return@withContext LocalLyricsResult(it, isSidecarLrc = true) }
        extractEmbeddedTags(song)?.let { return@withContext LocalLyricsResult(it, isSidecarLrc = false) }
        null
    }

    private fun findSidecarLrc(song: Song): String? {
        if (song.filePath.isBlank()) return null
        val audioFile = File(song.filePath)
        val parent = audioFile.parentFile ?: return null
        val candidates = listOf(
            File(parent, "${audioFile.nameWithoutExtension}.lrc"),
            File("${song.filePath}.lrc"),
        )
        for (lrcFile in candidates) {
            runCatching {
                if (lrcFile.exists() && lrcFile.canRead() && lrcFile.length() in 1..512_000L) {
                    return lrcFile.readText(Charsets.UTF_8)
                }
            }
        }
        return null
    }

    private fun extractEmbeddedTags(song: Song): String? {
        return runCatching {
            context.contentResolver.openInputStream(song.contentUri)?.use { stream ->
                val header = ByteArray(4)
                if (stream.read(header) < 4) return@use null
                when {
                    header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte() ->
                        parseId3v2Lyrics(header[3].toInt() and 0xFF, stream)
                    header[0] == 'f'.code.toByte() && header[1] == 'L'.code.toByte() &&
                        header[2] == 'a'.code.toByte() && header[3] == 'C'.code.toByte() ->
                        parseFlacVorbisLyrics(stream)
                    else -> null
                }
            }
        }.getOrNull()
    }

    private fun parseId3v2Lyrics(majorVersion: Int, stream: InputStream): String? {
        val restHeader = ByteArray(6)
        if (stream.read(restHeader) < 6) return null
        val tagSize = ((restHeader[2].toInt() and 0x7F) shl 21) or
            ((restHeader[3].toInt() and 0x7F) shl 14) or
            ((restHeader[4].toInt() and 0x7F) shl 7) or
            (restHeader[5].toInt() and 0x7F)
        if (tagSize <= 0 || tagSize > 2_000_000) return null

        val tagBytes = ByteArray(tagSize)
        var readTotal = 0
        while (readTotal < tagSize) {
            val read = stream.read(tagBytes, readTotal, tagSize - readTotal)
            if (read <= 0) break
            readTotal += read
        }

        var offset = 0
        val flags = restHeader[1].toInt() and 0xFF
        if ((flags and 0x40) != 0 && readTotal > 4) {
            val extSize = ((tagBytes[0].toInt() and 0xFF) shl 24) or
                ((tagBytes[1].toInt() and 0xFF) shl 16) or
                ((tagBytes[2].toInt() and 0xFF) shl 8) or
                (tagBytes[3].toInt() and 0xFF)
            offset += extSize.coerceAtLeast(0)
        }

        while (offset + 10 <= readTotal) {
            val frameId = String(tagBytes, offset, 4, StandardCharsets.ISO_8859_1)
            if (frameId.all { it == '\u0000' }) break
            val frameSize = if (majorVersion >= 4) {
                ((tagBytes[offset + 4].toInt() and 0x7F) shl 21) or
                    ((tagBytes[offset + 5].toInt() and 0x7F) shl 14) or
                    ((tagBytes[offset + 6].toInt() and 0x7F) shl 7) or
                    (tagBytes[offset + 7].toInt() and 0x7F)
            } else {
                ((tagBytes[offset + 4].toInt() and 0xFF) shl 24) or
                    ((tagBytes[offset + 5].toInt() and 0xFF) shl 16) or
                    ((tagBytes[offset + 6].toInt() and 0xFF) shl 8) or
                    (tagBytes[offset + 7].toInt() and 0xFF)
            }
            offset += 10
            if (frameSize <= 0 || offset + frameSize > readTotal) break

            if (frameId == "USLT") {
                val decoded = decodeUsltFrame(tagBytes, offset, frameSize)
                if (!decoded.isNullOrBlank()) return decoded
            }
            offset += frameSize
        }
        return null
    }

    private fun decodeUsltFrame(data: ByteArray, start: Int, size: Int): String? {
        if (size < 5) return null
        val encodingByte = data[start].toInt() and 0xFF
        val charset: Charset = when (encodingByte) {
            1 -> Charsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> StandardCharsets.ISO_8859_1
        }
        // Skip encoding(1) + language(3)
        var cursor = start + 4
        val end = start + size
        val isTwoByte = encodingByte == 1 || encodingByte == 2
        while (cursor < end) {
            if (isTwoByte && cursor + 1 < end) {
                if (data[cursor].toInt() == 0 && data[cursor + 1].toInt() == 0) {
                    cursor += 2
                    break
                }
                cursor += 2
            } else {
                if (data[cursor].toInt() == 0) {
                    cursor += 1
                    break
                }
                cursor += 1
            }
        }
        if (cursor >= end) return null
        return String(data, cursor, end - cursor, charset).trim().takeIf { it.isNotBlank() }
    }

    private fun parseFlacVorbisLyrics(stream: InputStream): String? {
        var isLastBlock = false
        while (!isLastBlock) {
            val blockHeader = ByteArray(4)
            if (stream.read(blockHeader) < 4) return null
            val first = blockHeader[0].toInt() and 0xFF
            isLastBlock = (first and 0x80) != 0
            val blockType = first and 0x7F
            val length = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                (blockHeader[3].toInt() and 0xFF)
            if (length <= 0 || length > 2_000_000) return null

            if (blockType == 4) { // VORBIS_COMMENT
                val blockData = ByteArray(length)
                var readTotal = 0
                while (readTotal < length) {
                    val r = stream.read(blockData, readTotal, length - readTotal)
                    if (r <= 0) break
                    readTotal += r
                }
                return extractVorbisLyricsField(blockData, readTotal)
            } else {
                var skipped = 0L
                while (skipped < length) {
                    val s = stream.skip(length - skipped)
                    if (s <= 0) break
                    skipped += s
                }
            }
        }
        return null
    }

    private fun extractVorbisLyricsField(data: ByteArray, size: Int): String? {
        if (size < 8) return null
        fun readLeInt(pos: Int): Int =
            (data[pos].toInt() and 0xFF) or
                ((data[pos + 1].toInt() and 0xFF) shl 8) or
                ((data[pos + 2].toInt() and 0xFF) shl 16) or
                ((data[pos + 3].toInt() and 0xFF) shl 24)

        var pos = 0
        val vendorLen = readLeInt(pos)
        pos += 4 + vendorLen
        if (pos + 4 > size) return null
        val commentCount = readLeInt(pos)
        pos += 4
        for (i in 0 until commentCount.coerceAtMost(256)) {
            if (pos + 4 > size) break
            val commentLen = readLeInt(pos)
            pos += 4
            if (commentLen <= 0 || pos + commentLen > size) break
            val comment = String(data, pos, commentLen, Charsets.UTF_8)
            pos += commentLen
            val eqIdx = comment.indexOf('=')
            if (eqIdx > 0) {
                val key = comment.substring(0, eqIdx).uppercase()
                if (key == "LYRICS" || key == "UNSYNCEDLYRICS" || key == "SYNCEDLYRICS") {
                    val value = comment.substring(eqIdx + 1).trim()
                    if (value.isNotBlank()) return value
                }
            }
        }
        return null
    }
}
