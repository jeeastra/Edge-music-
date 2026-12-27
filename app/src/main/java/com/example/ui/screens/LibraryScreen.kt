package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackUiState
import com.example.model.PlaylistWithCount
import com.example.model.Song
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.SongRowItem
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class LibraryTab(val label: String) {
    PLAYLISTS("Playlists"),
    FAVORITES("Favorites"),
    SONGS("All Songs"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
}

@Composable
fun LibraryScreen(
    songs: List<Song>,
    favoriteIds: Set<Long>,
    playlists: List<PlaylistWithCount>,
    playbackState: PlaybackUiState,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onAddToPlaylistRequest: (Song) -> Unit,
) {
    var activeTab by remember { mutableStateOf(LibraryTab.PLAYLISTS) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val favoriteSongs = remember(songs, favoriteIds) { songs.filter { it.id in favoriteIds } }
    val artists = remember(songs) {
        songs.groupBy { it.artist }.entries.sortedBy { it.key.lowercase() }
    }
    val albums = remember(songs) {
        songs.groupBy { it.album }.entries.sortedBy { it.key.lowercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("create_playlist_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Playlist", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LibraryTab.entries) { tab ->
                val selected = tab == activeTab
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { activeTab = tab }
                        .testTag("library_tab_${tab.name}"),
                    color = if (selected) AmberPrimary else SurfaceCard,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color.White else TextSecondary,
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (selected) AmberPrimary else BorderSubtle,
                                RoundedCornerShape(50),
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activeTab) {
                LibraryTab.PLAYLISTS -> {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { activeTab = LibraryTab.FAVORITES },
                            color = SurfaceCard,
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = AmberPrimary,
                                    modifier = Modifier.size(34.dp),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Favorites", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("${favoriteSongs.size} liked tracks", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }

                    if (playlists.isEmpty()) {
                        item {
                            Text(
                                text = "Create a playlist to organize your Hi-Res & favorite tracks.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 20.dp),
                            )
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenPlaylist(pl.id) }
                                    .testTag("playlist_card_${pl.id}"),
                                color = SurfaceCard,
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AlbumArtwork(
                                        uri = pl.coverArtUri,
                                        contentDescription = pl.name,
                                        modifier = Modifier.size(50.dp),
                                        cornerRadius = 12.dp,
                                        fallbackTitle = pl.name,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${pl.trackCount} tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete playlist",
                                            tint = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.FAVORITES -> {
                    if (favoriteSongs.isEmpty()) {
                        item {
                            Text(
                                text = "Tap the heart icon on any track to save it here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 24.dp),
                            )
                        }
                    } else {
                        items(favoriteSongs, key = { it.id }) { song ->
                            SongRowItem(
                                song = song,
                                isCurrent = playbackState.currentSong?.id == song.id,
                                isPlaying = playbackState.isPlaying && playbackState.currentSong?.id == song.id,
                                isFavorite = true,
                                onClick = { onPlaySong(song, favoriteSongs) },
                                onToggleFavorite = { onToggleFavorite(song.id) },
                                onAddToPlaylist = { onAddToPlaylistRequest(song) },
                            )
                        }
                    }
                }

                LibraryTab.SONGS -> {
                    items(songs, key = { it.id }) { song ->
                        SongRowItem(
                            song = song,
                            isCurrent = playbackState.currentSong?.id == song.id,
                            isPlaying = playbackState.isPlaying && playbackState.currentSong?.id == song.id,
                            isFavorite = song.id in favoriteIds,
                            onClick = { onPlaySong(song, songs) },
                            onToggleFavorite = { onToggleFavorite(song.id) },
                            onAddToPlaylist = { onAddToPlaylistRequest(song) },
                        )
                    }
                }

                LibraryTab.ARTISTS -> {
                    items(artists, key = { it.key }) { (artist, artistSongs) ->
                        CollectionRow(
                            title = artist,
                            subtitle = "${artistSongs.size} songs",
                            artUri = artistSongs.firstOrNull()?.albumArtUri,
                            onClick = { artistSongs.firstOrNull()?.let { onPlaySong(it, artistSongs) } },
                        )
                    }
                }

                LibraryTab.ALBUMS -> {
                    items(albums, key = { it.key }) { (album, albumSongs) ->
                        CollectionRow(
                            title = album,
                            subtitle = "${albumSongs.firstOrNull()?.artist.orEmpty()} · ${albumSongs.size} songs",
                            artUri = albumSongs.firstOrNull()?.albumArtUri,
                            onClick = { albumSongs.firstOrNull()?.let { onPlaySong(it, albumSongs) } },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun CollectionRow(
    title: String,
    subtitle: String,
    artUri: android.net.Uri?,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = SurfaceCard,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArtwork(
                uri = artUri,
                contentDescription = title,
                modifier = Modifier.size(50.dp),
                cornerRadius = 12.dp,
                fallbackTitle = title,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = AmberPrimary)
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistWithCount?,
    songs: List<Song>,
    favoriteIds: Set<Long>,
    playbackState: PlaybackUiState,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onRemoveFromPlaylist: (Long) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBackground)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist?.name ?: "Playlist", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text("${songs.size} tracks", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            if (songs.isNotEmpty()) {
                Button(
                    onClick = { onPlaySong(songs.first(), songs) },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = Color.White),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text("Play All")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (songs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(40.dp))
                Spacer(Modifier.height(8.dp))
                Text("No tracks added yet", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(songs, key = { it.id }) { song ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SongRowItem(
                            song = song,
                            isCurrent = playbackState.currentSong?.id == song.id,
                            isPlaying = playbackState.isPlaying && playbackState.currentSong?.id == song.id,
                            isFavorite = song.id in favoriteIds,
                            onClick = { onPlaySong(song, songs) },
                            onToggleFavorite = { onToggleFavorite(song.id) },
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onRemoveFromPlaylist(song.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove", tint = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Create Playlist") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text("Late Night FLAC") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playlist_name_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name) },
                enabled = name.isNotBlank(),
            ) {
                Text("Create", color = AmberPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
