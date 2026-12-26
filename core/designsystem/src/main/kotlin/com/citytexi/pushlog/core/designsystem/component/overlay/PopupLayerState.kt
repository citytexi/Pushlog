package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.roundToIntRect

/** 앵커와 부른 창의 자리, 그것으로 구한 배치. 앵커가 움직이는 동안 바뀌므로 배치·그리기에서만 읽는다. */
@Stable
internal class PopupLayerState {
    private var anchorCoordinates: LayoutCoordinates? = null

    /** 부른 창 좌표. 잘린 부분도 포함한다. */
    var anchor by mutableStateOf<IntRect?>(null)

    /** 부른 창의 크기. 뷰가 아직 배치되지 않았으면 null. */
    var hostSize by mutableStateOf<IntSize?>(null)
        private set

    /** 마지막으로 잰 배치. 그리기와 터치 영역이 읽는다. 창의 자리는 앵커를 늦게 따라가지 않도록 여기서 읽지 않는다. */
    var position by mutableStateOf<ArrowPosition?>(null)

    /** 모션의 기준점인 화살표 끝. 창 크기에 대한 비율이다. */
    val motionOrigin: TransformOrigin
        get() {
            val position = position ?: return TransformOrigin.Center
            val (width, height) = position.windowSize
            if (width == 0 || height == 0) return TransformOrigin.Center
            return TransformOrigin(position.tip.x.toFloat() / width, position.tip.y.toFloat() / height)
        }

    fun onAnchorPositioned(coordinates: LayoutCoordinates) {
        anchorCoordinates = coordinates
        remeasureAnchor()
    }

    /** 키보드가 창을 통째로 밀면(adjustPan) 앵커의 자리가 바뀌어도 `onGloballyPositioned`가 오지 않는다. */
    fun remeasureAnchor() {
        val coordinates = anchorCoordinates?.takeIf { it.isAttached } ?: return
        anchor = coordinates.enclosingBounds { localToWindow(it) }.roundToIntRect()
    }

    fun onHostResized(size: IntSize) {
        hostSize = size.takeIf { it != IntSize.Zero }
    }

    /** 앵커에서 조상이 자르지 않은 부분. 화면 좌표이고 부른 순간의 자리다. */
    fun visibleAnchorOnScreen(): Rect? {
        val coordinates = anchorCoordinates?.takeIf { it.isAttached } ?: return null
        val windowOnScreen = coordinates.positionOnScreen() - coordinates.positionInWindow()
        return coordinates.boundsInWindow().translate(windowOnScreen)
    }

    /** 창이 사라지면 부른다. 남겨 두면 다시 열 때 옛 자리로 내용을 재고 놓을 수 있다. */
    fun forget() {
        anchorCoordinates = null
        anchor = null
        hostSize = null
        position = null
    }
}
