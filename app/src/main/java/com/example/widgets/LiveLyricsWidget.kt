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
 * Widget 3: Live Synced Lyrics Card (4x2 time-synced lyrics display + transport toggle)
 */
class LiveLyricsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetStateStore.readSnapshot(context)
        val artBitmap: Bitmap? = WidgetBitmapHelper.decodeWidgetArtwork(context, snapshot.albumArtUri, 56)

        provideContent {
            LyricsCardContent(context, snapshot, artBitmap)
        }
    }

    @Composable
    private fun LyricsCardContent(context: Context, s: EdgeWidgetSnapshot, artBitmap: Bitmap?) {
        val openLyrics = WidgetIntentExtras.buildOpenScreenIntent(context, WidgetIntentExtras.DEST_LIVE_LYRICS)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetColors.BgDark)
                .cornerRadius(24.dp)
                .clickable(actionStartActivity(openLyrics))
                .padding(14.dp),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(36.dp)
                        .background(WidgetColors.SurfaceElevated)
                        .cornerRadius(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (artBitmap != null) {
                        Image(
                            provider = ImageProvider(artBitmap),
                            contentDescription = s.title,
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier.fillMaxSize().cornerRadius(10.dp),
                        )
                    } else {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_lyrics),
                            contentDescription = null,
                            modifier = GlanceModifier.size(18.dp),
                        )
                    }
                }
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = s.title,
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextWhite),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = s.lyricsSourceBadge,
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.AmberPrimary),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = GlanceModifier
                        .size(36.dp)
                        .background(WidgetColors.AmberPrimary)
                        .cornerRadius(18.dp)
                        .clickable(actionRunCallback<TogglePlayPauseAction>()),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(if (s.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play),
                        contentDescription = "Play or Pause",
                        modifier = GlanceModifier.size(18.dp),
                    )
                }
            }

            Spacer(GlanceModifier.height(10.dp))

            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .background(WidgetColors.SurfaceCard)
                    .cornerRadius(16.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (s.prevLyric.isNotBlank()) {
                    Text(
                        text = s.prevLyric,
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextMuted),
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(3.dp))
                }
                Text(
                    text = s.activeLyric,
                    style = TextStyle(
                        color = ColorProvider(WidgetColors.AmberPrimary),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 2,
                )
                if (s.nextLyric.isNotBlank()) {
                    Spacer(GlanceModifier.height(3.dp))
                    Text(
                        text = s.nextLyric,
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextMuted),
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

class LiveLyricsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LiveLyricsWidget()
}
