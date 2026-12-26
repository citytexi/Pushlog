package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// 여는 버튼을 두 번 누를 때 두 번째 탭이 오는 시간. 모션이 이보다 짧거나 없어도 이만큼은 기다린다.
private const val MIN_ENTER_NANOS = 300_000_000L

/** 모달 레이어의 창 수명과 입장·퇴장 진행값. */
@Stable
internal class ModalLayerState(
    initiallyShown: Boolean,
) {
    private val content = Animatable(if (initiallyShown) 1f else 0f)
    private val scrim = Animatable(if (initiallyShown) 1f else 0f)
    private var childCount by mutableIntStateOf(0)
    private var isExiting by mutableStateOf(false)

    /** 감싼 레이어. [OverlayLifecycle]이 조합 중에 적는다. effect에서 적으면 겹마다 한 프레임씩 늦는다. */
    var parent by mutableStateOf<ModalLayerState?>(null)

    /** 호출하는 쪽이 준 값. [parent]와 같은 때에 적는다. */
    var visible by mutableStateOf(initiallyShown)

    /** 자신과 모든 조상이 열리도록 요청됐으면 true. [acceptsInput]과 달리 조합이 끝나기를 기다리지 않아 안쪽 레이어가 같은 프레임에 따라온다. */
    val isRequestedOpen: Boolean get() = visible && parent?.isRequestedOpen != false

    /** 닫기 요청을 보냈고 그 답이 아직 조합되지 않았으면 true. */
    var isRequestSent by mutableStateOf(false)
        private set

    /** 0이면 닫힘, 1이면 열림. 매 프레임 바뀌므로 배치·그리기에서만 읽는다. */
    val progress: Float get() = content.value

    /** scrim의 진행값. [progress]와 시간·곡선이 다르다. 배치·그리기에서만 읽는다. */
    val scrimProgress: Float get() = scrim.value

    /** 퇴장이 시작되면 다시 열릴 때까지 false. 이때는 입력도 닫기 요청도 받지 않는다. */
    val acceptsInput: Boolean get() = !isExiting

    /**
     * 입장이 끝났으면 true. 처음부터 열린 상태도 false에서 시작한다. 조건부로 조합한 오버레이도 두 번째 탭을 막아야 한다.
     * [acceptsInput]과 합치지 않는다. 입장 중에도 키와 접근성 조작은 받는다.
     */
    var isEntered by mutableStateOf(false)
        private set

    /** 창이 있으면 true. 퇴장이 끝날 때까지 유지된다. */
    var isShown by mutableStateOf(initiallyShown)
        private set

    fun open() {
        isShown = true
        isExiting = false
    }

    /** 창이 사라진 뒤에도 [open]까지 되돌리지 않는다. 퇴장이 끝나고 창이 사라지기 전 한 프레임에도 입력을 받으면 안 된다. */
    fun beginExit() {
        isExiting = true
    }

    /**
     * 사용자의 닫기 요청은 모두 여기를 거친다. 보냈으면 true.
     * 요청의 답([open]·[beginExit])은 다음 조합에서야 보인다. 그 전에 온 요청은 버려서 [send]가 두 번 불리지 않게 한다.
     */
    fun request(send: () -> Unit): Boolean {
        if (isExiting || isRequestSent) return false
        isRequestSent = true
        send()
        return true
    }

    /** 요청을 보낸 뒤의 조합이 끝나면 부른다. 거부된 요청이 다음 요청을 막지 않게 한다. */
    fun onRequestHandled() {
        isRequestSent = false
    }

    fun addChild() {
        childCount++
    }

    fun removeChild() {
        childCount--
    }

    /** 모션과 [MIN_ENTER_NANOS]가 모두 끝나야 [isEntered]가 된다. 창만 새로 만들어져 다시 불리면 이미 true라 시간을 재지 않는다. */
    suspend fun enter(
        motion: ModalMotion,
        reduceMotion: Boolean,
    ) {
        coroutineScope {
            launch { moveTo(1f, motion.contentEnter, motion.scrimEnter, reduceMotion) }
            if (!isEntered) launch { awaitMinEnterTime() }
        }
        isEntered = true
    }

    /** 자식의 창은 이 창의 조합 안에 있다. 먼저 사라지면 자식의 퇴장이 끊기므로 자식을 기다린다. */
    suspend fun exit(
        motion: ModalMotion,
        reduceMotion: Boolean,
    ) {
        // beginExit에서 내리지 않는다. 바로 다시 열리면 창의 조합이 닫힘을 보지 못해 enter가 다시 돌지 않고, 막힌 채 남는다.
        isEntered = false
        moveTo(0f, motion.contentExit, motion.scrimExit, reduceMotion)
        snapshotFlow { childCount }.first { it == 0 }
        isShown = false
    }

    // delay를 쓰지 않는다. Compose 테스트의 waitForIdle이 delay를 기다리지 않아 그 뒤의 탭이 막힌 화면을 누르게 된다.
    private suspend fun awaitMinEnterTime() {
        val start = withFrameNanos { it }
        while (withFrameNanos { it } - start < MIN_ENTER_NANOS) Unit
    }

    private suspend fun moveTo(
        target: Float,
        contentSpec: AnimationSpec<Float>,
        scrimSpec: AnimationSpec<Float>,
        reduceMotion: Boolean,
    ) = coroutineScope {
        launch { content.moveTo(target, contentSpec, reduceMotion) }
        launch { scrim.moveTo(target, scrimSpec, reduceMotion) }
    }

    private suspend fun Animatable<Float, AnimationVector1D>.moveTo(
        target: Float,
        spec: AnimationSpec<Float>,
        reduceMotion: Boolean,
    ) {
        when {
            value == target -> Unit
            reduceMotion -> snapTo(target)
            else -> animateTo(target, spec)
        }
    }
}

/** 감싼 모달 레이어. 안에서 연 레이어가 자신을 등록하고 부모의 퇴장을 따라간다. */
internal val LocalModalLayer = staticCompositionLocalOf<ModalLayerState?> { null }
