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
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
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
 * Widget 4: 8D & Soundstage DSP Control (toggles 8D Binaural, Spatial Audio, and cycles 10-Band EQ presets)
 */
class EightDAudioDspWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetStateStore.readSnapshot(context)
        provideContent {
            DspContent(context, snapshot)
        }
    }

    @Composable
    private fun DspContent(context: Context, s: EdgeWidgetSnapshot) {
        val openSound = WidgetIntentExtras.buildOpenScreenIntent(context, WidgetIntentExtras.DEST_SOUND_SETTINGS)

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
                    .clickable(actionStartActivity(openSound)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_headphones),
                    contentDescription = null,
                    modifier = GlanceModifier.size(18.dp),
                )
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = "SOUNDSTAGE & 8D",
                    style = TextStyle(
                        color = ColorProvider(WidgetColors.TextWhite),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    text = "Bass ${s.bassBoostPercent}%",
                    style = TextStyle(
                        color = ColorProvider(WidgetColors.AmberPrimary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }

            Spacer(GlanceModifier.height(10.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 8D Binaural Toggle Tile
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(if (s.eightDEnabled) WidgetColors.AmberSoft else WidgetColors.SurfaceCard)
                        .cornerRadius(16.dp)
                        .clickable(actionRunCallback<ToggleEightDWidgetAction>())
                        .padding(10.dp),
                ) {
                    Text(
                        text = "8D Surround",
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextWhite),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = if (s.eightDEnabled) "ACTIVE · 360°" else "OFF",
                        style = TextStyle(
                            color = ColorProvider(if (s.eightDEnabled) WidgetColors.AmberPrimary else WidgetColors.TextMuted),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }

                Spacer(GlanceModifier.width(8.dp))

                // Spatial Audio Toggle Tile
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(if (s.spatialEnabled) WidgetColors.AmberSoft else WidgetColors.SurfaceCard)
                        .cornerRadius(16.dp)
                        .clickable(actionRunCallback<ToggleSpatialWidgetAction>())
                        .padding(10.dp),
                ) {
                    Text(
                        text = "Spatial Audio",
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextWhite),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = if (s.spatialEnabled) "WIDE STAGE" else "OFF",
                        style = TextStyle(
                            color = ColorProvider(if (s.spatialEnabled) WidgetColors.AmberPrimary else WidgetColors.TextMuted),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }

            Spacer(GlanceModifier.height(8.dp))

            // 10-Band EQ Preset Cycler Row
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(WidgetColors.SurfaceCard)
                    .cornerRadius(14.dp)
                    .clickable(actionRunCallback<CycleEqPresetWidgetAction>())
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_eq),
                    contentDescription = null,
                    modifier = GlanceModifier.size(16.dp),
                )
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = "10-Band EQ",
                    style = TextStyle(
                        color = ColorProvider(WidgetColors.TextMuted),
                        fontSize = 11.sp,
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Box(
                    modifier = GlanceModifier
                        .background(WidgetColors.AmberPrimary)
                        .cornerRadius(8.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = s.eqPresetName,
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.BgDark),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

class EightDAudioDspWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = EightDAudioDspWidget()
}
