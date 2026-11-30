package com.congtranv.foldablenodered.dashboard.ui

import android.app.Activity
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker

sealed interface DevicePosture {
    data object Compact : DevicePosture
    data object Expanded : DevicePosture
    data class BookPosture(val hingeBounds: Rect) : DevicePosture
    data class TabletopPosture(val hingeBounds: Rect) : DevicePosture
}

@Composable
fun rememberDevicePosture(activity: Activity): State<DevicePosture> {
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600

    return produceState<DevicePosture>(
        initialValue = if (isWideScreen) DevicePosture.Expanded else DevicePosture.Compact,
        key1 = activity,
        key2 = isWideScreen
    ) {
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .collect { layoutInfo ->
                val foldingFeature = layoutInfo.displayFeatures
                    .filterIsInstance<FoldingFeature>()
                    .firstOrNull()

                value = when {
                    foldingFeature == null -> {
                        if (isWideScreen) DevicePosture.Expanded else DevicePosture.Compact
                    }
                    foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
                        foldingFeature.orientation == FoldingFeature.Orientation.VERTICAL -> {
                        DevicePosture.BookPosture(foldingFeature.bounds)
                    }
                    foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
                        foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL -> {
                        DevicePosture.TabletopPosture(foldingFeature.bounds)
                    }
                    isWideScreen -> DevicePosture.Expanded
                    else -> DevicePosture.Compact
                }
            }
    }
}
