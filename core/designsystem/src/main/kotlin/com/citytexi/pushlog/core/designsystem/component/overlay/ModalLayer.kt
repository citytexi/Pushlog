package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 전체 화면 `Dialog` 창에 scrim과 [content]를 그리는 모달 오버레이의 바탕. 결정은 ADR-0013에 있다.
 *
 * 스스로 닫지 않고 [onDismissRequest]로 요청만 한다. 호출하는 쪽은 그 안에서 [visible]을 동기로 바꾼다.
 * 바꾸지 않으면 거부한 것으로 보고 열린 채 남는다. 단, [PushlogDismissReason.PARENT_CLOSED]는 거부할 수 없다.
 * 이때도 [visible]을 `false`로 바꾼다. 바꾸지 않으면 감싼 오버레이를 다시 열 때 함께 열린다.
 *
 * 연 뒤 입장 모션의 끝과 300ms 가운데 늦은 쪽까지 포인터 입력을 받지 않는다. 여는 버튼을 두 번 눌렀을 때 두 번째 탭이 막 열린 내용이나 바깥에 닿지 않게 한다.
 * 처음부터 열린 상태로 조합돼도 300ms 동안 막는다. 이때도 뒤로 가기, 키, 접근성 조작은 받는다.
 *
 * 퇴장 중에도 [content]는 조합되지만 입력을 받지 않고 의미 정보 트리에서 빠진다. 보여 주던 내용은 [visible]과 함께 비우지 말고 [onExited]에서 비운다.
 * [onExited]는 창이 사라진 뒤 한 번 불린다. 호출하는 화면이 조합에서 빠져 창이 사라지면 불리지 않는다.
 *
 * [content]는 [overlayPane]을 단 묶음 하나를 둔다. [scrimFade]는 scrim 투명도에 곱하는 값이고 그리기에서만 읽는다.
 * [showScrim]이 `false`면 scrim을 그리지 않는다. 바깥 탭은 그대로 받는다.
 *
 * [hostContent]는 창이 있는 동안 창 안이 아니라 이 함수를 부른 자리에 조합된다. 그동안 부모의 자식이 늘어나므로
 * 앵커를 감싼 `Box` 안에서 부른다. `spacedBy`를 쓰는 `Row`나 `Column`에서 바로 부르면 간격이 하나 더 생긴다.
 */
@Composable
internal fun ModalLayer(
    visible: Boolean,
    onDismissRequest: (PushlogDismissReason) -> Unit,
    motion: ModalMotion,
    dismissOnOutsideTap: Boolean,
    onExited: (() -> Unit)?,
    scrimFade: () -> Float = { 1f },
    showScrim: Boolean = true,
    hostContent: @Composable () -> Unit = {},
    content: @Composable BoxScope.(ModalLayerState) -> Unit,
) {
    OverlayLifecycle(visible, onDismissRequest, onExited, hostContent) { state, effectiveVisible, onRequest ->
        ModalWindow(
            state = state,
            visible = effectiveVisible,
            motion = motion,
            onRequest = onRequest,
            dismissOnOutsideTap = dismissOnOutsideTap,
            scrimFade = scrimFade,
            showScrim = showScrim,
            content = content,
        )
    }
}

@Composable
private fun ModalWindow(
    state: ModalLayerState,
    visible: Boolean,
    motion: ModalMotion,
    onRequest: (PushlogDismissReason) -> Unit,
    dismissOnOutsideTap: Boolean,
    scrimFade: () -> Float,
    showScrim: Boolean,
    content: @Composable BoxScope.(ModalLayerState) -> Unit,
) {
    val hostWindow = LocalView.current.hostWindow()
    val locals = currentOverlayLocals()
    Dialog(onDismissRequest = { onRequest(PushlogDismissReason.BACK) }, properties = FullScreenProperties) {
        OverlayWindowEffect(hostWindow)
        OverlayWindowContent(state, visible, motion, locals) {
            Box(
                Modifier
                    .fillMaxSize()
                    .ignoreInputUnless(state.acceptsInput, blocksPointer = { !state.acceptsInput || !state.isEntered })
                    .leaveCloseKeysToDialog(LocalView.current),
            ) {
                val scrimColor = PushlogTheme.color.bg.overlay
                Box(
                    Modifier
                        .matchParentSize()
                        .drawBehind { if (showScrim) drawRect(scrimColor, alpha = state.scrimProgress * scrimFade()) }
                        .pushlogTapPositionArea(
                            enabled = state.acceptsInput,
                            onTap = { if (dismissOnOutsideTap) onRequest(PushlogDismissReason.OUTSIDE) },
                        ),
                )
                content(state)
            }
        }
    }
}

// 창이 화면 전체라 바깥이 없다. 바깥 탭은 scrim이 받는다.
private val FullScreenProperties =
    DialogProperties(
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
    )
