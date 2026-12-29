package com.citytexi.pushlog.core.designsystem.component.select

import android.view.InputDevice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState

private val PickKeys = setOf(Key.Enter, Key.NumPadEnter, Key.DirectionCenter, Key.Spacebar)
private val ArrowKeys = setOf(Key.DirectionUp, Key.DirectionDown)

// Key.Home은 기기의 홈 버튼이다.
private val MoveKeys = ArrowKeys + setOf(Key.MoveHome, Key.MoveEnd)

/** 글자 키보드에서 온 키인지. 방향키만 있는 리모컨에서는 트리거의 방향키가 다음 입력으로 가야 한다. 기기를 모르면 아니라고 본다. */
internal fun isFromLetterKeyboard(event: KeyEvent): Boolean =
    event.nativeKeyEvent.device?.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC

/**
 * 트리거의 클릭이 키에서 왔는지 안다. 입력 방식으로는 알 수 없다. 마우스로 눌러도 키보드 방식인 Android 버전이 있다.
 * Compose는 뗌을 처리하는 도중에 클릭을 부르므로, 그 직전에 뗌을 봤으면 키가 만든 클릭이다.
 */
internal class TriggerOpenKey {
    private val held = mutableSetOf<Key>()
    private var clicking = false

    /** 트리거보다 먼저 이벤트를 본다. */
    fun onPreview(event: KeyEvent) {
        if (event.key !in PickKeys) return
        when (event.type) {
            KeyEventType.KeyDown -> held += event.key
            KeyEventType.KeyUp -> clicking = event.key in held
        }
    }

    /** 클릭이 불렸을 때 부른다. 키가 만든 클릭이면 true이고, 기억을 지운다. */
    fun takeClick(): Boolean = clicking.also { clear() }

    fun clear() {
        held.clear()
        clicking = false
    }
}

/**
 * 트리거가 받을 키. 닫혀 있으면 [opensWithArrow]인 위아래 방향키로 [onOpen]을 부른다. Enter와 Space는 표면의 클릭에 맡긴다.
 * 열려 있으면 [onMove]에 넘기고, 강조를 옮기는 키와 Enter, Space를 소비한다. 목록 창이 포커스를 받기 전에 온 키가 뒤 화면을 움직이거나, 연 키의 반복이 항목을 고르지 않게 한다.
 */
internal fun Modifier.selectTriggerKeys(
    openKey: TriggerOpenKey,
    isOpen: () -> Boolean,
    opensWithArrow: (KeyEvent) -> Boolean,
    onOpen: () -> Unit,
    onMove: (KeyEvent) -> Unit,
): Modifier =
    onFocusChanged { if (!it.hasFocus) openKey.clear() }
        .onPreviewKeyEvent { event ->
            when {
                isOpen() -> {
                    onMove(event)
                    event.key in MoveKeys || event.key in PickKeys
                }
                event.key in ArrowKeys && event.type == KeyEventType.KeyDown && opensWithArrow(event) -> {
                    openKey.clear()
                    onOpen()
                    true
                }
                else -> {
                    openKey.onPreview(event)
                    false
                }
            }
        }.onKeyEvent { event ->
            // 클릭이 쓰지 않은 뗌이다. 표시를 남기면 다음 포인터 클릭을 키가 만든 것으로 안다.
            if (event.type == KeyEventType.KeyUp && event.key in PickKeys) openKey.clear()
            false
        }

/**
 * 목록이 받을 키. 위아래, Home, End로 강조를 옮기고, Enter와 Space로 강조된 항목에 [onPick]을 부른다. 강조가 없으면 [onDismiss]로 닫는다.
 * 뗄 때 고른다. 누를 때 닫으면 누른 채 오는 반복 이벤트가 트리거로 가서 목록이 다시 열릴 수 있다.
 */
@Composable
internal fun <T : Any> selectListKeys(
    state: ModalLayerState,
    items: List<PushlogSelectItem<T>>,
    selection: SelectSelection<T>,
    highlight: SelectHighlight,
    onPick: (PushlogSelectItem<T>) -> Unit,
    onDismiss: () -> Unit,
): Modifier {
    val pressed = remember { mutableStateOf<Key?>(null) }
    return Modifier.onPreviewKeyEvent { event ->
        when {
            !state.acceptsInput -> {
                // 퇴장 중에 뗀 키를 기억하면, 같은 창이 다시 열렸을 때 새로 누르지 않은 키의 뗌이 실행된다.
                pressed.value = null
                false
            }
            event.key in PickKeys -> {
                if (pressed.isReleasedBy(event)) {
                    val index = highlight.indexIn(items)
                    if (index == null) state.request(onDismiss) else onPick(items[index])
                }
                true
            }
            else -> highlight.moveByKey(event, items, selection.values)
        }
    }
}

/** [event]가 강조를 옮기는 키면 true다. 누를 때 옮기고, 뗌은 소비하기만 한다. */
internal fun <T : Any> SelectHighlight.moveByKey(
    event: KeyEvent,
    items: List<PushlogSelectItem<T>>,
    values: List<T>,
): Boolean {
    if (event.key !in MoveKeys) return false
    if (event.type == KeyEventType.KeyDown) items.moveTarget(event.key, indexIn(items), values)?.let(::moveByKeyboard)
    return true
}

private fun <T : Any> List<PushlogSelectItem<T>>.moveTarget(
    key: Key,
    current: Int?,
    values: List<T>,
): Int? =
    when {
        // 고른 항목은 비활성이어도 처음 자리라, 여기서 막지 않으면 고를 것이 없는 목록에도 강조가 생긴다.
        none { it.enabled } -> null
        key == Key.MoveHome -> firstEnabledIndex()
        key == Key.MoveEnd -> lastEnabledIndex()
        current == null -> startIndex(values)
        else -> enabledIndexFrom(current, step = if (key == Key.DirectionDown) 1 else -1)
    }

/**
 * [event]가 누름을 끝내는 뗌이면 true. 값은 지금 누르고 있는 키다.
 * 누름과 뗌을 모두 목록에서 받은 키만 본다. 열기 전부터 누르고 있던 키의 반복과 뗌은 아니다.
 */
private fun MutableState<Key?>.isReleasedBy(event: KeyEvent): Boolean {
    if (event.type == KeyEventType.KeyDown) {
        if (event.nativeKeyEvent.repeatCount == 0) value = event.key
        return false
    }
    val released = event.type == KeyEventType.KeyUp && event.key == value
    if (released) value = null
    return released
}
