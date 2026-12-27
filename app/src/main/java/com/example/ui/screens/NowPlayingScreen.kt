package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.audio.PlaybackProgressState
import com.example.audio.PlaybackUiState
import com.example.model.AudioSettingsState
import com.example.model.Song
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    playbackProgress: PlaybackProgressState,
    audioSettings: AudioSettingsState,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onAddToPlaylistRequest: (Song) -> Unit,
) {
    val song = playbackState.currentSong
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }

    val durationMs = playbackProgress.durationMs.coerceAtLeast(1L)
    val displayedPositionMs = if (isDraggingSlider) dragPositionMs.toLong() else playbackProgress.positionMs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("now_playing_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text(
                text = "Now Playing",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            if (song != null) {
                IconButton(
                    onClick = { onToggleFavorite(song.id) },
                    modifier = Modifier.testTag("now_playing_favorite_button"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) AmberPrimary else TextSecondary,
                    )
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (song == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(vertical = 80.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Pick a song from Home or Library to begin listening",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            return@Column
        }

        // Large centered Album Art with Blue-Green Ambient Glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 310.dp)
                .aspectRatio(1f)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                AmberPrimary.copy(alpha = 0.34f),
                                AmberCopper.copy(alpha = 0.20f),
                                Color.Transparent,
                            ),
                            radius = size.maxDimension * 0.72f,
                        ),
                        radius = size.maxDimension * 0.72f,
                    )
                }
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            AlbumArtwork(
                uri = song.albumArtUri,
                contentDescription = "${song.title} album art",
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 24.dp,
                fallbackTitle = song.title,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Song Title & Artist
        Text(
            text = song.title,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Seekbar + Timestamps
        Slider(
            value = displayedPositionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
            onValueChange = {
                isDraggingSlider = true
                dragPositionMs = it
            },
            onValueChangeFinished = {
                onSeekTo(dragPositionMs.toLong())
                isDraggingSlider = false
            },
            valueRange = 0f..durationMs.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = AmberPrimary,
                activeTrackColor = AmberPrimary,
                inactiveTrackColor = BorderSubtle,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("now_playing_seekbar"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration(displayedPositionMs),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Text(
                text = formatDuration(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Primary Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("now_playing_shuffle_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (playbackState.shuffleEnabled) AmberPrimary else TextSecondary,
                )
            }

            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("now_playing_prev_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = "Previous",
                    tint = TextPrimary,
                    modifier = Modifier.size(34.dp),
                )
            }

            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("now_playing_play_pause_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(AmberPrimary, AmberCopper),
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("now_playing_next_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "Next",
                    tint = TextPrimary,
                    modifier = Modifier.size(34.dp),
                )
            }

            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("now_playing_repeat_button"),
            ) {
                Icon(
                    imageVector = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                        Icons.Filled.RepeatOne
                    } else {
                        Icons.Filled.Repeat
                    },
                    contentDescription = "Repeat",
                    tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) AmberPrimary else TextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Quality Badge + Quick Actions Row
        Surface(
            color = SurfaceCard,
            shape = RoundedCornerShape(50),
        ) {
            Row(
                modifier = Modifier
                    .border(1.dp, BorderSubtle, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.HighQuality,
                    contentDescription = null,
                    tint = AmberCopper,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${song.qualityBadge.label} · ${audioSettings.qualityMode.specLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Quick Toggles for Live Lyrics, Sound Quality & 8D, Sleep Timer, Speed, Playlist
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickActionButton(
                icon = Icons.Filled.Lyrics,
                label = "Live Lyrics",
                highlighted = false,
                onClick = onOpenLyrics,
                modifier = Modifier
                    .weight(1f)
                    .testTag("now_playing_lyrics_button"),
            )
            QuickActionButton(
                icon = Icons.Filled.GraphicEq,
                label = if (audioSettings.eightDEnabled) "8D · EQ On" else "Sound & 8D",
                highlighted = audioSettings.eightDEnabled || audioSettings.eqEnabled,
                onClick = onOpenSoundSettings,
                modifier = Modifier
                    .weight(1f)
                    .testTag("now_playing_sound_button"),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickActionButton(
                icon = Icons.Filled.Bedtime,
                label = playbackState.sleepTimerRemainingMs?.let { formatDuration(it) } ?: "Sleep Timer",
                highlighted = playbackState.sleepTimerRemainingMs != null,
                onClick = { showSleepSheet = true },
                modifier = Modifier.weight(1f),
            )
            QuickActionButton(
                icon = Icons.Filled.Speed,
                label = String.format("%.2gx Speed", audioSettings.playbackSpeed),
                highlighted = audioSettings.playbackSpeed != 1.0f,
                onClick = { showSpeedSheet = true },
                modifier = Modifier.weight(1f),
            )
            QuickActionButton(
                icon = Icons.Filled.PlaylistAdd,
                label = "Playlist",
                highlighted = false,
                onClick = { onAddToPlaylistRequest(song) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            containerColor = SurfaceCard,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Sleep Timer (5s Smooth Fade-Out)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes").forEach { (mins, label) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onStartSleepTimer(mins)
                                showSleepSheet = false
                            },
                        color = SurfaceElevated,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            containerColor = SurfaceCard,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Playback Speed", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    val selected = audioSettings.playbackSpeed == speed
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSetPlaybackSpeed(speed)
                                showSpeedSheet = false
                            },
                        color = if (selected) AmberPrimary else SurfaceElevated,
                    ) {
                        Text(
                            text = "${speed}x",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) Color.White else TextPrimary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (highlighted) AmberPrimary.copy(alpha = 0.14f) else SurfaceCard,
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier
                .border(
                    1.dp,
                    if (highlighted) AmberPrimary.copy(alpha = 0.5f) else BorderSubtle,
                    RoundedCornerShape(14.dp),
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) AmberPrimary else TextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) AmberPrimary else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
