package com.citytexi.pushlog.core.designsystem.component.popover

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.AnchorLayer
import com.citytexi.pushlog.core.designsystem.component.overlay.AnchorWidth
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalMotion
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayCloseButtonSpace
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayHeader
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayPanel
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayPanelBody
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayPanelFooter
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPaneTitle
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.shadow.pushlogShadow

// SEED popover 정의의 너비와 최대 높이, 입장·퇴장 배율. 토큰이 없다.
private val Width = AnchorWidth.Range(min = 320.dp, max = 480.dp)
private val MaxHeight = 600.dp
private const val HIDDEN_SCALE = 0.95f

// SEED popover 정의의 닫기 버튼 위치. 토큰이 없다.
private val CloseIconTop = 27.dp

// 앵커 양쪽이 모두 좁을 때 앵커 위로 겹쳐서라도 지키는 높이. 글자 크기 1배 기준이다. SEED에는 없는 값이다.
private val MinHeightWhenCramped = 240.dp

/**
 * 앵커 옆에 붙는 모달 오버레이. 헤더와 [footer]는 고정이고 [content]만 스크롤한다.
 *
 * 앵커는 이 함수를 부른 자리의 부모 레이아웃이다. 앵커가 될 요소와 함께 같은 `Box`에 둔다.
 * 그 `Box` 자체의 padding은 앵커에서 빠지므로 여백은 안의 요소에 준다.
 *
 * 스스로 닫지 않고 [onDismissRequest]로 요청만 한다. 닫으려면 그 안에서 [visible]을 동기로 `false`로 바꾼다.
 * 바꾸지 않으면 거부한 것으로 보고 열린 채 남는다. 단, [PushlogDismissReason.PARENT_CLOSED]는 거부할 수 없다.
 * 이때도 [visible]을 `false`로 바꾼다. 바꾸지 않으면 감싼 오버레이를 다시 열 때 함께 열린다.
 *
 * 퇴장 모션 중에도 내용은 조합된다. 보여 주던 내용은 [visible]과 함께 비우지 말고 [onExited]에서 비운다.
 * [onExited]는 창이 사라진 뒤 한 번 불린다. 호출하는 화면이 조합에서 빠져 창이 사라지면 불리지 않는다.
 *
 * [title]이나 [contentDescription] 중 하나는 있어야 하고, [description]은 [title]과 함께만 쓴다. [visible]이 `true`일 때만 확인하고 어기면 예외를 던진다.
 *
 * [placement] 쪽에 자리가 모자라면 반대쪽으로 뒤집히고, 양쪽 모두 좁으면 앵커 위로 겹친다.
 * 너비는 320dp와 480dp 사이에서 내용에 맞춘다. 내용이나 [footer]에 `fillMaxWidth`가 있으면 480dp까지 넓어진다. 창이 좁으면 그만큼 줄어든다.
 * [placement]가 앵커 옆(`START`, `END`)이면 앵커 옆에 남은 자리에도 맞춰 줄어들고, 320dp 아래로는 줄지 않고 앵커 위로 겹친다.
 * [modifier]로 준 너비도 이 범위 안에서만 듣는다. 320dp보다 좁게나 480dp보다 넓게는 만들 수 없다.
 * 낮은 창에서 키보드까지 올라와 자리가 모자라면 헤더와 본문을 먼저 남기고 [footer]는 키보드를 내릴 때까지 가려질 수 있다.
 * popover보다 좁은 [footer]는 자기 너비 안에서 정렬되므로 `fillMaxWidth`를 쓴다.
 *
 * 넘치지 않는 본문 아래에는 여백이 없다. [footer] 없이 쓸 때 더 띄우려면 [bodyPadding]으로 준다.
 * 본문은 위아래 끝에서 내용을 자른다. 맨 위나 맨 아래에 누르는 요소를 두면 키보드 포커스 고리가 잘리므로 [bodyPadding]의 위아래에 4dp 이상 준다.
 * 내용에 `LazyColumn`처럼 스스로 스크롤하는 것을 넣으면 그 상태를 [bodyScrollableState]로 넘긴다. popover는 스크롤을 붙이지 않는다.
 * 이때는 넘친 본문 끝에 더하던 48dp 여백도 붙지 않으므로 목록의 `contentPadding`으로 준다. 없으면 마지막 줄이 푸터나 아래 모서리에 붙는다.
 * 줄이나 목록에는 `fillMaxWidth`를 준다. 목록의 너비는 지금 보이는 줄에 맞춰지므로, 없으면 스크롤하는 동안 popover의 너비가 바뀐다.
 */
@Composable
fun PushlogPopover(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    modifier: Modifier = Modifier,
    placement: PushlogPlacement = PushlogPlacement.BOTTOM,
    title: String? = null,
    description: String? = null,
    contentDescription: String? = null,
    showCloseButton: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    bodyPadding: PaddingValues = PushlogPopoverDefaults.BodyPadding,
    bodyScrollableState: ScrollableState? = null,
    onExited: (() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    require(!visible || description == null || title != null) { "description requires title" }
    val paneTitle = overlayPaneTitle(visible, title ?: contentDescription)
    val dimension = PushlogTheme.dimension
    AnchorLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        placement = placement,
        gutter = dimension.x2,
        overflowPadding = dimension.x4,
        width = Width,
        maxHeight = MaxHeight,
        // 큰 글자에서도 헤더와 푸터 사이에 본문이 남게 글자와 함께 키운다.
        minHeightWhenCramped = MinHeightWhenCramped * LocalDensity.current.fontScale.coerceAtLeast(1f),
        motion = popoverMotion(),
        hiddenScale = HIDDEN_SCALE,
        dismissOnOutsideTap = dismissOnOutsideTap,
        onExited = onExited,
    ) { state ->
        OverlayPanel(
            state = state,
            paneTitle = paneTitle,
            onClose = { onDismissRequest(PushlogDismissReason.CLOSE_BUTTON) },
            showCloseButton = showCloseButton,
            hasTitle = title != null,
            closeIconTop = CloseIconTop,
            header = {
                when {
                    title != null ->
                        OverlayHeader(
                            title = title,
                            description = description,
                            titleStyle = PushlogTheme.typography.t7Bold,
                            descriptionStyle = PushlogTheme.typography.t4Regular,
                            avoidsCloseButton = showCloseButton,
                        )
                    showCloseButton -> OverlayCloseButtonSpace(CloseIconTop)
                }
            },
            body = { OverlayPanelBody(bodyPadding, bodyScrollableState, hasHeader = title != null || showCloseButton, content) },
            footer = { if (footer != null) OverlayPanelFooter(footer) },
            modifier = modifier,
            shadow = Modifier.pushlogShadow(PushlogTheme.shadow.s3, RoundedCornerShape(PushlogTheme.radius.r5)),
        )
    }
}

@Composable
private fun popoverMotion(): ModalMotion {
    val duration = PushlogTheme.motion.duration
    val timing = PushlogTheme.motion.timingFunction
    val enter = tween<Float>(duration.d3, easing = timing.enter)
    val exit = tween<Float>(duration.d2, easing = timing.exit)
    return ModalMotion(scrimEnter = enter, scrimExit = exit, contentEnter = enter, contentExit = exit)
}
