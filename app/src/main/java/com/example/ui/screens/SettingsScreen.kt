package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.widgets.EightDAudioDspWidgetReceiver
import com.example.widgets.LiveLyricsWidgetReceiver
import com.example.widgets.NowPlayingPillWidgetReceiver
import com.example.widgets.QuickMixesWidgetReceiver
import com.example.widgets.SmartFilterSleepWidgetReceiver
import com.example.widgets.VinylHeroPlayerWidgetReceiver
import com.example.model.AudioSettingsState
import com.example.model.DiscoveredFolder
import com.example.model.FolderRuleMode
import com.example.ui.LibraryScanUiState
import com.example.ui.components.formatDuration
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    audioSettings: AudioSettingsState,
    libraryState: LibraryScanUiState,
    sleepTimerRemainingMs: Long?,
    syncedLyricsCount: Int,
    totalCachedLyricsCount: Int,
    isFetchingArtwork: Boolean,
    onToggleSmartFilter: (Boolean) -> Unit,
    onSetFolderRule: (DiscoveredFolder, FolderRuleMode?) -> Unit,
    onSyncLyricsNow: () -> Unit,
    onRefreshArtwork: () -> Unit,
    onRestoreHiddenTracks: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetCrossfadeSeconds: (Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
        }

        // Quick link to Sound Quality & 8D Audio
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSoundSettings)
                    .testTag("settings_open_dsp_button"),
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, AmberPrimary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sound Quality & 8D Audio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${audioSettings.qualityMode.label} · 10-Band EQ (${audioSettings.eqPreset.displayName})${if (audioSettings.eightDEnabled) " · 8D Active" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Text("Open", style = MaterialTheme.typography.labelLarge, color = AmberPrimary)
                }
            }
        }

        // Smart Music-Only Filter Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.FilterAlt, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Music-Only Filter", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Excludes WhatsApp audio, call recordings, ElevenLabs/AI voices, YouTube Audio Library, and system tones.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Switch(
                            checked = audioSettings.smartMusicFilterEnabled,
                            onCheckedChange = onToggleSmartFilter,
                            modifier = Modifier.testTag("settings_smart_filter_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AmberPrimary,
                            ),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "${libraryState.songs.size} music tracks shown · ${libraryState.filteredOutCount} non-music items hidden",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberPrimary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRefreshArtwork,
                            enabled = !isFetchingArtwork,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            if (isFetchingArtwork) {
                                CircularProgressIndicator(color = AmberPrimary, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Filled.ImageSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (isFetchingArtwork) "Fetching Covers..." else "Download Covers")
                        }
                        OutlinedButton(
                            onClick = onRestoreHiddenTracks,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore Hidden")
                        }
                    }
                }
            }
        }

        // Sleep Timer + Playback Speed + Crossfade
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Bedtime, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sleep Timer (Smooth Fade-Out)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = sleepTimerRemainingMs?.let { "Stopping in ${formatDuration(it)}" } ?: "Off",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (sleepTimerRemainingMs != null) AmberPrimary else TextSecondary,
                            )
                        }
                    }

                    val timerOptions = listOf(0, 15, 30, 45, 60)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(timerOptions) { mins ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onStartSleepTimer(mins) },
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = if (mins == 0) "Off" else "${mins}m",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Speed, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Playback Speed: ${String.format("%.2fx", audioSettings.playbackSpeed)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                    }
                    Slider(
                        value = audioSettings.playbackSpeed,
                        onValueChange = { onSetPlaybackSpeed((it * 20f).roundToInt() / 20f) },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberPrimary,
                            activeTrackColor = AmberPrimary,
                            inactiveTrackColor = BorderSubtle,
                        ),
                    )

                    Text(
                        text = "Crossfade Transition: ${if (audioSettings.crossfadeSeconds == 0) "Gapless (0s)" else "${audioSettings.crossfadeSeconds}s"}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                    )
                    Slider(
                        value = audioSettings.crossfadeSeconds.toFloat(),
                        onValueChange = { onSetCrossfadeSeconds(it.roundToInt()) },
                        valueRange = 0f..10f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberPrimary,
                            activeTrackColor = AmberPrimary,
                            inactiveTrackColor = BorderSubtle,
                        ),
                    )
                }
            }
        }

        // LRCLIB Background Lyrics Sync Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SurfaceCard,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(
                    modifier = Modifier
                        .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = AmberPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("LRCLIB Offline Lyrics Cache", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Auto-fetches missing time-synced .lrc lyrics on any network. $syncedLyricsCount synced ($totalCachedLyricsCount cached).",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onSyncLyricsNow,
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = AmberPrimary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Queue Background Sync")
                    }
                }
            }
        }

        // 6 Home Screen Widgets Showcase & One-Tap Pinning
        item {
            HomeWidgetsShowcaseCard()
        }

        // Manual Folder Exclusion / Inclusion List
        item {
            Text(
                text = "Folder Inclusion & Exclusion Rules",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Text(
                text = "Override smart filtering for specific folders on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        if (libraryState.discoveredFolders.isEmpty()) {
            item {
                Text(
                    text = "Scan your audio library to inspect discovered folders.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary,
                )
            }
        } else {
            items(libraryState.discoveredFolders, key = { it.folderPath }) { folder ->
                FolderRuleRow(
                    folder = folder,
                    onRuleChange = { mode -> onSetFolderRule(folder, mode) },
                )
            }
        }
    }
}

@Composable
private fun FolderRuleRow(
    folder: DiscoveredFolder,
    onRuleChange: (FolderRuleMode?) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceCard,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = if (folder.isAutoExcludedBySmartFilter && folder.userRule != FolderRuleMode.INCLUDED) TextTertiary else AmberPrimary,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.folderName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${folder.trackCount} files · ${folder.folderPath}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val effectiveMode = folder.userRule
                RulePill(
                    label = if (folder.isAutoExcludedBySmartFilter) "Auto (Hidden)" else "Auto (Music)",
                    selected = effectiveMode == null,
                    onClick = { onRuleChange(null) },
                )
                RulePill(
                    label = "Include",
                    selected = effectiveMode == FolderRuleMode.INCLUDED,
                    onClick = { onRuleChange(FolderRuleMode.INCLUDED) },
                )
                RulePill(
                    label = "Exclude",
                    selected = effectiveMode == FolderRuleMode.EXCLUDED,
                    onClick = { onRuleChange(FolderRuleMode.EXCLUDED) },
                )
            }
        }
    }
}

@Composable
private fun RulePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        color = if (selected) AmberPrimary else SurfaceElevated,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

private data class HomeWidgetSpec(
    val title: String,
    val subtitle: String,
    val sizeLabel: String,
    val receiverClass: Class<*>,
)

@Composable
private fun HomeWidgetsShowcaseCard() {
    val context = LocalContext.current
    val widgets = listOf(
        HomeWidgetSpec(
            title = "Now Playing Pill",
            subtitle = "Matte dark bar with blue-green accents, artwork & transport controls",
            sizeLabel = "4×1",
            receiverClass = NowPlayingPillWidgetReceiver::class.java,
        ),
        HomeWidgetSpec(
            title = "Vinyl Hero Player",
            subtitle = "Expanded artwork, Hi-Res badge, Favorite, Shuffle & Lyrics",
            sizeLabel = "4×2",
            receiverClass = VinylHeroPlayerWidgetReceiver::class.java,
        ),
        HomeWidgetSpec(
            title = "Live Synced Lyrics",
            subtitle = "Glowing LRCLIB active lyric lines right on your home screen",
            sizeLabel = "4×2",
            receiverClass = LiveLyricsWidgetReceiver::class.java,
        ),
        HomeWidgetSpec(
            title = "8D & EQ Soundstage",
            subtitle = "One-tap 8D Binaural, Spatial Audio & 10-Band EQ preset cycler",
            sizeLabel = "3×2",
            receiverClass = EightDAudioDspWidgetReceiver::class.java,
        ),
        HomeWidgetSpec(
            title = "Quick Mixes Launcher",
            subtitle = "Instant cards for Quick Play, Hi-Res FLAC, Recent & Liked",
            sizeLabel = "4×2",
            receiverClass = QuickMixesWidgetReceiver::class.java,
        ),
        HomeWidgetSpec(
            title = "Music Filter & Sleep Timer",
            subtitle = "Smart Music-Only Filter toggle & quick 15m/30m sleep timer",
            sizeLabel = "3×2",
            receiverClass = SmartFilterSleepWidgetReceiver::class.java,
        ),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceCard,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, AmberPrimary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Widgets, contentDescription = null, tint = AmberPrimary)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Home Screen Widgets (6 Ready)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "Pin any widget directly to your launcher or add from the system widget picker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            widgets.forEach { spec ->
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(spec.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Surface(
                                    color = AmberPrimary.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = spec.sizeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberPrimary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(spec.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    val awm = AppWidgetManager.getInstance(context)
                                    if (awm.isRequestPinAppWidgetSupported) {
                                        awm.requestPinAppWidget(ComponentName(context, spec.receiverClass), null, null)
                                    } else {
                                        Toast.makeText(context, "Long-press your home screen to add ${spec.title}", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    Toast.makeText(context, "Long-press your home screen to add ${spec.title}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text("Pin", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
