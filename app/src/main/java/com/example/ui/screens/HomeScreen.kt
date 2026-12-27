package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.model.AudioSettingsState
import com.example.model.HomeFilterChip
import com.example.model.Song
import com.example.ui.LibraryScanUiState
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.SongRowItem
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.util.Calendar

@Composable
fun HomeScreen(
    libraryState: LibraryScanUiState,
    filteredSongs: List<Song>,
    recentSongs: List<Song>,
    favoriteIds: Set<Long>,
    selectedChip: HomeFilterChip,
    audioSettings: AudioSettingsState,
    playbackState: PlaybackUiState,
    syncedLyricsCount: Int,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onSelectChip: (HomeFilterChip) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenLibrary: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddToPlaylistRequest: (Song) -> Unit,
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    val hiResSongs = remember(libraryState.songs) {
        libraryState.songs.filter { it.isLosslessFormat }
    }
    val topArtists = remember(libraryState.songs) {
        libraryState.songs
            .groupBy { it.artist }
            .entries
            .sortedByDescending { it.value.size }
            .take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Greeting + quick audio DSP shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Edge music · ${libraryState.songs.size} tracks ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSoundSettings,
                        modifier = Modifier.testTag("home_sound_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "Sound Quality & 8D Audio",
                            tint = if (audioSettings.eightDEnabled || audioSettings.eqEnabled) AmberPrimary else TextSecondary,
                        )
                    }
                    if (libraryState.hasPermission) {
                        IconButton(
                            onClick = onRescan,
                            modifier = Modifier.testTag("home_rescan_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Rescan library",
                                tint = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Quick Search Bar
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenSearch)
                    .testTag("home_search_bar"),
                color = SurfaceCard,
                shape = RoundedCornerShape(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Search songs, artists, albums...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextTertiary,
                    )
                }
            }
        }

        // Smart Music-Only Filter Pill
        item {
            val isActive = audioSettings.smartMusicFilterEnabled
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSettings)
                    .testTag("home_smart_filter_pill"),
                color = if (isActive) AmberPrimary.copy(alpha = 0.08f) else SurfaceCard,
                shape = RoundedCornerShape(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isActive) AmberPrimary.copy(alpha = 0.5f) else BorderSubtle,
                            shape = RoundedCornerShape(18.dp),
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) AmberPrimary.copy(alpha = 0.16f) else SurfaceElevated
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FilterAlt,
                            contentDescription = null,
                            tint = if (isActive) AmberPrimary else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isActive) "FILTER ACTIVE: MUSIC ONLY" else "FILTER PAUSED: ALL AUDIO",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isActive) AmberPrimary else TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isActive) {
                                "Recordings & voice notes hidden (${libraryState.filteredOutCount} excluded)"
                            } else {
                                "Tap to enable non-duration music filtering"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Manage folders",
                        tint = TextSecondary,
                    )
                }
            }
        }

        if (!libraryState.hasPermission) {
            item {
                PermissionCard(onGrantClick = onRequestPermission)
            }
        } else {
            // Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(HomeFilterChip.entries) { chip ->
                        val selected = chip == selectedChip
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectChip(chip) }
                                .testTag("home_chip_${chip.name}"),
                            color = if (selected) AmberPrimary else SurfaceCard,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else TextSecondary,
                                modifier = Modifier
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) AmberPrimary else BorderSubtle,
                                        shape = RoundedCornerShape(50),
                                    )
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            // Smart Collections & Mixes Row
            if (libraryState.songs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Mixes & Smart Collections",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Library",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenLibrary)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            MixFeatureCard(
                                title = "Recently Played",
                                subtitle = "${recentSongs.size.coerceAtLeast(1)} recent tracks",
                                badge = "HISTORY",
                                artUri = recentSongs.firstOrNull()?.albumArtUri
                                    ?: libraryState.songs.firstOrNull()?.albumArtUri,
                                onClick = {
                                    val target = recentSongs.ifEmpty { libraryState.songs }
                                    target.firstOrNull()?.let { onPlaySong(it, target) }
                                },
                            )
                        }
                        item {
                            MixFeatureCard(
                                title = "Hi-Res & FLAC",
                                subtitle = "${hiResSongs.size} lossless tracks",
                                badge = "LOSSLESS",
                                artUri = hiResSongs.firstOrNull()?.albumArtUri
                                    ?: libraryState.songs.lastOrNull()?.albumArtUri,
                                onClick = {
                                    onSelectChip(HomeFilterChip.HIGH_RES_FLAC)
                                    hiResSongs.firstOrNull()?.let { onPlaySong(it, hiResSongs) }
                                },
                            )
                        }
                        item {
                            val favList = libraryState.songs.filter { it.id in favoriteIds }
                            MixFeatureCard(
                                title = "Liked Songs",
                                subtitle = "${favList.size} favorites",
                                badge = "FAVORITES",
                                artUri = favList.firstOrNull()?.albumArtUri,
                                onClick = {
                                    if (favList.isNotEmpty()) {
                                        onPlaySong(favList.first(), favList)
                                    } else {
                                        onOpenLibrary()
                                    }
                                },
                            )
                        }
                        if (topArtists.isNotEmpty()) {
                            val (artistName, artistSongs) = topArtists.first()
                            item {
                                MixFeatureCard(
                                    title = artistName,
                                    subtitle = "${artistSongs.size} tracks",
                                    badge = "TOP ARTIST",
                                    artUri = artistSongs.firstOrNull()?.albumArtUri,
                                    onClick = { onPlaySong(artistSongs.first(), artistSongs) },
                                )
                            }
                        }
                    }
                }
            }

            // Quick-Play Songs header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (selectedChip) {
                            HomeFilterChip.ALL -> "Quick-Play Songs"
                            HomeFilterChip.RECENTLY_PLAYED -> "Recently Played"
                            HomeFilterChip.HIGH_RES_FLAC -> "Lossless & Hi-Res"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Lyrics,
                            contentDescription = null,
                            tint = AmberCopper,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "$syncedLyricsCount synced",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            if (libraryState.isScanning) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = AmberPrimary)
                    }
                }
            } else if (filteredSongs.isEmpty()) {
                item {
                    EmptyMusicStateCard(
                        selectedChip = selectedChip,
                        filteredOutCount = libraryState.filteredOutCount,
                        onRescan = onRescan,
                        onOpenSettings = onOpenSettings,
                        onResetChip = { onSelectChip(HomeFilterChip.ALL) },
                    )
                }
            } else {
                items(filteredSongs, key = { it.id }) { song ->
                    SongRowItem(
                        song = song,
                        isCurrent = playbackState.currentSong?.id == song.id,
                        isPlaying = playbackState.isPlaying && playbackState.currentSong?.id == song.id,
                        isFavorite = song.id in favoriteIds,
                        onClick = { onPlaySong(song, filteredSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onAddToPlaylist = { onAddToPlaylistRequest(song) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MixFeatureCard(
    title: String,
    subtitle: String,
    badge: String,
    artUri: android.net.Uri?,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = SurfaceCard,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                .padding(10.dp),
        ) {
            Box(modifier = Modifier.size(132.dp)) {
                AlbumArtwork(
                    uri = artUri,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 14.dp,
                    fallbackTitle = title,
                )
                Surface(
                    color = MatteBackground.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberCopper,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PermissionCard(onGrantClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceCard,
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, AmberPrimary.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AmberPrimary.copy(alpha = 0.14f),
                            AmberCopper.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                    )
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AmberPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.AudioFile,
                    contentDescription = null,
                    tint = AmberPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Allow Local Audio Access",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Edge music scans MP3, FLAC, M4A, WAV, and OGG files directly on your device while excluding WhatsApp voice notes, call recordings, and ringtones.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("grant_audio_permission_button"),
            ) {
                Text("Scan My Music", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun EmptyMusicStateCard(
    selectedChip: HomeFilterChip,
    filteredOutCount: Int,
    onRescan: () -> Unit,
    onOpenSettings: () -> Unit,
    onResetChip: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceCard,
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = AmberPrimary,
                modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (selectedChip != HomeFilterChip.ALL) "No tracks match this filter" else "No music tracks detected yet",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (filteredOutCount > 0) {
                    "$filteredOutCount non-music or excluded audio items were filtered out. You can review folder rules in Settings."
                } else {
                    "Add MP3, FLAC, M4A, WAV, or OGG files to your device Music folder and tap Rescan."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedChip != HomeFilterChip.ALL) {
                    Button(
                        onClick = onResetChip,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color.White),
                    ) {
                        Text("Show All")
                    }
                } else {
                    Button(
                        onClick = onRescan,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color.White),
                    ) {
                        Text("Rescan")
                    }
                }
                OutlinedButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Folders")
                }
            }
        }
    }
}
