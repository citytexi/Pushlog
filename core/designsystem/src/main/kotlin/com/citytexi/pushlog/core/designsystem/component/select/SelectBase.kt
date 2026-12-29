package com.citytexi.pushlog.core.designsystem.component.select

import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.field.LocalPushlogFieldState
import com.citytexi.pushlog.core.designsystem.component.field.ResetPushlogFieldState
import com.citytexi.pushlog.core.designsystem.component.overlay.AnchorLayer
import com.citytexi.pushlog.core.designsystem.component.overlay.AnchorWidth
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalMotion
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPaneTitle
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED select 정의의 목록 최대 높이와 최소 높이, 입장·퇴장 배율. 토큰이 없다.
private val MaxHeight = 480.dp
private val MinHeightWhenCramped = 200.dp
private const val HIDDEN_SCALE = 0.95f

/**
 * 두 select의 본체. 트리거와 목록을 잇고 열림 상태를 갖는다.
 * [shownText]는 트리거에 보일 문구이고, `null`이면 [placeholder]를 보인다.
 * 방향키는 [isLetterKeyboard]일 때만 목록을 연다. 공개 함수는 기본값을 쓰고 테스트만 바꾼다.
 * 이름이 없으면 닫혀 있어도 예외를 던진다. 처음 누를 때가 아니라 화면을 만들 때 드러나게 한다.
 */
@Composable
internal fun <T : Any> SelectBase(
    selection: SelectSelection<T>,
    groups: List<PushlogSelectGroup<T>>,
    shownText: String?,
    modifier: Modifier,
    size: PushlogSelectSize,
    placeholder: String?,
    prefixIcon: Painter?,
    contentDescription: String?,
    invalid: Boolean,
    enabled: Boolean,
    readOnly: Boolean,
    interactionSource: MutableInteractionSource?,
    isLetterKeyboard: (KeyEvent) -> Boolean = ::isFromLetterKeyboard,
) {
    val field = LocalPushlogFieldState.current
    val name = requireNotNull(contentDescription ?: field.label) { "PushlogField label or contentDescription is required" }
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val interactive = enabled && !readOnly
    val currentInteractive by rememberUpdatedState(interactive)
    val openState = rememberSelectOpenState()
    val highlight = openState.highlight
    val visible = openState.isVisible(interactive)
    SideEffect { openState.onComposed(visible) }
    val entries = selectEntries(groups)
    val items = entries.items()
    val openKey = remember { TriggerOpenKey() }
    val open = { byKeyboard: Boolean ->
        if (currentInteractive) openState.open(if (byKeyboard) items.startIndex(selection.values) else null)
    }
    val paneTitle = overlayPaneTitle(visible, name)
    ResetPushlogFieldState {
        Box(modifier, propagateMinConstraints = true) {
            SelectTrigger(
                name = name,
                text = shownText,
                placeholder = placeholder,
                icon = prefixIcon,
                size = size,
                visible = visible,
                field = field,
                invalid = invalid,
                enabled = enabled,
                readOnly = readOnly,
                interactionSource = source,
                onClick = { open(openKey.takeClick()) },
                modifier =
                    Modifier.selectTriggerKeys(
                        openKey = openKey,
                        isOpen = { openState.isOpenOrClosing },
                        opensWithArrow = { currentInteractive && isLetterKeyboard(it) },
                        onOpen = { open(true) },
                        onMove = { highlight.moveByKey(it, items, selection.values) },
                    ),
            )
            SelectLayer(visible = visible, onDismiss = openState::close) { state ->
                val onPick = { item: PushlogSelectItem<T> -> if (currentInteractive) state.pick(item, selection, openState::close) }
                SelectList(
                    state = state,
                    entries = entries,
                    selection = selection,
                    highlight = highlight,
                    size = size,
                    paneTitle = paneTitle,
                    onPick = onPick,
                    onDismiss = openState::close,
                    restoresScroll = openState.isRestored,
                    modifier = selectListKeys(state, items, selection, highlight, onPick, openState::close),
                )
            }
        }
    }
}

/** 트리거와 너비가 같은 목록의 자리. 이유와 상관없이 닫기 요청을 모두 받아들인다. */
@Composable
private fun SelectLayer(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable (ModalLayerState) -> Unit,
) {
    val dimension = PushlogTheme.dimension
    AnchorLayer(
        visible = visible,
        onDismissRequest = { onDismiss() },
        placement = PushlogPlacement.BOTTOM,
        gutter = dimension.x2,
        overflowPadding = dimension.x2,
        width = AnchorWidth.MatchAnchor,
        maxHeight = MaxHeight,
        minHeightWhenCramped = MinHeightWhenCramped,
        motion = selectMotion(),
        hiddenScale = HIDDEN_SCALE,
        dismissOnOutsideTap = true,
        onExited = null,
        content = content,
    )
}

/** 열림과 강조. 강조는 열려 있는 동안만 남으므로 여닫을 때 함께 바꾼다. */
@Stable
private class SelectOpenState(
    expanded: MutableState<Boolean>,
) {
    val highlight = SelectHighlight(isOpen = { expanded.value })

    /** 열어 달라는 요청. */
    var expanded by expanded
        private set

    /**
     * 열린 채 복원되어 한 번도 새로 열지 않았으면 true.
     * 비활성이라 복원이 막히면 저장된 스크롤 자리가 쓰이지 않고 남는다. 나중에 새로 연 목록이 그것을 이어받지 않게 한다.
     */
    var isRestored = expanded.value
        private set

    // 직전에 적용된 조합에서 목록이 떠 있었는지. 바뀌어도 다시 조합하지 않게 상태로 두지 않는다.
    private var shown = false

    /** 열려 있거나, 닫기 요청이 아직 조합되지 않았는지. 이때 온 키가 닫히는 목록을 다시 열지 않게 한다. */
    val isOpenOrClosing: Boolean get() = expanded || shown

    /** 떠 있던 목록은 비활성이 되어도 남긴다. 고를 때마다 저장하느라 잠깐 비활성이 되는 화면에서 닫히지 않게 한다. */
    fun isVisible(interactive: Boolean): Boolean = expanded && (interactive || shown)

    /** 조합이 적용된 뒤에 부른다. */
    fun onComposed(visible: Boolean) {
        // 막힌 요청을 남기면 나중에 활성이 될 때 저절로 열린다.
        if (expanded && !visible) close()
        shown = visible
    }

    /** [start]는 처음 강조할 순번이다. 키보드로 열 때만 준다. */
    fun open(start: Int?) {
        if (expanded) return
        expanded = true
        isRestored = false
        start?.let(highlight::moveByKeyboard)
    }

    fun close() {
        expanded = false
        highlight.clear()
    }
}

@Composable
private fun rememberSelectOpenState(): SelectOpenState {
    val expanded = rememberSaveable { mutableStateOf(false) }
    return remember { SelectOpenState(expanded) }
}

/** 목록에서 [value]를 가진 첫 항목. */
internal fun <T : Any> List<PushlogSelectGroup<T>>.itemOf(value: T): PushlogSelectItem<T>? =
    firstNotNullOfOrNull { group -> group.items.firstOrNull { it.value == value } }

/** 닫히는 중이거나 닫기 요청을 보낸 뒤에 온 것은 버린다. 단일 선택은 알림과 [close]를 요청 하나로 묶어 겹친 입력에도 한 번만 나간다. */
private fun <T : Any> ModalLayerState.pick(
    item: PushlogSelectItem<T>,
    selection: SelectSelection<T>,
    close: () -> Unit,
) {
    if (!acceptsInput || isRequestSent || !item.enabled) return
    if (selection.multiple) {
        // request를 거치면 다음 조합 전에 온 두 번째 토글이 버려진다.
        selection.toggle(item.value)
    } else {
        request {
            selection.replace(item.value)
            close()
        }
    }
}

@Composable
private fun selectMotion(): ModalMotion {
    val duration = PushlogTheme.motion.duration
    val timing = PushlogTheme.motion.timingFunction
    val enter = tween<Float>(duration.d3, easing = timing.enter)
    val exit = tween<Float>(duration.d2, easing = timing.exit)
    return ModalMotion(scrimEnter = enter, scrimExit = exit, contentEnter = enter, contentExit = exit)
}
