package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** 창 바깥에서 읽어 창 안에 다시 주는 값. */
internal class OverlayLocals(
    val density: Density,
    val bringIntoViewSpec: BringIntoViewSpec,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun currentOverlayLocals(): OverlayLocals {
    // Dialog와 Popup은 밀도를 창에서 새로 읽는다. 바깥에서 덮어쓴 밀도와 글자 크기를 잃지 않게 다시 준다.
    val density = LocalDensity.current
    val bringIntoViewSpec = LocalBringIntoViewSpec.current.withoutFog()
    return OverlayLocals(density, bringIntoViewSpec)
}
