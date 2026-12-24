package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.unit.IntRect

/** 창 안에서 터치를 받을 자리. 같은 값을 다시 넘겨도 창이 배치를 다시 하므로 바뀔 때만 넘긴다. */
internal class TouchableRegion(
    private val apply: (IntRect) -> Unit,
) {
    private var last: IntRect? = null

    fun update(body: IntRect) {
        if (body == last) return
        last = body
        apply(body)
    }
}
