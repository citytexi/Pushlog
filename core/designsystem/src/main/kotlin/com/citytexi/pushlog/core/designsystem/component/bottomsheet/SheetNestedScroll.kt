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
 * 시트는 터치 중에만 스크롤을 따라 움직인다. 페이지 키, 마우스 휠, 접근성 스크롤도 [NestedScrollSource.UserInput]으로 오고
 * 끝을 알리지 않는 것도 있어, 시트를 움직이면 중간에 남는다. 그래서 [onTouchStart]와 [onTouchEnd]를 반드시 불러야 한다.
 * 그런 스크롤이 낮은 자리에서 아래쪽 내용으로 가면 시트를 다 펼치고, 펼치는 동안은 본문이 창 밖에서 스크롤되지 않게 소비한다.
 *
 * [settle]은 놓은 위치와 속도로 자리를 정한다. mayDismiss가 false면 닫기를 요청하지 않는다.
 * [isVisible]이 false면 시트가 닫히는 중이라 부르지 않는다.
 */
internal class SheetNestedScroll(
    private val drag: SheetDragState,
    private val canDrag: () -> Boolean,
    private val canDismiss: () -> Boolean,
    private val isVisible: () -> Boolean,
    private val settle: suspend (velocity: Float, mayDismiss: Boolean) -> Unit,
) : NestedScrollConnection {
    private val expansion = SheetExpansion(drag)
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
        val goesDown = source == NestedScrollSource.UserInput && available.y < 0f
        return when {
            goesDown && !isTouchActive && expansion.absorb() -> available
            goesDown && isTouchActive && drag.offset > 0f && canDrag() -> {
                // 남은 거리는 본문이 쓴다. 다 넘기면 조금 끈 시트도 분명히 끈 것으로 센다.
                moveSheet(available.y.coerceAtLeast(-drag.offset))
            }
            else -> Offset.Zero
        }
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        if (!isFinger(source)) return Offset.Zero
        if (consumed.y != 0f) bodyScrolled = true
        val lowersSheet = available.y > 0f && !bodyScrolled
        return if (lowersSheet && canDrag()) moveSheet(available.y) else Offset.Zero
    }

    /** 취소된 끌기도 속도 0으로 여기에 온다. 끄는 도중 [canDismiss]가 꺼졌으면 닫기를 요청하지 않는다. */
    override suspend fun onPreFling(available: Velocity): Velocity = if (isTouchActive && release(available.y)) available else Velocity.Zero

    private fun isFinger(source: NestedScrollSource): Boolean = isTouchActive && source == NestedScrollSource.UserInput

    private fun moveSheet(delta: Float): Offset {
        isReleased = false
        return Offset(0f, drag.dragBy(delta))
    }

    /** 놓을 시트가 있었으면 true. 멈춰 있거나, 옮기는 중이거나, 닫기 답을 기다리는 시트는 건드리지 않는다. */
    private suspend fun release(velocity: Float): Boolean =
        when {
            drag.isSettling -> false
            drag.isResting -> {
                // 여러 번 나눠 끈 거리의 소수점 오차가 남지 않게 맞춘다.
                drag.dragBy(drag.restingOffset - drag.offset)
                false
            }
            // 키보드가 사라진 뒤 분명히 끌지 않았다. 최대 자리를 고른 것이 아니라 미룬 이동이 기억한 자리로 돌린다.
            drag.offset <= 0f && drag.keepsRememberedSnap -> false
            drag.offset <= 0f -> {
                // 다 펼치고 이어서 튕긴 속도는 본문이 쓴다.
                drag.adoptTop()
                false
            }
            else -> {
                isReleased = true
                if (isVisible()) settleTouch(velocity)
                true
            }
        }

    // 본문을 스크롤한 터치는 시트를 내리지 못한다. 남은 거리는 앞선 터치의 이동이 멈춘 것이라 닫기로 보지 않는다.
    private suspend fun settleTouch(velocity: Float) =
        if (bodyScrolled) settle(velocity.coerceAtMost(0f), false) else settle(velocity, canDismiss())
}
