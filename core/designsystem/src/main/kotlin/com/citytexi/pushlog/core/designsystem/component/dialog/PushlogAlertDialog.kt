package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.ModalLayerState
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayBody
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPane
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPaneTitle
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

// SEED alert-dialog 정의의 최대 너비. 토큰이 없다.
private val MaxWidth = 272.dp

/**
 * 짧은 글과 버튼 한두 개로 결정을 묻는 모달. 바깥을 눌러도 닫히지 않는다.
 *
 * 스스로 닫지 않고 [onDismissRequest]로 요청만 한다. 닫으려면 그 안에서 [visible]을 동기로 `false`로 바꾼다.
 * 바꾸지 않으면 거부한 것으로 보고 열린 채 남는다. 단, [PushlogDismissReason.PARENT_CLOSED]는 거부할 수 없다.
 * 이때도 [visible]을 `false`로 바꾼다. 바꾸지 않으면 감싼 오버레이를 다시 열 때 함께 열린다.
 *
 * 요청은 이유를 가리지 말고 취소로 처리한다. 뒤로 가기는 [PushlogDismissReason.BACK]을 보내고,
 * 닫기 버튼이 없어도 접근성 닫기가 [PushlogDismissReason.CLOSE_BUTTON]을 보낸다.
 *
 * 버튼의 `onClick`에서도 [visible]을 동기로 `false`로 바꾼다. 이어지는 진행과 오류는 화면이 보인다.
 * 두 버튼과 닫기 요청은 다음 조합까지 하나만 불린다. [visible]을 나중에 바꾸면 그 사이의 두 번째 탭은 막지 못한다.
 * [PushlogAlertDialogPrimaryVariant.CRITICAL]은 무언가를 잃는 동작에만 쓴다.
 *
 * 퇴장 모션 중에도 내용은 조합된다. 보여 주던 내용은 [visible]과 함께 비우지 말고 [onExited]에서 비운다.
 * [onExited]는 창이 사라진 뒤 한 번 불린다. 호출하는 화면이 조합에서 빠져 창이 사라지면 불리지 않는다.
 *
 * 너비는 272dp이고 좁은 창에서만 줄어든다. [modifier]로 바꿀 수 없다.
 * 두 라벨이 나란히 들어가지 않으면 주 버튼을 위로 해서 세로로 놓는다. 창보다 길면 버튼까지 통째로 스크롤한다.
 */
@Composable
fun PushlogAlertDialog(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    description: String,
    primaryButton: PushlogAlertDialogPrimaryButton,
    modifier: Modifier = Modifier,
    title: String? = null,
    secondaryButton: PushlogAlertDialogSecondaryButton? = null,
    onExited: (() -> Unit)? = null,
) {
    val paneTitle = overlayPaneTitle(visible, title ?: description)
    DialogLayer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        dismissOnOutsideTap = false,
        onExited = onExited,
        maxWidth = MaxWidth,
        widthFraction = 1f,
        marginX = PushlogTheme.dimension.x8,
        heightFraction = 1f,
    ) { state ->
        val shape = RoundedCornerShape(PushlogTheme.radius.r5)
        Box(
            modifier
                .overlayPane(state, paneTitle) { onDismissRequest(PushlogDismissReason.CLOSE_BUTTON) }
                .background(PushlogTheme.color.bg.layerFloating, shape)
                // 막지 않으면 빈 곳을 누른 탭이 뒤의 바깥 탭 영역으로 샌다.
                .pushlogTapPositionArea(enabled = true) {}
                .clip(shape),
            propagateMinConstraints = true,
        ) {
            AlertDialogContent(state, title, description, primaryButton, secondaryButton)
        }
    }
}

/** 글과 버튼을 함께 스크롤한다. 버튼을 고정하면 낮은 창과 큰 글자에서 글이 보일 자리가 남지 않는다. */
@Composable
private fun AlertDialogContent(
    state: ModalLayerState,
    title: String?,
    description: String,
    primaryButton: PushlogAlertDialogPrimaryButton,
    secondaryButton: PushlogAlertDialogSecondaryButton?,
) {
    val dimension = PushlogTheme.dimension
    val typography = PushlogTheme.typography
    val color = PushlogTheme.color
    val bleedY = secondaryButton?.variant?.bleedY() ?: 0.dp
    OverlayBody(
        padding = PaddingValues(start = dimension.x5, top = dimension.x5, end = dimension.x5, bottom = dimension.x5 - bleedY),
        scrollableState = null,
        fogHeight = dimension.x5,
        fogColor = color.bg.layerFloating,
    ) {
        if (title != null) {
            Text(
                text = title,
                modifier = Modifier.padding(bottom = dimension.x1Half).semantics { heading() },
                color = color.fg.neutral,
                style = typography.t7Bold,
            )
        }
        Text(text = description, color = color.fg.neutral, style = typography.t5Regular)
        AlertDialogButtons(
            primary = primaryButton,
            secondary = secondaryButton,
            onPress = { state.request(it) },
            modifier = Modifier.padding(top = dimension.x4),
        )
    }
}
