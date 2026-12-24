package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.citytexi.pushlog.core.designsystem.R
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.BottomSheetBody
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.BottomSheetSurface
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.SheetDragState
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.rememberSheetDragInput
import com.citytexi.pushlog.core.designsystem.component.button.ActionLabelButton
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonSize
import com.citytexi.pushlog.core.designsystem.component.button.PushlogActionButtonVariant
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayer
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalMotion
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPaneTitle
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 화면 아래에서 올라오는 메뉴. 항목을 그룹으로 묶어 보여 주고, 넘치면 목록만 스크롤한다.
 *
 * 스스로 닫지 않는다. 항목을 누르면 [PushlogMenuSheetItem.onClick]만 부르고, 그 밖에는 [onDismissRequest]로 요청만 한다.
 * 닫으려면 그 안에서 [visible]을 동기로 `false`로 바꾼다. 바꾸지 않으면 열린 채 남는다.
 * 단, [PushlogDismissReason.PARENT_CLOSED]는 거부할 수 없다. 이때도 [visible]을 `false`로 바꾼다.
 * 항목 탭과 닫기 요청은 한 프레임에 먼저 온 하나만 나간다.
 *
 * 퇴장 모션 중에도 내용은 조합된다. [groups]는 [visible]과 함께 비우지 말고 [onExited]에서 비운다.
 * [onExited]는 창이 사라진 뒤 한 번 불린다. 호출하는 화면이 조합에서 빠져 창이 사라지면 불리지 않는다.
 *
 * [title]이나 [contentDescription] 중 하나는 있어야 하고, [description]은 [title]과 함께만 쓴다. [visible]이 `true`일 때만 확인하고 어기면 예외를 던진다.
 *
 * 항목 하나라도 아이콘이 있으면 모두 시작 쪽으로, 하나도 없으면 모두 가운데로 맞춘다.
 * 아이콘 있는 항목과 없는 항목을 섞지 않는다. 항목의 설명은 아이콘이 있는 메뉴에만 쓴다.
 * 전체 항목이 3개 이상일 때 그룹으로 나누고, 그룹은 3개까지 두는 것을 권한다.
 *
 * [showCloseButton]이 `false`여도 스크린 리더로는 닫을 수 있고 [PushlogDismissReason.CLOSE_BUTTON]을 보낸다.
 */
@Composable
fun PushlogMenuSheet(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    groups: List<PushlogMenuSheetGroup>,
    modifier: Modifier = Modifier,
    title: String? = null,
    description: String? = null,
    contentDescription: String? = null,
    showCloseButton: Boolean = false,
    dismissOnOutsideTap: Boolean = true,
    onExited: (() -> Unit)? = null,
) {
    require(!visible || description == null || title != null) { "description requires title" }
    val paneTitle = overlayPaneTitle(visible, title ?: contentDescription)
    val motion = menuSheetMotion()
    val onClose = { onDismissRequest(PushlogDismissReason.CLOSE_BUTTON) }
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
                canDrag = true,
                canDismiss = true,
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
            onClose = onClose,
            showHandle = true,
            // 바텀시트의 X 버튼이다. menu-sheet의 닫기 버튼은 푸터에 있다.
            showCloseButton = false,
            snapPoints = null,
            fadeFromIndex = 0,
            cornerRadius = PushlogTheme.radius.r5,
            header = { MenuSheetHeader(title, description) },
            body = { MenuSheetList(groups, onItemClick = { item -> state.request(item.onClick) }) },
            footer = { MenuSheetFooter(showCloseButton, onClose = { state.request(onClose) }) },
            modifier = modifier,
            // 기본값은 제목이 없을 때 첫 항목의 위쪽을 덮는다.
            handleTouchBottom = PushlogTheme.dimension.x6,
        )
    }
}

@Composable
private fun MenuSheetList(
    groups: List<PushlogMenuSheetGroup>,
    onItemClick: (PushlogMenuSheetItem) -> Unit,
) {
    val dimension = PushlogTheme.dimension
    val alignStart = groups.any { group -> group.items.any { it.prefixIcon != null } }
    BottomSheetBody(PaddingValues(horizontal = dimension.spacingX.globalGutter), scrollableState = null) {
        Column(verticalArrangement = Arrangement.spacedBy(dimension.x2Half)) {
            groups.filter { it.items.isNotEmpty() }.forEach { group ->
                Column {
                    group.items.forEachIndexed { index, item ->
                        MenuSheetItemRow(
                            item = item,
                            alignStart = alignStart,
                            isFirst = index == 0,
                            isLast = index == group.items.lastIndex,
                            onClick = { onItemClick(item) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuSheetFooter(
    showCloseButton: Boolean,
    onClose: () -> Unit,
) {
    val dimension = PushlogTheme.dimension
    if (!showCloseButton) {
        Spacer(Modifier.height(dimension.x4))
        return
    }
    val gutter = dimension.spacingX.globalGutter
    val variant = PushlogActionButtonVariant.NEUTRAL_WEAK
    Box(Modifier.padding(start = gutter, top = dimension.x2Half, end = gutter, bottom = dimension.x4)) {
        ActionLabelButton(
            text = stringResource(R.string.designsystem_close),
            onClick = onClose,
            contentColor = variant.contentColor(enabled = true),
            modifier = Modifier.fillMaxWidth(),
            variant = variant,
            size = PushlogActionButtonSize.LARGE,
            labelStyle = PushlogTheme.typography.t5Medium,
        )
    }
}

@Composable
private fun menuSheetMotion(): ModalMotion {
    val duration = PushlogTheme.motion.duration
    val timing = PushlogTheme.motion.timingFunction
    return ModalMotion(
        scrimEnter = tween(duration.d2, easing = timing.enter),
        scrimExit = tween(duration.d2, easing = timing.exit),
        contentEnter = tween(duration.d6, easing = timing.enterExpressive),
        contentExit = tween(duration.d4, easing = timing.exit),
    )
}
