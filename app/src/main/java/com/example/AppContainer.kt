package com.example

import android.content.Context
import com.example.audio.EightDAudioProcessor
import com.example.audio.PlaybackManager
import com.example.data.artwork.ArtworkRepository
import com.example.data.local.EdgeDatabase
import com.example.data.lyrics.LocalLyricsExtractor
import com.example.data.lyrics.LrclibApi
import com.example.data.lyrics.LyricsRepository
import com.example.data.preferences.AudioSettingsStore
import com.example.data.repository.MusicLibraryRepository
import com.example.data.repository.PlaylistRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val database: EdgeDatabase = EdgeDatabase.getInstance(appContext)
    val audioSettingsStore = AudioSettingsStore(appContext)
    val eightDAudioProcessor = EightDAudioProcessor()

    val musicLibraryRepository = MusicLibraryRepository(
        context = appContext,
        folderRuleDao = database.folderRuleDao(),
    )

    val artworkRepository = ArtworkRepository(
        context = appContext,
        artworkDao = database.artworkDao(),
    )

    val playlistRepository = PlaylistRepository(
        libraryDao = database.libraryDao(),
    )

    val lrclibApi: LrclibApi = LrclibApi.create()

    val lyricsRepository = LyricsRepository(
        context = appContext,
        lyricsDao = database.lyricsDao(),
        lrclibApi = lrclibApi,
        localExtractor = LocalLyricsExtractor(appContext),
    )

    val playbackManager = PlaybackManager(
        context = appContext,
        playlistRepository = playlistRepository,
        audioSettingsStore = audioSettingsStore,
        eightDAudioProcessor = eightDAudioProcessor,
    )
}
