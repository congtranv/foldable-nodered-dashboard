package com.congtranv.foldablenodered.dashboard

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.congtranv.foldablenodered.dashboard.data.ProfileRepository
import com.congtranv.foldablenodered.dashboard.ui.DashboardScreen
import com.congtranv.foldablenodered.dashboard.ui.theme.NodeRedFoldableTheme

class MainActivity : ComponentActivity() {

    private lateinit var repository: ProfileRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = ProfileRepository(applicationContext)

        setContent {
            var keepScreenOn by remember { mutableStateOf(repository.isKeepScreenOn()) }
            var isFullscreen by remember { mutableStateOf(false) }

            applyKeepScreenOn(keepScreenOn)
            applyFullscreen(isFullscreen)

            NodeRedFoldableTheme {
                DashboardScreen(
                    activity = this,
                    repository = repository,
                    keepScreenOn = keepScreenOn,
                    isFullscreen = isFullscreen,
                    onToggleKeepScreenOn = {
                        keepScreenOn = !keepScreenOn
                        repository.setKeepScreenOn(keepScreenOn)
                        applyKeepScreenOn(keepScreenOn)
                    },
                    onToggleFullscreen = {
                        isFullscreen = !isFullscreen
                        applyFullscreen(isFullscreen)
                    }
                )
            }
        }
    }

    private fun applyKeepScreenOn(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun applyFullscreen(enabled: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (enabled) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
