package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayCloseButtonSpace
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayHeader
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayPanel
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayPanelBody
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayPanelFooter
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPaneTitle
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED dialog 정의의 창 너비와 높이에 대한 비율. 토큰이 없다.
private const val WIDTH_FRACTION = 0.9f
private const val HEIGHT_FRACTION = 0.8f

/**
 * 창 가운데에 놓이는 모달 오버레이. 헤더와 [footer]는 고정이고 [content]만 스크롤한다.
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
 * 너비는 [size]와 창 너비로 정한다. 내용이 짧아도 줄지 않고 [modifier]로 바꿀 수 없다.
 * 높이는 내용에 맞추고 창 높이의 80%까지만 커진다. 키보드가 올라와 겹치면 겹친 만큼 위로 밀리고, 그래도 모자라면 줄어든다.
 * 낮은 창에서 키보드까지 올라와 자리가 모자라면 헤더와 본문을 먼저 남기고 [footer]는 키보드를 내릴 때까지 가려질 수 있다.
 *
 * 넘치지 않는 본문 아래에는 여백이 없다. [footer] 없이 쓸 때 더 띄우려면 [bodyPadding]으로 준다.
 * [title]도 닫기 버튼도 없으면 본문이 위 끝에서 시작한다. 이때 위 여백도 [bodyPadding]으로 준다.
 * 본문은 위아래 끝에서 내용을 자른다. 맨 위나 맨 아래에 누르는 요소를 두면 키보드 포커스 고리가 잘리므로 [bodyPadding]의 위아래에 4dp 이상 준다.
 * 내용에 `LazyColumn`처럼 스스로 스크롤하는 것을 넣으면 그 상태를 [bodyScrollableState]로 넘긴다. dialog는 스크롤을 붙이지 않는다.
 * 이때는 넘친 본문 끝에 더하던 48dp 여백도 붙지 않으므로 목록의 `contentPadding`으로 준다. 없으면 마지막 줄이 푸터나 아래 모서리에 붙는다.
 */
@Composable
fun PushlogDialog(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    modifier: Modifier = Modifier,
    size: PushlogDialogSize = PushlogDialogSize.MEDIUM,
    title: String? = null,
    description: String? = null,
    contentDescription: String? = null,
    showCloseButton: Boolean = true,
    dismissOnOutsideTap: Boolean = true,
    bodyPadding: PaddingValues = PushlogDialogDefaults.BodyPadding,
    bodyScrollableState: ScrollableState? = null,
    onExited: (() -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    require(!visible || description == null || title != null) { "description requires title" }
    val paneTitle = overlayPaneTitle(visible, title ?: contentDescription)
    val closeIconTop = PushlogTheme.dimension.x7
    DialogLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        dismissOnOutsideTap = dismissOnOutsideTap,
        onExited = onExited,
        maxWidth = size.maxWidth(),
        widthFraction = WIDTH_FRACTION,
        marginX = 0.dp,
        heightFraction = HEIGHT_FRACTION,
    ) { state ->
        OverlayPanel(
            state = state,
            paneTitle = paneTitle,
            onClose = { onDismissRequest(PushlogDismissReason.CLOSE_BUTTON) },
            showCloseButton = showCloseButton,
            hasTitle = title != null,
            closeIconTop = closeIconTop,
            header = {
                when {
                    title != null ->
                        OverlayHeader(
                            title = title,
                            description = description,
                            titleStyle = PushlogTheme.typography.t8Bold,
                            descriptionStyle = PushlogTheme.typography.t5Regular,
                            avoidsCloseButton = showCloseButton,
                        )
                    showCloseButton -> OverlayCloseButtonSpace(closeIconTop)
                }
            },
            body = { OverlayPanelBody(bodyPadding, bodyScrollableState, hasHeader = title != null || showCloseButton, content) },
            footer = { if (footer != null) OverlayPanelFooter(footer) },
            modifier = modifier,
        )
    }
}
