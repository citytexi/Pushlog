package com.citytexi.pushlog.core.designsystem.component.overlay

import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.geometry.Rect

/**
 * `Popup`의 `onDismissRequest`는 누른 자리를 주지 않는다. 같은 이벤트를 먼저 받는 이 리스너가 바깥 탭인지 적어 둔다.
 * 이벤트를 소비하지 않는다. 뿌리 뷰를 찾지 못해 달지 못하면 모든 바깥 탭을 받아들인다.
 */
internal class OutsideTouchFilter(
    private val anchorArea: () -> Rect?,
) : View.OnTouchListener {
    /** 마지막 이벤트가 앵커나 다른 앱의 창을 누른 것이면 true. */
    var isIgnored = false
        private set

    override fun onTouch(
        view: View,
        event: MotionEvent,
    ): Boolean {
        isIgnored = event.actionMasked == MotionEvent.ACTION_OUTSIDE && !isOutsideTap(event.rawX, event.rawY, anchorArea())
        return false
    }
}
