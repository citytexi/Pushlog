package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.citytexi.pushlog.core.designsystem.component.pressable.ReduceMotion
import com.citytexi.pushlog.core.designsystem.component.pressable.pushlogInputBlocker

/** 창 안에서 부른다. 입장·퇴장 모션을 돌리고 `LocalModalLayer`와 [locals]를 준다. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun OverlayWindowContent(
    state: ModalLayerState,
    visible: Boolean,
    motion: ModalMotion,
    locals: OverlayLocals,
    content: @Composable () -> Unit,
) {
    MotionEffect(state, visible, motion)
    CompositionLocalProvider(
        LocalModalLayer provides state,
        LocalDensity provides locals.density,
        LocalBringIntoViewSpec provides locals.bringIntoViewSpec,
        content = content,
    )
}

/**
 * [acceptsInput]이 `false`면 접근성 서비스의 입력을, [blocksPointer]가 `true`를 돌려주면 포인터를 막는다. 키는 [overlayPane]이 막는다.
 * 둘은 다를 수 있다. 접근성 조작은 받으면서 포인터만 막을 때 [blocksPointer]를 준다.
 * 접근성은 의미 정보를 지워서 막는다. hideFromAccessibility나 뷰의 importantForAccessibility로 숨기면
 * 서비스가 받아 둔 노드에 보내는 동작은 그대로 실행된다.
 */
internal fun Modifier.ignoreInputUnless(
    acceptsInput: Boolean,
    blocksPointer: () -> Boolean = { !acceptsInput },
): Modifier =
    pushlogInputBlocker(blocksPointer)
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
