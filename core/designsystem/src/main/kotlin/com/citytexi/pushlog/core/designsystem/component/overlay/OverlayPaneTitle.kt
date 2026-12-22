package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** 닫혀 있거나 퇴장 중이면 [name]이 이미 비었을 수 있어 마지막으로 보여 준 이름을 돌려준다. 연 적이 없으면 빈 문자열이다. */
@Composable
internal fun overlayPaneTitle(
    visible: Boolean,
    name: String?,
): String {
    var lastShown by remember { mutableStateOf("") }
    if (!visible) return lastShown
    val current = requireNotNull(name) { "title or contentDescription is required" }
    SideEffect { lastShown = current }
    return current
}
