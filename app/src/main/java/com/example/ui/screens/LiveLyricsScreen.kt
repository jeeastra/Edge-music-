package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PlaybackProgressState
import com.example.audio.PlaybackUiState
import com.example.model.LrcParser
import com.example.model.TrackLyrics
import com.example.ui.components.AlbumArtwork
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun LiveLyricsScreen(
    playbackState: PlaybackUiState,
    playbackProgress: PlaybackProgressState,
    lyrics: TrackLyrics,
    isFetching: Boolean,
    onBack: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onRefreshLyrics: () -> Unit,
) {
    val song = playbackState.currentSong
    val listState = rememberLazyListState()

    val activeIndex = remember(lyrics.syncedLines, playbackProgress.positionMs) {
        LrcParser.activeLineIndex(lyrics.syncedLines, playbackProgress.positionMs)
    }

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && lyrics.syncedLines.isNotEmpty()) {
            val target = (activeIndex - 2).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground)
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("lyrics_back_button"),
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close lyrics", tint = TextPrimary)
            }
            Text(
                text = "Live Lyrics",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            IconButton(
                onClick = onRefreshLyrics,
                modifier = Modifier.testTag("lyrics_refresh_button"),
            ) {
                if (isFetching) {
                    CircularProgressIndicator(
                        color = AmberPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = "Sync lyrics", tint = TextSecondary)
                }
            }
        }

        // Compact Track Header
        if (song != null) {
            Surface(
                color = SurfaceCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtwork(
                        uri = song.albumArtUri,
                        contentDescription = song.title,
                        modifier = Modifier.size(46.dp),
                        cornerRadius = 10.dp,
                        fallbackTitle = song.title,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = AmberPrimary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Lyrics Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                song == null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Filled.Lyrics, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Play a song to view live synced lyrics", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                    }
                }

                lyrics.isTimeSynced -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(lyrics.syncedLines) { index, line ->
                            val isActive = index == activeIndex
                            val color by animateColorAsState(
                                targetValue = when {
                                    isActive -> TextPrimary
                                    index < activeIndex -> TextTertiary
                                    else -> TextSecondary
                                },
                                label = "lyric_color",
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (isActive) 1.0f else 0.94f,
                                animationSpec = spring(),
                                label = "lyric_scale",
                            )
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = (22f * scale).sp,
                                    lineHeight = 30.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    shadow = if (isActive) {
                                        Shadow(
                                            color = AmberGlow.copy(alpha = 0.55f),
                                            offset = Offset.Zero,
                                            blurRadius = 22f,
                                        )
                                    } else null,
                                ),
                                color = color,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSeekTo(line.timestampMs) }
                                    .padding(vertical = 4.dp),
                            )
                        }
                    }
                }

                !lyrics.plainText.isNullOrBlank() -> {
                    val plainLines = remember(lyrics.plainText) {
                        lyrics.plainText.lines().filter { it.isNotBlank() }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        itemsIndexed(plainLines) { _, line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary.copy(alpha = 0.9f),
                            )
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(Icons.Filled.Lyrics, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (lyrics.isInstrumental) "Instrumental Track" else "No cached lyrics yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Edge music checks local .lrc files and embedded tags first, then automatically fetches from LRCLIB when online.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onRefreshLyrics,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color.White),
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fetch from LRCLIB")
                        }
                    }
                }
            }
        }

        // Bottom Audio Waveform Visualizer + Sync Indicator
        WaveformVisualizer(
            bars = playbackProgress.waveformBars,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp, top = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Sync,
                contentDescription = null,
                tint = AmberPrimary,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = lyrics.source.badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun WaveformVisualizer(
    bars: List<Float>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (bars.isEmpty()) return@Canvas
        val barCount = bars.size
        val gap = size.width * 0.015f
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        val centerY = size.height / 2f

        bars.forEachIndexed { index, amp ->
            val x = index * (barWidth + gap)
            val barHeight = (amp * size.height * 0.88f).coerceAtLeast(4f)
            val topY = centerY - barHeight / 2f
            val brush = Brush.verticalGradient(
                colors = listOf(AmberGlow, AmberPrimary, AmberCopper),
                startY = topY,
                endY = topY + barHeight,
            )
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, topY),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
