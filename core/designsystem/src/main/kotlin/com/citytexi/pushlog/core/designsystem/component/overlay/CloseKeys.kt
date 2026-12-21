package com.citytexi.pushlog.core.designsystem.component.overlay

import android.view.View
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type

/**
 * 안의 요소가 쓰지 않은 Esc와 뒤로 가기 키를 `Dialog`가 처리하게 한다. [view]는 창 안의 뷰다.
 *
 * 그냥 두면 Compose가 누름을 포커스를 바깥 요소로 옮기는 데 쓰고, 누름을 보지 못한 `Dialog`는 뗌을 무시한다.
 * 누름을 여기서 받아 `Dialog`의 onKeyDown처럼 추적만 시작한다. 닫기 요청은 `Dialog`가 뗌을 받아 보낸다.
 */
internal fun Modifier.leaveCloseKeysToDialog(view: View): Modifier =
    onKeyEvent { event ->
        val isCloseKeyDown = event.type == KeyEventType.KeyDown && (event.key == Key.Escape || event.key == Key.Back)
        // 자식이 처음 누름을 쓰고 반복만 온 경우에는 추적하지 않는다.
        if (isCloseKeyDown && event.nativeKeyEvent.repeatCount == 0) {
            view.keyDispatcherState?.startTracking(event.nativeKeyEvent, view)
        }
        isCloseKeyDown
    }
