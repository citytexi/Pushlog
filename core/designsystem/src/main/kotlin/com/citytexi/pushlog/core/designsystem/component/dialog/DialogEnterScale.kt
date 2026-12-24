package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.compose.ui.util.lerp

// SEED dialog·alert-dialog 정의의 입장 배율. 토큰이 없다.
private const val ENTER_SCALE = 1.3f

/**
 * 진행값에서 내용의 배율을 계산한다. 입장은 1까지 줄이고 퇴장은 마지막 배율에 멈춘다. 퇴장 중 다시 열면 멈춘 배율에서 잇는다.
 * 방향이 바뀐 것을 스스로 알아내므로 그리기 단계에서 부른다. 조합이나 effect에서 부르면 한 프레임 늦다.
 * 그리기에서 쓰므로 snapshot 상태를 두지 않는다. 창 안에 `remember`한다. 밖에 두면 두 번째로 열 때 입장 배율에서 시작하지 않는다.
 */
internal class DialogEnterScale {
    private var startScale = ENTER_SCALE
    private var startProgress = 0f
    private var lastScale = ENTER_SCALE
    private var lastEntering: Boolean? = null

    fun next(
        progress: Float,
        entering: Boolean,
    ): Float {
        val isFirst = lastEntering == null
        if (!isFirst && lastEntering != entering) {
            startScale = lastScale
            startProgress = progress
        }
        lastEntering = entering
        // 첫 호출은 퇴장이어도 계산한다. 열린 채 시작해 바로 닫힌 dialog가 입장 배율로 튀지 않는다.
        if (isFirst || entering) lastScale = enterScale(progress)
        return lastScale
    }

    private fun enterScale(progress: Float): Float =
        if (startProgress >= 1f) {
            1f
        } else {
            lerp(startScale, 1f, ((progress - startProgress) / (1f - startProgress)).coerceIn(0f, 1f))
        }
}
