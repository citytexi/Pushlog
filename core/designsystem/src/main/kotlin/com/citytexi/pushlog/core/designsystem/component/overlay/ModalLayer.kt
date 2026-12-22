package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogInputBlocker
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogTapPositionArea
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme

/**
 * 전체 화면 `Dialog` 창에 scrim과 [content]를 그리는 모달 오버레이의 바탕. 결정은 ADR-0013에 있다.
 *
 * 스스로 닫지 않고 [onDismissRequest]로 요청만 한다. 호출하는 쪽은 그 안에서 [visible]을 동기로 바꾼다.
 * 바꾸지 않으면 거부한 것으로 보고 열린 채 남는다. 단, [PushlogDismissReason.PARENT_CLOSED]는 거부할 수 없다.
 * 이때도 [visible]을 `false`로 바꾼다. 바꾸지 않으면 감싼 오버레이를 다시 열 때 함께 열린다.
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
    val parent = LocalModalLayer.current
    val effectiveVisible = visible && parent?.acceptsInput != false
    val state = remember { ModalLayerState(initiallyShown = effectiveVisible) }
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    // 창을 없애는 조합에서 콜백이 바뀌어도 새 것을 부르도록 창과 함께 사라지지 않는 자리에 둔다.
    val currentOnExited = rememberUpdatedState(onExited)

    SideEffect { if (effectiveVisible) state.open() else state.beginExit() }
    val closedByParent = visible && !effectiveVisible
    DisposableEffect(closedByParent) {
        // 부모와 자식을 같은 프레임에 다시 열면 자식의 조합은 아직 닫히는 부모를 본다. 부모의 open이 끝난 지금 다시 확인한다.
        if (closedByParent && parent?.acceptsInput == false) currentOnDismissRequest(PushlogDismissReason.PARENT_CLOSED)
        onDispose {}
    }

    // effectiveVisible이 바뀐 조합에서 바로 창을 만든다. isShown만 보면 한 프레임 늦다.
    if (effectiveVisible || state.isShown) {
        // 정리는 선언의 역순이다. ModalWindow보다 먼저 선언해야 onExited가 창이 사라진 뒤에 불린다.
        WindowRemovedEffect(state, parent, currentOnExited)
        RequestHandledEffect(state)
        hostContent()
        ModalWindow(
            state = state,
            visible = effectiveVisible,
            motion = motion,
            onRequest = { reason -> state.request { currentOnDismissRequest(reason) } },
            dismissOnOutsideTap = dismissOnOutsideTap,
            scrimFade = scrimFade,
            showScrim = showScrim,
            content = content,
        )
    }
}

/** 부모는 등록이 풀릴 때까지 창을 남긴다. 그래서 등록은 [onExited]를 부른 뒤에 푼다. */
@Composable
private fun WindowRemovedEffect(
    state: ModalLayerState,
    parent: ModalLayerState?,
    onExited: State<(() -> Unit)?>,
) {
    DisposableEffect(state, parent) {
        parent?.addChild()
        onDispose {
            // 창이 남아 있어야 할 때 사라졌으면 화면이 조합에서 빠진 것이다.
            if (!state.isShown) onExited.value?.invoke()
            parent?.removeChild()
        }
    }
}

/** 요청으로 바뀐 [ModalLayer]의 visible과 같은 조합에서 끝나므로, 받아들인 요청이면 이미 퇴장 중이다. */
@Composable
private fun RequestHandledEffect(state: ModalLayerState) {
    val sent = state.isRequestSent
    SideEffect { if (sent) state.onRequestHandled() }
}

@OptIn(ExperimentalFoundationApi::class)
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
    // Dialog는 밀도를 창에서 새로 읽는다. 바깥에서 덮어쓴 밀도와 글자 크기를 잃지 않게 다시 준다.
    val density = LocalDensity.current
    val bringIntoViewSpec = LocalBringIntoViewSpec.current.withoutFog()
    Dialog(onDismissRequest = { onRequest(PushlogDismissReason.BACK) }, properties = FullScreenProperties) {
        OverlayWindowEffect(hostWindow)
        MotionEffect(state, visible, motion)
        CompositionLocalProvider(
            LocalModalLayer provides state,
            LocalDensity provides density,
            LocalBringIntoViewSpec provides bringIntoViewSpec,
        ) {
            Box(Modifier.fillMaxSize().ignoreInputUnless(state.acceptsInput).leaveCloseKeysToDialog(LocalView.current)) {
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

/**
 * 포인터와 접근성 서비스의 입력을 막는다. 키는 [overlayPane]이 막는다.
 * 접근성은 의미 정보를 지워서 막는다. hideFromAccessibility나 뷰의 importantForAccessibility로 숨기면
 * 서비스가 받아 둔 노드에 보내는 동작은 그대로 실행된다.
 */
private fun Modifier.ignoreInputUnless(acceptsInput: Boolean): Modifier =
    pushlogInputBlocker(blocked = !acceptsInput)
        .then(if (acceptsInput) Modifier else Modifier.clearAndSetSemantics {})

/** 창 안에서 부른다. 밖에서 시작하면 창과 내용을 처음 만드는 긴 프레임만큼 입장 모션의 앞부분이 건너뛰어진다. */
@Composable
private fun MotionEffect(
    state: ModalLayerState,
    visible: Boolean,
    motion: ModalMotion,
) {
    val context = LocalContext.current
    LaunchedEffect(state, visible) {
        val reduceMotion = ReduceMotion.flow(context).value
        if (visible) state.enter(motion, reduceMotion) else state.exit(motion, reduceMotion)
    }
}

// 창이 화면 전체라 바깥이 없다. 바깥 탭은 scrim이 받는다.
private val FullScreenProperties =
    DialogProperties(
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
    )
