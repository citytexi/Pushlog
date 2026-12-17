package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import kotlin.math.abs

// 휠 테스트가 같이 쓰는 값. 항목 높이는 MEDIUM(44dp)이다.
internal const val WHEEL_COLUMN = "column"
internal const val WHEEL_REFERENCE = "reference"
internal val WheelTestWidth = 200.dp
internal const val WHEEL_ITEM_DP = 44f

// SEED headless 모션 기본 시간(1칸 260ms의 바닥). 이보다 짧으면 모션 없이 옮긴 것이다.
internal const val WHEEL_MOTION_BASE_MILLIS = 220L

internal fun ComposeContentTestRule.wheelItemPx(): Float = with(density) { WHEEL_ITEM_DP.dp.toPx() }

/**
 * 손가락을 [cells]칸만큼 위(+)·아래(-)로 끈다. 터치 슬롭만큼 더 움직여 끌기가 정확히 [cells]칸이 되게 하고,
 * [release]면 멈춘 뒤(속도 0) 뗀다.
 */
internal fun SemanticsNodeInteraction.dragCells(
    rule: ComposeContentTestRule,
    cells: Float,
    release: Boolean = true,
) {
    val itemPx = rule.wheelItemPx()
    performTouchInput {
        val direction = if (cells >= 0f) -1f else 1f
        val total = cells * itemPx * -1f + direction * viewConfiguration.touchSlop
        down(center)
        repeat(DRAG_STEPS) { moveBy(Offset(0f, total / DRAG_STEPS)) }
        if (release) {
            moveBy(Offset.Zero, delayMillis = STOP_MILLIS)
            advanceEventTime(STOP_MILLIS)
            up()
        }
    }
}

internal fun SemanticsNodeInteraction.releaseStill() {
    performTouchInput {
        moveBy(Offset.Zero, delayMillis = STOP_MILLIS)
        advanceEventTime(STOP_MILLIS)
        up()
    }
}

/** 빠르게 위로 튕긴다. */
internal fun SemanticsNodeInteraction.flingUp() {
    performTouchInput { swipeUp(startY = bottom - 1f, endY = top + 1f, durationMillis = FLING_MILLIS) }
}

/**
 * 두 노드가 같은 그림인지(같은 칸이 가운데) 본다. 안개 그라데이션은 화면 위치에 따라 디더링이 1~2단계 달라
 * 채널마다 [PIXEL_TOLERANCE]까지 차이를 허용한다. 글자가 한 칸 어긋나면 수백 픽셀이 크게 달라진다.
 */
internal fun assertDrawnAlike(
    actual: SemanticsNodeInteraction,
    expected: SemanticsNodeInteraction,
    message: String,
) {
    val a = actual.captureToImage().toPixelMap()
    val b = expected.captureToImage().toPixelMap()
    assertTrue("$message: size", a.width == b.width && a.height == b.height)
    val diff = a.buffer.indices.count { !closeArgb(a.buffer[it], b.buffer[it]) }
    assertTrue("$message: $diff pixels differ", diff == 0)
}

private fun closeArgb(
    x: Int,
    y: Int,
): Boolean = (0 until 32 step 8).all { shift -> abs((x shr shift and 0xFF) - (y shr shift and 0xFF)) <= PIXEL_TOLERANCE }

internal fun ComposeContentTestRule.elapsedUntilIdle(action: () -> Unit): Long {
    waitForIdle()
    val before = mainClock.currentTime
    action()
    waitForIdle()
    return mainClock.currentTime - before
}

internal fun ComposeContentTestRule.setAnimatorScale(scale: Float) {
    val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
    Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)
    waitForIdle()
}

private const val PIXEL_TOLERANCE = 2
private const val DRAG_STEPS = 10
private const val STOP_MILLIS = 200L
private const val FLING_MILLIS = 40L
