package com.example.model

enum class LyricsSource(val badgeText: String) {
    LOCAL_LRC("TIME-SYNCED · LOCAL LRC"),
    EMBEDDED("EMBEDDED TAGS"),
    LRCLIB("TIME-SYNCED · LRCLIB"),
    LRCLIB_PLAIN("PLAIN LYRICS · LRCLIB"),
    NONE("NO LYRICS FOUND"),
}

data class LyricLine(
    val timestampMs: Long,
    val text: String,
)

data class TrackLyrics(
    val trackKey: String,
    val syncedLines: List<LyricLine>,
    val plainText: String?,
    val source: LyricsSource,
    val isInstrumental: Boolean = false,
) {
    val isTimeSynced: Boolean get() = syncedLines.isNotEmpty()
}

object LrcParser {
    private val timeTagRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val offsetRegex = Regex("""\[offset:([+-]?\d+)]""", RegexOption.IGNORE_CASE)

    fun parse(rawLrc: String?): List<LyricLine> {
        if (rawLrc.isNullOrBlank()) return emptyList()
        var offsetMs = 0L
        val entries = mutableListOf<LyricLine>()

        rawLrc.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEach

            val offsetMatch = offsetRegex.find(trimmed)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                return@forEach
            }

            val matches = timeTagRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) return@forEach

            val lyricText = timeTagRegex.replace(trimmed, "").trim()
            if (lyricText.isEmpty()) return@forEach

            matches.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fractionStr = match.groupValues[3]
                val millis = when (fractionStr.length) {
                    0 -> 0L
                    1 -> (fractionStr.toLongOrNull() ?: 0L) * 100L
                    2 -> (fractionStr.toLongOrNull() ?: 0L) * 10L
                    else -> fractionStr.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = ((minutes * 60L + seconds) * 1000L + millis - offsetMs).coerceAtLeast(0L)
                entries.add(LyricLine(timestampMs = totalMs, text = lyricText))
            }
        }
        return entries.sortedBy { it.timestampMs }
    }

    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            if (lines[i].timestampMs <= positionMs + 120L) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}
