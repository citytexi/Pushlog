package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/** 본문 스크롤과 시트 끌기를 잇는다. 본문을 한 번이라도 스크롤한 손짓은 맨 위에 닿아도 시트를 내리지 않는다. */
internal class SheetNestedScroll(
    private val drag: SheetDragState,
    private val enabled: () -> Boolean,
    private val settle: suspend (velocity: Float) -> Unit,
) : NestedScrollConnection {
    private var bodyScrolled = false

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        val raisesSheet = source == NestedScrollSource.UserInput && available.y < 0f && drag.offset > 0f
        return if (raisesSheet && enabled()) Offset(0f, drag.dragBy(available.y)) else Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        // fling은 onPreFling 뒤에 온다. 기록하면 지울 곳이 없어 다음 손짓까지 막힌다.
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        if (consumed.y != 0f) bodyScrolled = true
        val lowersSheet = available.y > 0f && !bodyScrolled
        return if (lowersSheet && enabled()) Offset(0f, drag.dragBy(available.y)) else Offset.Zero
    }

    /** 취소된 손짓도 속도 0으로 여기에 온다. 끄는 도중 [enabled]가 꺼졌어도 시트가 중간에 남지 않게 [settle]을 부른다. */
    override suspend fun onPreFling(available: Velocity): Velocity {
        bodyScrolled = false
        if (drag.offset <= 0f) return Velocity.Zero
        settle(available.y)
        return available
    }
}
