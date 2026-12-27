package com.example.widgets

import android.content.Context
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
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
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
 * Widget 5: Quick Mixes & Collections Launcher (4x2 instant launchers for Quick Play, Recent, FLAC, Favorites)
 */
class QuickMixesWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetStateStore.readSnapshot(context)
        provideContent {
            MixesContent(context, snapshot)
        }
    }

    @Composable
    private fun MixesContent(context: Context, s: EdgeWidgetSnapshot) {
        val playAllIntent = WidgetIntentExtras.buildOpenScreenIntent(
            context, WidgetIntentExtras.DEST_HOME, WidgetIntentExtras.FILTER_ALL
        )
        val recentIntent = WidgetIntentExtras.buildOpenScreenIntent(
            context, WidgetIntentExtras.DEST_HOME, WidgetIntentExtras.FILTER_RECENT
        )
        val flacIntent = WidgetIntentExtras.buildOpenScreenIntent(
            context, WidgetIntentExtras.DEST_HOME, WidgetIntentExtras.FILTER_LOSSLESS
        )
        val favIntent = WidgetIntentExtras.buildOpenScreenIntent(
            context, WidgetIntentExtras.DEST_LIBRARY, WidgetIntentExtras.FILTER_FAVORITES
        )

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetColors.BgDark)
                .cornerRadius(24.dp)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_music_note),
                    contentDescription = null,
                    modifier = GlanceModifier.size(16.dp),
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = "EDGE MUSIC · QUICK MIXES",
                    style = TextStyle(
                        color = ColorProvider(WidgetColors.TextPrimary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    text = "${s.totalSongsCount} songs",
                    style = TextStyle(
                        color = ColorProvider(WidgetColors.EmeraldGreen),
                        fontSize = 11.sp,
                    ),
                )
            }

            Spacer(GlanceModifier.height(10.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                MixTile(
                    title = "Quick Play",
                    subtitle = "${s.totalSongsCount} music tracks",
                    highlighted = true,
                    onClickIntent = playAllIntent,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(GlanceModifier.width(8.dp))
                MixTile(
                    title = "Hi-Res FLAC",
                    subtitle = "${s.losslessSongsCount} lossless",
                    highlighted = false,
                    onClickIntent = flacIntent,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }

            Spacer(GlanceModifier.height(8.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                MixTile(
                    title = "Recently Played",
                    subtitle = "Resume mix",
                    highlighted = false,
                    onClickIntent = recentIntent,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(GlanceModifier.width(8.dp))
                MixTile(
                    title = "Liked Songs",
                    subtitle = "${s.favoritesCount} favorites",
                    highlighted = false,
                    onClickIntent = favIntent,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        }
    }

    @Composable
    private fun MixTile(
        title: String,
        subtitle: String,
        highlighted: Boolean,
        onClickIntent: android.content.Intent,
        modifier: GlanceModifier = GlanceModifier,
    ) {
        Column(
            modifier = modifier
                .background(if (highlighted) WidgetColors.BlueSoft else WidgetColors.SurfaceCard)
                .cornerRadius(14.dp)
                .clickable(actionStartActivity(onClickIntent))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = ColorProvider(if (highlighted) WidgetColors.ElectricBlue else WidgetColors.TextPrimary),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    color = ColorProvider(WidgetColors.TextMuted),
                    fontSize = 11.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

class QuickMixesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickMixesWidget()
}
