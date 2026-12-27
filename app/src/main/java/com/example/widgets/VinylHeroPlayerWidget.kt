package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.R

/**
 * Widget 2: Vinyl Ambient Hero Player (4x2 rich player with artwork, Hi-Res badge, Favorite, Shuffle, Lyrics)
 */
class VinylHeroPlayerWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetStateStore.readSnapshot(context)
        val artBitmap: Bitmap? = WidgetBitmapHelper.decodeWidgetArtwork(context, snapshot.albumArtUri, 108)

        provideContent {
            HeroContent(context, snapshot, artBitmap)
        }
    }

    @Composable
    private fun HeroContent(context: Context, s: EdgeWidgetSnapshot, artBitmap: Bitmap?) {
        val openNowPlaying = WidgetIntentExtras.buildOpenScreenIntent(context, WidgetIntentExtras.DEST_NOW_PLAYING)
        val openLyrics = WidgetIntentExtras.buildOpenScreenIntent(context, WidgetIntentExtras.DEST_LIVE_LYRICS)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetColors.BgDark)
                .cornerRadius(24.dp)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(openNowPlaying)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(72.dp)
                        .background(WidgetColors.SurfaceElevated)
                        .cornerRadius(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (artBitmap != null) {
                        Image(
                            provider = ImageProvider(artBitmap),
                            contentDescription = s.title,
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier.fillMaxSize().cornerRadius(16.dp),
                        )
                    } else {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_music_note),
                            contentDescription = null,
                            modifier = GlanceModifier.size(34.dp),
                        )
                    }
                }

                Spacer(GlanceModifier.width(12.dp))

                Column(modifier = GlanceModifier.defaultWeight()) {
                    Box(
                        modifier = GlanceModifier
                            .background(WidgetColors.GreenSoft)
                            .cornerRadius(8.dp)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = s.qualityBadge.uppercase(),
                            style = TextStyle(
                                color = ColorProvider(WidgetColors.EmeraldGreen),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = s.title,
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextPrimary),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = s.artist,
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextMuted),
                            fontSize = 12.sp,
                        ),
                        maxLines = 1,
                    )
                }

                Box(
                    modifier = GlanceModifier
                        .size(40.dp)
                        .cornerRadius(20.dp)
                        .clickable(actionRunCallback<ToggleFavoriteWidgetAction>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(
                            if (s.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart_outline
                        ),
                        contentDescription = "Toggle favorite",
                        modifier = GlanceModifier.size(22.dp),
                    )
                }
            }

            Spacer(GlanceModifier.height(10.dp))

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(WidgetColors.SurfaceCard)
                    .cornerRadius(16.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(38.dp)
                        .background(if (s.shuffleEnabled) WidgetColors.BlueSoft else WidgetColors.SurfaceCard)
                        .cornerRadius(19.dp)
                        .clickable(actionRunCallback<ToggleShuffleAction>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_shuffle),
                        contentDescription = "Shuffle",
                        modifier = GlanceModifier.size(18.dp),
                    )
                }

                Spacer(GlanceModifier.defaultWeight())

                Box(
                    modifier = GlanceModifier
                        .size(40.dp)
                        .cornerRadius(20.dp)
                        .clickable(actionRunCallback<PreviousTrackAction>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_prev),
                        contentDescription = "Previous",
                        modifier = GlanceModifier.size(22.dp),
                    )
                }

                Spacer(GlanceModifier.width(8.dp))

                Box(
                    modifier = GlanceModifier
                        .size(44.dp)
                        .background(WidgetColors.ElectricBlue)
                        .cornerRadius(22.dp)
                        .clickable(actionRunCallback<TogglePlayPauseAction>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(if (s.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play),
                        contentDescription = if (s.isPlaying) "Pause" else "Play",
                        modifier = GlanceModifier.size(24.dp),
                    )
                }

                Spacer(GlanceModifier.width(8.dp))

                Box(
                    modifier = GlanceModifier
                        .size(40.dp)
                        .cornerRadius(20.dp)
                        .clickable(actionRunCallback<NextTrackAction>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_next),
                        contentDescription = "Next",
                        modifier = GlanceModifier.size(22.dp),
                    )
                }

                Spacer(GlanceModifier.defaultWeight())

                Box(
                    modifier = GlanceModifier
                        .size(38.dp)
                        .cornerRadius(19.dp)
                        .clickable(actionStartActivity(openLyrics)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_lyrics),
                        contentDescription = "Live Lyrics",
                        modifier = GlanceModifier.size(19.dp),
                    )
                }
            }
        }
    }
}

class VinylHeroPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VinylHeroPlayerWidget()
}
