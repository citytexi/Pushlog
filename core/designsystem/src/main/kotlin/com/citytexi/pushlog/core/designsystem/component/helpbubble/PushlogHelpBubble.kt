package com.citytexi.pushlog.core.designsystem.component.helpbubble

import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ArrowMetrics
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalMotion
import com.citytexi.pushlog.core.designsystem.component.overlay.PopupLayer
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED help-bubble 정의의 enterScale. 토큰이 없다.
private const val HIDDEN_SCALE = 0.9f

// 앵커 옆이 좁을 때 앵커를 덮어서라도 지키는 몸통 너비. 글자 크기 1배 기준이다. SEED에는 없는 값이고 기본 최대 너비의 절반이다.
private val MinWidthWhenCramped = 140.dp

/**
 * 앵커를 화살표로 가리키는 말풍선 도움말. 포커스를 가져오지 않아 떠 있는 동안에도 뒤 화면을 누르고 입력할 수 있다.
 *
 * 앵커는 이 함수를 부른 자리의 부모 레이아웃이다. 앵커가 될 요소와 함께 같은 `Box`에 둔다.
 * 그 `Box` 자체의 padding은 앵커에서 빠지므로 여백은 안의 요소에 준다.
 * 다른 `Popup` 안에서는 자리가 틀어져 쓸 수 없다. `Dialog`와 이 디자인 시스템의 시트, dialog, popover 안에서는 쓸 수 있다.
 *
 * 스스로 닫지 않고 [onDismissRequest]로 요청만 한다. 닫으려면 그 안에서 [visible]을 동기로 `false`로 바꾼다.
 * 바꾸지 않으면 거부한 것으로 보고 열린 채 남는다. 단, [PushlogDismissReason.PARENT_CLOSED]는 거부할 수 없다.
 * 이때도 [visible]을 `false`로 바꾼다. 바꾸지 않으면 감싼 오버레이를 다시 열 때 함께 열린다.
 *
 * 퇴장 모션 중에도 내용은 조합된다. 보여 주던 글은 [visible]과 함께 비우지 말고 [onExited]에서 비운다.
 * [onExited]는 창이 사라진 뒤 한 번 불린다. 호출하는 화면이 조합에서 빠져 창이 사라지면 불리지 않는다.
 *
 * 바깥 탭은 손가락이 닿는 순간 [PushlogDismissReason.OUTSIDE]를 보내고 뒤 화면에도 전달된다. 뒤 화면을 끌거나 누르기만 해도 보낸다.
 * 앵커를 누른 것은 바깥 탭이 아니다. 앵커의 `onClick`에서 `visible = !visible`로 여닫을 수 있다.
 * 바깥 탭에서 빼는 자리는 앵커의 보이는 부분이고 최소 48dp × 48dp다. 모두 잘려 보이지 않으면 빼는 자리도 없다.
 *
 * 뒤로 가기와 Esc는 받지 않고 뒤 화면이 처리한다. 키보드로는 닫기 버튼에 닿지 못하므로 키보드 사용자가 앵커나 화면에서 닫을 수 있게 한다.
 * [showCloseButton]이 `false`여도 접근성 닫기 동작은 [PushlogDismissReason.CLOSE_BUTTON]을 보낸다.
 *
 * [placement] 쪽에 자리가 모자라면 반대쪽으로 뒤집히고, 양쪽 모두 좁으면 앵커를 덮는다. 창보다 긴 글은 스크롤한다.
 * [maxWidth]와 [modifier]는 화살표를 뺀 몸통에 닿는다. 너비를 제한하지 않으려면 [Dp.Infinity]를 준다. 그래도 화면 여백은 지킨다.
 * [modifier]에 `offset`이나 바깥 `padding`을 주면 몸통과 화살표가 떨어진다.
 */
@Composable
fun PushlogHelpBubble(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    placement: PushlogPlacement = PushlogPlacement.TOP,
    showCloseButton: Boolean = false,
    dismissOnOutsideTap: Boolean = true,
    maxWidth: Dp = PushlogHelpBubbleDefaults.MaxWidth,
    onExited: (() -> Unit)? = null,
) {
    val dimension = PushlogTheme.dimension
    val arrow =
        ArrowMetrics(width = dimension.x3, height = dimension.x2, cornerPadding = dimension.x3Half, gutter = dimension.x1)
    val arrowPath = rememberArrowPath(arrow)
    val arrowColor = PushlogTheme.color.bg.neutralSolid
    PopupLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        placement = placement,
        arrow = arrow,
        overflowPadding = dimension.x4,
        maxWidth = maxWidth,
        minWidthWhenCramped = MinWidthWhenCramped * LocalDensity.current.fontScale.coerceAtLeast(1f),
        motion = helpBubbleMotion(),
        hiddenScale = HIDDEN_SCALE,
        dismissOnOutsideTap = dismissOnOutsideTap,
        onExited = onExited,
        drawArrow = { direction -> drawHelpBubbleArrow(arrowPath, direction, arrowColor) },
    ) { state ->
        HelpBubbleBody(
            state = state,
            title = title,
            description = description,
            showCloseButton = showCloseButton,
            onClose = { onDismissRequest(PushlogDismissReason.CLOSE_BUTTON) },
            modifier = modifier,
        )
    }
}

/** 크기는 화살표 노드와 같게 px로 반올림한다. */
@Composable
private fun rememberArrowPath(arrow: ArrowMetrics): Path {
    val density = LocalDensity.current
    val tipRadius = PushlogTheme.radius.r0Half
    return remember(arrow, density, tipRadius) {
        with(density) {
            helpBubbleArrowPath(
                size = Size(arrow.width.roundToPx().toFloat(), arrow.height.roundToPx().toFloat()),
                tipRadius = tipRadius.toPx(),
            )
        }
    }
}

/** 퇴장은 내용과 scrim을 모두 기다린다. scrim이 없어도 더 긴 값을 주면 창이 늦게 사라진다. */
@Composable
private fun helpBubbleMotion(): ModalMotion {
    val duration = PushlogTheme.motion.duration
    val timing = PushlogTheme.motion.timingFunction
    val enter = tween<Float>(duration.d4, easing = timing.enter)
    val exit = tween<Float>(duration.d4, easing = timing.easing)
    return ModalMotion(scrimEnter = enter, scrimExit = exit, contentEnter = enter, contentExit = exit)
}
