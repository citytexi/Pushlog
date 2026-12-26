package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayer
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalMotion
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPaneTitle
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

private val SnapPointCounts = 2..3

/**
 * 화면 아래에서 올라오는 모달 시트. 헤더와 [footer]는 고정이고 [content]만 스크롤한다.
 *
 * 스스로 닫지 않고 [onDismissRequest]로 요청만 한다. 닫으려면 그 안에서 [visible]을 동기로 `false`로 바꾼다.
 * 바꾸지 않으면 거부한 것으로 보고 열린 채 남는다. 단, [PushlogDismissReason.PARENT_CLOSED]는 거부할 수 없다.
 * 이때도 [visible]을 `false`로 바꾼다. 바꾸지 않으면 감싼 오버레이를 다시 열 때 함께 열린다.
 *
 * 퇴장 모션 중에도 내용은 조합된다. 보여 주던 내용은 [visible]과 함께 비우지 말고 [onExited]에서 비운다.
 * [onExited]는 창이 사라진 뒤 한 번 불린다. 호출하는 화면이 조합에서 빠져 창이 사라지면 불리지 않는다.
 *
 * [title]이나 [contentDescription] 중 하나는 있어야 하고, [description]은 [title]과 함께만 쓴다. [visible]이 `true`일 때만 확인하고 어기면 예외를 던진다.
 * [title]이 없으면 헤더를 그리지 않고 손잡이와 닫기 버튼이 내용 위에 겹친다. 겹치지 않게 하려면 [bodyPadding]으로 비운다.
 *
 * 본문은 위아래 끝에서 내용을 자른다. 맨 위나 맨 아래에 누르는 요소를 두면 키보드 포커스 고리가 잘리므로 [bodyPadding]의 위아래에 4dp 이상 준다.
 * 내용에 `LazyColumn`처럼 스스로 스크롤하는 것을 넣으면 그 상태를 [bodyScrollableState]로 넘긴다. 시트는 스크롤을 붙이지 않는다.
 * 키보드와 내비게이션 바만큼의 아래 여백은 시트가 준다. 낮은 창에서 키보드까지 올라와 자리가 모자라면 [footer]가 키보드 뒤로 내려간다.
 *
 * 시트 어디서나 아래로 끌어 닫는다. 본문은 맨 위에 있을 때만 시트를 움직인다.
 * 폼이나 결제처럼 실수로 닫히면 안 되는 시트는 [dismissOnDrag]를 끈다. 뒤로 가기는 여전히 요청을 보낸다.
 *
 * [snapPoints]를 주면 시트가 그 높이들에서 멈추고 가장 낮은 자리로 열린다. 2~3개를 순서와 상관없이 주고 [showHandle]을 켠다.
 * [visible]이 `true`일 때만 확인하고 어기면 예외를 던진다. 높이는 창의 90%와 상태 바 아래까지로 줄어든다.
 * 시트의 높이는 내용과 상관없이 가장 높은 자리의 높이이고 낮은 자리에서는 아래쪽이 창 밖에 있다. 그래서 첫 자리에서는 [footer]와 본문 끝이 보이지 않는다.
 * 키보드가 있는 동안은 자리와 상관없이 다 펼친다. [snapPoints]가 있으면 [dismissOnDrag]를 꺼도 자리 사이는 끌 수 있고, 끌어서 닫을 수만 없다.
 *
 * 뒤 화면은 [fadeFromIndex] 자리부터 다 어둡고, 바로 아래 자리로 내려가며 투명해진다. 번호는 정렬하기 전 [snapPoints]의 것이다.
 * [snapPoints]에 있는 번호여야 하고 [snapPoints]가 없으면 0이다. 어기면 예외를 던지므로 자리 수를 바꿀 때는 둘을 같은 조합에서 바꾼다.
 * [fadeFromIndex] 자리보다 낮은 자리가 없으면 그 아래로, 곧 닫히는 쪽으로 끌 때 옅어진다.
 * 투명해도 모달이라 뒤 화면은 눌리지 않는다. 누르면 [PushlogDismissReason.OUTSIDE]를 보낸다.
 */
@Composable
fun PushlogBottomSheet(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
    contentDescription: String? = null,
    headerAlign: PushlogBottomSheetHeaderAlign = PushlogBottomSheetHeaderAlign.LEFT,
    showHandle: Boolean = false,
    showCloseButton: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    dismissOnDrag: Boolean = true,
    snapPoints: List<PushlogSheetSnapPoint>? = null,
    fadeFromIndex: Int = 0,
    bodyPadding: PaddingValues = PushlogBottomSheetDefaults.BodyPadding,
    bodyScrollableState: ScrollableState? = null,
    onExited: (() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    require(!visible || description == null || title != null) { "description requires title" }
    if (visible) requireSnapPoints(snapPoints, fadeFromIndex, showHandle)
    val shownSnapPoints = lastShown(visible, snapPoints)
    val shownFadeFromIndex = lastShown(visible, fadeFromIndex)
    val paneTitle = overlayPaneTitle(visible, title ?: contentDescription)
    val motion = sheetMotion()
    // 끌기 상태는 창 안에서 만들고 scrim은 창과 함께 그려진다. 여기서는 잇기만 하고 그리기에서만 읽는다.
    var drag by remember { mutableStateOf<SheetDragState?>(null) }
    ModalLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        motion = motion,
        dismissOnOutsideTap = dismissOnOutsideTap,
        onExited = onExited,
        scrimFade = { drag?.scrimFade ?: 1f },
    ) { state ->
        val dragInput =
            rememberSheetDragInput(
                layer = state,
                canDrag = dismissOnDrag || shownSnapPoints != null,
                canDismiss = dismissOnDrag,
                moveSpec = motion.contentEnter,
                onDismiss = { onDismissRequest(PushlogDismissReason.DRAG) },
            )
        DisposableEffect(dragInput) {
            drag = dragInput.drag
            onDispose { drag = null }
        }
        BottomSheetSurface(
            state = state,
            dragInput = dragInput,
            paneTitle = paneTitle,
            onClose = { onDismissRequest(PushlogDismissReason.CLOSE_BUTTON) },
            showHandle = showHandle,
            showCloseButton = showCloseButton,
            snapPoints = shownSnapPoints,
            fadeFromIndex = shownFadeFromIndex,
            cornerRadius = PushlogTheme.radius.r6,
            header = { if (title != null) BottomSheetHeader(title, description, headerAlign, showCloseButton) },
            body = { BottomSheetBody(bodyPadding, bodyScrollableState, content) },
            footer = { if (footer != null) BottomSheetFooter(footer) },
            modifier = modifier,
        )
    }
}

internal fun requireSnapPoints(
    snapPoints: List<PushlogSheetSnapPoint>?,
    fadeFromIndex: Int,
    showHandle: Boolean,
) {
    if (snapPoints == null) {
        require(fadeFromIndex == 0) { "fadeFromIndex requires snapPoints" }
        return
    }
    require(snapPoints.size in SnapPointCounts) { "snapPoints needs 2 or 3 points but has ${snapPoints.size}" }
    require(showHandle) { "snapPoints requires showHandle" }
    require(fadeFromIndex in snapPoints.indices) { "fadeFromIndex $fadeFromIndex is out of ${snapPoints.indices}" }
    snapPoints.forEach { point ->
        // NaN은 모든 비교가 거짓이라 여기서 걸린다.
        val isValid =
            when (point) {
                is PushlogSheetSnapPoint.Fraction -> point.value > 0f && point.value <= 1f
                is PushlogSheetSnapPoint.Height -> point.value.value > 0f
            }
        require(isValid) { "invalid snap point $point" }
    }
}

/** 닫혀 있거나 퇴장 중이면 마지막으로 보여 준 값. 호출하는 쪽이 [visible]과 함께 비워도 퇴장하는 시트의 높이가 바뀌지 않는다. */
@Composable
private fun <T> lastShown(
    visible: Boolean,
    value: T,
): T {
    var last by remember { mutableStateOf(value) }
    if (!visible) return last
    SideEffect { last = value }
    return value
}

@Composable
private fun sheetMotion(): ModalMotion {
    val duration = PushlogTheme.motion.duration
    val timing = PushlogTheme.motion.timingFunction
    return ModalMotion(
        scrimEnter = tween(duration.d6, easing = timing.enter),
        scrimExit = tween(duration.d4, easing = timing.exit),
        contentEnter = tween(duration.d6, easing = timing.enterExpressive),
        contentExit = tween(duration.d4, easing = timing.exit),
    )
}
