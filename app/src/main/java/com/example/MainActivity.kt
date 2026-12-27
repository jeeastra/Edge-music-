package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.EdgeMusicAppRoot
import com.example.ui.MainViewModel
import com.example.ui.theme.EdgeMusicTheme
import com.example.widgets.WidgetIntentExtras

data class WidgetLaunchRequest(
    val destination: String?,
    val autoPlayFilter: String?,
    val eventId: Long = System.currentTimeMillis(),
)

class MainActivity : ComponentActivity() {

    private var pendingWidgetLaunch by mutableStateOf<WidgetLaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        parseWidgetIntent(intent)
        val appContainer = (application as EdgeMusicApp).container
        setContent {
            EdgeMusicTheme {
                val mainViewModel: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(appContainer),
                )
                EdgeMusicAppRoot(
                    viewModel = mainViewModel,
                    widgetLaunchRequest = pendingWidgetLaunch,
                    onConsumeWidgetLaunch = { pendingWidgetLaunch = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseWidgetIntent(intent)
    }

    private fun parseWidgetIntent(intent: Intent?) {
        val dest = intent?.getStringExtra(WidgetIntentExtras.EXTRA_DESTINATION)
        val filter = intent?.getStringExtra(WidgetIntentExtras.EXTRA_AUTO_PLAY_FILTER)
        if (dest != null || filter != null) {
            pendingWidgetLaunch = WidgetLaunchRequest(dest, filter)
        }
    }
}
