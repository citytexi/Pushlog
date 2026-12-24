package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.util.lerp
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogInputBlocker
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTouchObserver
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED snackbar 정의의 입장·퇴장 배율. 토큰이 없다.
private const val HIDDEN_SCALE = 0.8f

/**
 * [state]의 스낵바를 한 번에 하나씩 그린다. 화면 조작을 막지 않고, 보여 줄 것이 없으면 높이가 0이다.
 *
 * `Scaffold`의 `snackbarHost`에 그대로 넣는다. 그 밖에 놓으면 인셋을 [modifier]로 준다. 호스트는 인셋을 더하지 않는다.
 *
 * 창을 따로 쓰지 않으므로 모달이 떠 있으면 그 아래에 가려진다. 모달 안의 결과는 모달을 닫은 뒤에 알리거나 모달 안에 표시한다.
 */
@Composable
fun PushlogSnackbarHost(
    state: PushlogSnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tokens by rememberUpdatedState(PushlogTheme.motion)
    val motion = remember(state) { SnackbarMotion(state) }
    LaunchedEffect(motion) { motion.run(tokens = { tokens }, reduceMotion = { ReduceMotion.flow(context).value }) }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        motion.shownItem?.let { item ->
            // 앞 막대에서 시작한 누름이 뒤 막대의 버튼 동작이 되지 않게 항목마다 노드를 새로 만든다.
            key(item) {
                TimedSnackbarItem(item, state, progress = { motion.progress })
            }
        }
    }
}

/** 항목 하나와 그 타이머. 누름은 항목이 아니라 이 조합이 가져, 다시 붙은 호스트는 누르지 않은 상태로 시작한다. */
@Composable
private fun TimedSnackbarItem(
    item: SnackbarItem,
    state: PushlogSnackbarHostState,
    progress: () -> Float,
) {
    val isExiting = state.current !== item
    val timer = remember { SnackbarTimer(item, state.uptimeMillis) }
    var isTouching by remember { mutableStateOf(false) }
    // 손가락은 막대 전체에서 세고, 마우스와 키는 버튼의 누름으로만 알 수 있다.
    val actionInteractionSource = remember { MutableInteractionSource() }
    val actionPresses = remember { mutableStateListOf<PressInteraction.Press>() }
    LaunchedEffect(actionInteractionSource) {
        actionInteractionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    actionPresses += interaction
                    timer.pause()
                }

                is PressInteraction.Release -> actionPresses -= interaction.press
                is PressInteraction.Cancel -> actionPresses -= interaction.press
            }
        }
    }
    if (!isExiting) {
        SnackbarTimeoutEffect(
            item = item,
            timer = timer,
            isPressed = { isTouching || actionPresses.isNotEmpty() },
            onTimeout = { state.finish(item, PushlogSnackbarResult.TIMED_OUT) },
        )
    }
    SnackbarItemBar(
        item = item,
        progress = progress,
        isExiting = isExiting,
        onAction = { state.finish(item, PushlogSnackbarResult.ACTION_PERFORMED) },
        onDismiss = { state.finish(item, PushlogSnackbarResult.TIMED_OUT) },
        onTouchStart = {
            isTouching = true
            timer.pause()
        },
        // 버튼의 onClick보다 먼저 온다. 여기서 만료시키면 버튼 동작을 잃으므로 뗀 것만 적는다.
        onTouchEnd = { isTouching = false },
        actionInteractionSource = actionInteractionSource,
    )
}

/** 항목 하나의 막대와 둘레 여백. [progress]는 매 프레임 바뀌므로 그리기에서만 읽는다. */
@Composable
internal fun SnackbarItemBar(
    item: SnackbarItem,
    progress: () -> Float,
    isExiting: Boolean,
    onAction: () -> Unit,
    onDismiss: () -> Boolean,
    onTouchStart: () -> Unit = {},
    onTouchEnd: () -> Unit = {},
    actionInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val title = stringResource(R.string.designsystem_snackbar)
    SnackbarBar(
        message = item.message,
        actionLabel = item.actionLabel,
        variant = item.variant,
        onAction = onAction,
        actionInteractionSource = actionInteractionSource,
        modifier =
            Modifier
                .padding(PushlogTheme.dimension.x2)
                .graphicsLayer {
                    val scale = lerp(HIDDEN_SCALE, 1f, progress())
                    scaleX = scale
                    scaleY = scale
                    alpha = progress()
                }
                // 퇴장할 때 새로 달면 이미 누르고 있던 손짓을 막지 못한다. 늘 달아 두고 값만 바꾼다.
                .pushlogInputBlocker(blocked = isExiting)
                .pushlogTouchObserver(onTouchStart, onTouchEnd)
                .then(
                    if (isExiting) {
                        Modifier.clearAndSetSemantics {}
                    } else {
                        Modifier.semantics {
                            liveRegion = LiveRegionMode.Polite
                            paneTitle = title
                            dismiss { onDismiss() }
                        }
                    },
                ),
    )
}
