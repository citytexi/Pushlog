package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.roundToIntRect

/** 서로 다른 창에 있는 앵커와 레이어의 위치. 앵커가 움직이는 동안 바뀌므로 배치·그리기에서만 읽는다. */
@Stable
internal class AnchorLayerState {
    private var anchorCoordinates: LayoutCoordinates? = null
    private var anchorOnScreen by mutableStateOf<Rect?>(null)
    private var layerOnScreen by mutableStateOf<Offset?>(null)

    /** 레이어 좌표의 앵커. 두 창의 위치를 모두 알기 전에는 null. */
    val anchor: IntRect?
        get() {
            val anchor = anchorOnScreen ?: return null
            val layer = layerOnScreen ?: return null
            return anchorInLayer(anchor, layer)
        }

    /** 모션의 기준점. 내용이 아니라 창 전체에 대한 비율이다. */
    var motionOrigin by mutableStateOf(TransformOrigin.Center)

    fun onAnchorPositioned(coordinates: LayoutCoordinates) {
        anchorCoordinates = coordinates
        remeasureAnchor()
    }

    /** 키보드가 부른 창을 통째로 밀면(adjustPan) 앵커의 자리가 바뀌어도 `onGloballyPositioned`가 오지 않는다. */
    fun remeasureAnchor() {
        val coordinates = anchorCoordinates?.takeIf { it.isAttached } ?: return
        anchorOnScreen = coordinates.boundsOnScreen()
    }

    fun onLayerPositioned(onScreen: Offset) {
        layerOnScreen = onScreen
    }

    /** 창이 사라지면 부른다. 남겨 두면 다시 열 때 옛 자리로 내용을 재고 놓을 수 있다. */
    fun forget() {
        anchorCoordinates = null
        anchorOnScreen = null
        layerOnScreen = null
    }
}

/**
 * 잘린 부분까지 포함한 자리. 스크롤로 일부만 보여도 앵커의 크기는 그대로다.
 * 뒤집거나 돌린 앵커는 네 모서리가 서로 자리를 바꾸므로 모두 감싸는 사각형을 쓴다.
 */
private fun LayoutCoordinates.boundsOnScreen(): Rect = enclosingBounds { localToScreen(it) }

/** 화면 좌표의 앵커를 [layerOnScreen]에 왼쪽 위가 있는 레이어의 좌표로 바꾼다. */
internal fun anchorInLayer(
    anchorOnScreen: Rect,
    layerOnScreen: Offset,
): IntRect = anchorOnScreen.translate(-layerOnScreen).roundToIntRect()
