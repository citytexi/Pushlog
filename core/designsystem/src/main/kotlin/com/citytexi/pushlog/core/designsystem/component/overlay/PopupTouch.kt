package com.citytexi.pushlog.core.designsystem.component.overlay

import android.graphics.Region
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntRect
import kotlinx.coroutines.flow.filterNotNull

/** `Popup` 내용 안에서 부른다. */
@Composable
internal fun PopupTouchEffect(
    state: PopupLayerState,
    filter: OutsideTouchFilter,
) {
    val view = LocalView.current
    DisposableEffect(view, filter) {
        val root = view.parent as? View
        root?.setOnTouchListener(filter)
        onDispose { root?.setOnTouchListener(null) }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        LaunchedEffect(view, state) {
            val region = TouchableRegion { view.setTouchableRegion(it) }
            snapshotFlow { state.position?.body }.filterNotNull().collect(region::update)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun View.setTouchableRegion(bounds: IntRect) {
    rootSurfaceControl?.setTouchableRegion(Region(bounds.left, bounds.top, bounds.right, bounds.bottom))
}
