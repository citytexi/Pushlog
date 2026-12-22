package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.roundToIntRect

/** 서로 다른 창에 있는 앵커와 레이어의 위치. 앵커가 움직이는 동안 바뀌므로 배치·그리기에서만 읽는다. */
@Stable
internal class AnchorLayerState {
    // 닫혀도 지우지 않는다. 다시 연 첫 프레임은 투명도 0으로 그리고 그동안 둘 다 다시 잰다.
    // 애니메이션을 끈 기기에서는 처음부터 투명도가 1이라 이 보호가 없다.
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

    fun onAnchorPositioned(onScreen: Rect) {
        anchorOnScreen = onScreen
    }

    fun onLayerPositioned(onScreen: Offset) {
        layerOnScreen = onScreen
    }
}

/** 화면 좌표의 앵커를 [layerOnScreen]에 왼쪽 위가 있는 레이어의 좌표로 바꾼다. */
internal fun anchorInLayer(
    anchorOnScreen: Rect,
    layerOnScreen: Offset,
): IntRect = anchorOnScreen.translate(-layerOnScreen).roundToIntRect()
