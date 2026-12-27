package com.example.model

import android.net.Uri

enum class AudioQualityBadge(val label: String, val detail: String) {
    HI_RES_LOSSLESS("Hi-Res Lossless", "24-bit / 192kHz"),
    LOSSLESS("Lossless", "16-bit / 44.1kHz"),
    HIGH_RES_MP3("High Quality", "320 kbps"),
    STANDARD("Standard", "Compressed Audio"),
}

enum class SortOption(val label: String) {
    TITLE("Name"),
    DATE_ADDED("Date Added"),
    ARTIST("Artist"),
}

enum class HomeFilterChip(val label: String) {
    ALL("All"),
    RECENTLY_PLAYED("Recently Played"),
    HIGH_RES_FLAC("High-Res FLAC"),
}

data class Song(
    val id: Long,
    val contentUri: Uri,
    val albumArtUri: Uri?,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val dateAddedSec: Long,
    val filePath: String,
    val folderPath: String,
    val folderName: String,
    val mimeType: String,
    val bitrate: Int,
    val sizeBytes: Long,
) {
    val isLosslessFormat: Boolean
        get() {
            val lower = filePath.lowercase()
            val mime = mimeType.lowercase()
            return mime.contains("flac") ||
                mime.contains("wav") ||
                mime.contains("alac") ||
                lower.endsWith(".flac") ||
                lower.endsWith(".wav") ||
                lower.endsWith(".alac")
        }

    val qualityBadge: AudioQualityBadge
        get() = when {
            isLosslessFormat && (bitrate > 1_200_000 || sizeBytes > 30_000_000L) ->
                AudioQualityBadge.HI_RES_LOSSLESS
            isLosslessFormat -> AudioQualityBadge.LOSSLESS
            bitrate >= 256_000 -> AudioQualityBadge.HIGH_RES_MP3
            else -> AudioQualityBadge.STANDARD
        }

    val normalizedLyricsKey: String
        get() = "${artist.trim().lowercase()}::${title.trim().lowercase()}"
}

data class DiscoveredFolder(
    val folderPath: String,
    val folderName: String,
    val trackCount: Int,
    val isAutoExcludedBySmartFilter: Boolean,
    val userRule: FolderRuleMode?,
)

enum class FolderRuleMode {
    INCLUDED,
    EXCLUDED,
}

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackCount: Int,
    val coverArtUri: Uri?,
)
