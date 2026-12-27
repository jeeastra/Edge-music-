package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.R

object WidgetColors {
    val BgDark = Color(0xFF0D0D0F)
    val SurfaceCard = Color(0xFF15181E)
    val SurfaceElevated = Color(0xFF1C232D)
    val ElectricBlue = Color(0xFF0EA5E9)
    val EmeraldGreen = Color(0xFF10B981)
    val AquaTeal = Color(0xFF14B8A6)
    val BlueSoft = Color(0x2B0EA5E9)
    val GreenSoft = Color(0x2B10B981)
    val OnAccent = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextMuted = Color(0xFF9CA3AF)
}

/**
 * Widget 1: Matte Dark Blue-Green Now Playing Pill (4x1 compact transport bar)
 */
class NowPlayingPillWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetStateStore.readSnapshot(context)
        val artBitmap: Bitmap? = WidgetBitmapHelper.decodeWidgetArtwork(context, snapshot.albumArtUri, 64)

        provideContent {
            PillContent(context, snapshot, artBitmap)
        }
    }

    @Composable
    private fun PillContent(context: Context, s: EdgeWidgetSnapshot, artBitmap: Bitmap?) {
        val openIntent = WidgetIntentExtras.buildOpenScreenIntent(context, WidgetIntentExtras.DEST_NOW_PLAYING)

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetColors.BgDark)
                .cornerRadius(22.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openIntent)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(46.dp)
                        .background(WidgetColors.SurfaceElevated)
                        .cornerRadius(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (artBitmap != null) {
                        Image(
                            provider = ImageProvider(artBitmap),
                            contentDescription = s.title,
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier.fillMaxSize().cornerRadius(12.dp),
                        )
                    } else {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_music_note),
                            contentDescription = null,
                            modifier = GlanceModifier.size(24.dp),
                        )
                    }
                }
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = s.title,
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextPrimary),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "${s.artist} · ${s.qualityBadge}",
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.AquaTeal),
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }

            Spacer(GlanceModifier.width(6.dp))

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

            Box(
                modifier = GlanceModifier
                    .size(42.dp)
                    .background(WidgetColors.ElectricBlue)
                    .cornerRadius(21.dp)
                    .clickable(actionRunCallback<TogglePlayPauseAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(if (s.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play),
                    contentDescription = if (s.isPlaying) "Pause" else "Play",
                    modifier = GlanceModifier.size(22.dp),
                )
            }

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
        }
    }
}

class NowPlayingPillWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NowPlayingPillWidget()
}
