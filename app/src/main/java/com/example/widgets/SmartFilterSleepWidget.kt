package com.example.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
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
 * Widget 6: Smart Music-Only Filter & Sleep Timer Control Widget
 */
class SmartFilterSleepWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetStateStore.readSnapshot(context)
        provideContent {
            FilterTimerContent(context, snapshot)
        }
    }

    @Composable
    private fun FilterTimerContent(context: Context, s: EdgeWidgetSnapshot) {
        val openSettings = WidgetIntentExtras.buildOpenScreenIntent(context, WidgetIntentExtras.DEST_SETTINGS)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(WidgetColors.BgDark)
                .cornerRadius(24.dp)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Smart Filter Row
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(if (s.smartFilterEnabled) WidgetColors.AmberSoft else WidgetColors.SurfaceCard)
                    .cornerRadius(16.dp)
                    .clickable(actionRunCallback<ToggleSmartFilterWidgetAction>())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_filter),
                    contentDescription = null,
                    modifier = GlanceModifier.size(20.dp),
                )
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = if (s.smartFilterEnabled) "Music Only: ON" else "Music Filter: OFF",
                        style = TextStyle(
                            color = ColorProvider(
                                if (s.smartFilterEnabled) WidgetColors.AmberPrimary else WidgetColors.TextWhite
                            ),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = "${s.filteredOutCount} recordings/tones hidden",
                        style = TextStyle(
                            color = ColorProvider(WidgetColors.TextMuted),
                            fontSize = 11.sp,
                        ),
                    )
                }
            }

            Spacer(GlanceModifier.height(10.dp))

            // Sleep Timer & Speed Row
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(openSettings)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_timer),
                    contentDescription = null,
                    modifier = GlanceModifier.size(16.dp),
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = if (s.sleepTimerMinutesLeft > 0) "Sleep: ${s.sleepTimerMinutesLeft}m" else "Sleep Timer",
                    style = TextStyle(
                        color = ColorProvider(WidgetColors.TextWhite),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    text = String.format("%.2gx", s.playbackSpeed),
                    style = TextStyle(
                        color = ColorProvider(WidgetColors.AmberPrimary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Spacer(GlanceModifier.height(8.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                TimerPill(
                    label = "Off",
                    minutes = 0,
                    active = s.sleepTimerMinutesLeft == 0,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(GlanceModifier.width(6.dp))
                TimerPill(
                    label = "15m",
                    minutes = 15,
                    active = s.sleepTimerMinutesLeft in 1..15,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(GlanceModifier.width(6.dp))
                TimerPill(
                    label = "30m",
                    minutes = 30,
                    active = s.sleepTimerMinutesLeft in 16..30,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        }
    }

    @Composable
    private fun TimerPill(
        label: String,
        minutes: Int,
        active: Boolean,
        modifier: GlanceModifier = GlanceModifier,
    ) {
        Box(
            modifier = modifier
                .background(if (active) WidgetColors.AmberPrimary else WidgetColors.SurfaceCard)
                .cornerRadius(12.dp)
                .clickable(
                    actionRunCallback<SetSleepTimerWidgetAction>(
                        actionParametersOf(SetSleepTimerWidgetAction.PARAM_MINUTES to minutes)
                    )
                )
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = ColorProvider(if (active) WidgetColors.BgDark else WidgetColors.TextWhite),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

class SmartFilterSleepWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmartFilterSleepWidget()
}
