package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch

/**
 * 본문 스크롤과 시트 끌기를 잇는다. 본문을 한 번이라도 스크롤한 터치는 맨 위에 닿아도 시트를 내리지 않는다.
 *
 * 시트는 터치 중에만 움직인다. 페이지 키, 마우스 휠, 접근성 스크롤도 [NestedScrollSource.UserInput]으로 오고
 * 끝을 알리지 않는 것도 있어, 시트를 움직이면 중간에 남는다. 그래서 [onTouchStart]와 [onTouchEnd]를 반드시 불러야 한다.
 *
 * [settle]은 놓은 위치와 속도로 닫을지 정하고, [returnToOpen]은 닫기를 요청하지 않고 열림 자리로 돌린다.
 * [isVisible]이 false면 시트가 닫히는 중이라 둘 다 부르지 않는다.
 */
internal class SheetNestedScroll(
    private val drag: SheetDragState,
    private val enabled: () -> Boolean,
    private val isVisible: () -> Boolean,
    private val settle: suspend (velocity: Float) -> Unit,
    private val returnToOpen: suspend () -> Unit,
) : NestedScrollConnection {
    private var touchCount = 0
    private var isTouchActive = false
    private var bodyScrolled = false

    // 이 터치가 시트를 놓았고 그 뒤로 다시 움직이지 않았다.
    private var isReleased = false

    /** 첫 손가락이 닿을 때 부른다. */
    fun onTouchStart() {
        touchCount++
        isTouchActive = true
        bodyScrolled = false
        isReleased = false
    }

    /**
     * 마지막 손가락이 떨어지거나 터치가 취소되면 부른다.
     *
     * 자식 스크롤은 이 신호보다 늦게 마지막 이동과 [onPreFling]을 보낸다. 두 프레임을 기다려 그때까지는 터치 중으로 본다.
     * 끌던 본문이 사라지면 [onPreFling]이 오지 않는다. 그때 시트가 중간에 남지 않게 여기서 놓는다.
     */
    fun onTouchEnd() {
        // 코루틴 안에서 읽으면 그 전에 시작한 다음 터치를 끝난 터치로 본다.
        val endedTouch = touchCount
        drag.scope.launch {
            repeat(2) { withFrameNanos {} }
            if (touchCount != endedTouch) return@launch
            isTouchActive = false
            if (!isReleased) release(velocity = 0f)
        }
    }

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        val raisesSheet = isFinger(source) && available.y < 0f && drag.offset > 0f
        return if (raisesSheet && enabled()) moveSheet(available.y) else Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (!isFinger(source)) return Offset.Zero
        if (consumed.y != 0f) bodyScrolled = true
        val lowersSheet = available.y > 0f && !bodyScrolled
        return if (lowersSheet && enabled()) moveSheet(available.y) else Offset.Zero
    }

    /** 취소된 끌기도 속도 0으로 여기에 온다. 끄는 도중 [enabled]가 꺼졌으면 닫기를 요청하지 않고 되돌린다. */
    override suspend fun onPreFling(available: Velocity): Velocity = if (isTouchActive && release(available.y)) available else Velocity.Zero

    private fun isFinger(source: NestedScrollSource): Boolean = isTouchActive && source == NestedScrollSource.UserInput

    private fun moveSheet(delta: Float): Offset {
        isReleased = false
        return Offset(0f, drag.dragBy(delta))
    }

    /** 놓을 시트가 있었으면 true. 이미 되돌아가거나 닫기 답을 기다리는 시트는 건드리지 않는다. */
    private suspend fun release(velocity: Float): Boolean {
        if (drag.offset <= 0f || drag.isSettling) return false
        isReleased = true
        when {
            !isVisible() -> Unit
            // 본문을 스크롤한 터치는 시트를 내리지 못한다. 남은 거리는 앞선 터치의 복귀가 멈춘 것이라 닫기로 보지 않는다.
            bodyScrolled || !enabled() -> returnToOpen()
            else -> settle(velocity)
        }
        return true
    }
}
