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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 모달 레이어의 창 수명과 입장·퇴장 진행값. */
@Stable
internal class ModalLayerState(
    initiallyShown: Boolean,
) {
    private val content = Animatable(if (initiallyShown) 1f else 0f)
    private val scrim = Animatable(if (initiallyShown) 1f else 0f)
    private var childCount by mutableIntStateOf(0)
    private var isExiting by mutableStateOf(false)

    /** 0이면 닫힘, 1이면 열림. 매 프레임 바뀌므로 배치·그리기에서만 읽는다. */
    val progress: Float get() = content.value

    /** scrim의 진행값. [progress]와 시간·곡선이 다르다. 배치·그리기에서만 읽는다. */
    val scrimProgress: Float get() = scrim.value

    /** 퇴장 중이면 false. 이때는 입력도 닫기 요청도 받지 않는다. */
    val acceptsInput: Boolean get() = !isExiting

    /** 창이 있으면 true. 퇴장이 끝날 때까지 유지된다. */
    var isShown by mutableStateOf(initiallyShown)
        private set

    fun open() {
        isShown = true
        isExiting = false
    }

    /** 열려 있던 레이어가 닫히기 시작했으면 true. 이미 퇴장 중이거나 열린 적이 없으면 false. */
    fun beginExit(): Boolean {
        if (!isShown || isExiting) return false
        isExiting = true
        return true
    }

    /**
     * 창이 사라진 뒤 부른다. 퇴장이 끝났으면 true.
     * [isExiting]은 여기서 되돌린다. [exit]에서 되돌리면 창이 사라지기 전 한 프레임 동안 입력을 다시 받는다.
     */
    fun onWindowRemoved(): Boolean {
        if (isShown) return false
        isExiting = false
        return true
    }

    fun addChild() {
        childCount++
    }

    fun removeChild() {
        childCount--
    }

    suspend fun enter(
        motion: ModalMotion,
        reduceMotion: Boolean,
    ) = moveTo(1f, motion.contentEnter, motion.scrimEnter, reduceMotion)

    /** 자식의 창은 이 창의 조합 안에 있다. 먼저 사라지면 자식의 퇴장이 끊기므로 자식을 기다린다. */
    suspend fun exit(
        motion: ModalMotion,
        reduceMotion: Boolean,
    ) {
        moveTo(0f, motion.contentExit, motion.scrimExit, reduceMotion)
        snapshotFlow { childCount }.first { it == 0 }
        isShown = false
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
