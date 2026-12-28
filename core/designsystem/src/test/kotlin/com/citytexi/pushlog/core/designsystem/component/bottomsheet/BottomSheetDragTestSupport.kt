package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.height
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import kotlin.math.ceil
import kotlin.math.sign

internal const val DRAGGED_SHEET = "draggedSheet"

private const val MOVES = 10
private const val STATUS_BAR = 24
private const val FLICK_PERIOD_MILLIS = 10L

/** 시트의 위쪽 위치. 밀도 1에서만 px와 같다. 퇴장 중에는 의미 정보가 없어 쓸 수 없다. */
internal fun ComposeTestRule.sheetTop(): Float = onNodeWithTag(DRAGGED_SHEET).getUnclippedBoundsInRoot().top.value

/** 시트의 높이. [sheetTop]과 같은 단위다. */
internal fun ComposeTestRule.sheetHeight(): Float = onNodeWithTag(DRAGGED_SHEET).getUnclippedBoundsInRoot().height.value

/** 움직이지 않는 창 좌표로 누른다. 시트의 노드로 누르면 끄는 동안 좌표가 시트를 따라 움직인다. */
internal fun ComposeTestRule.sheetWindow(): SemanticsNodeInteraction = onNode(isDialog())

/** 터치 슬롭을 뺀 나머지가 [distance]가 되게 세로로 끌고 손을 떼지 않는다. */
internal fun ComposeTestRule.dragAndHold(
    start: Offset,
    distance: Float,
) {
    sheetWindow().performTouchInput {
        down(start)
        val step = (distance + distance.sign * viewConfiguration.touchSlop) / MOVES
        repeat(MOVES) { moveBy(Offset(0f, step)) }
    }
    waitForIdle()
}

/** 멈춰 있다가 놓는다. 속도는 0이다. */
internal fun ComposeTestRule.releaseStill() {
    sheetWindow().performTouchInput {
        repeat(4) { moveBy(Offset.Zero, delayMillis = 50) }
        up()
    }
    waitForIdle()
}

/** [distance]를 일정한 속도 [velocity](px/s)로 끌고 그대로 놓는다. 위로 튕기려면 둘 다 음수로 준다. */
internal fun ComposeTestRule.flick(
    start: Offset,
    distance: Float,
    velocity: Float,
) {
    sheetWindow().performTouchInput {
        down(start)
        val step = velocity * FLICK_PERIOD_MILLIS / 1000
        val moves = ceil((distance + distance.sign * viewConfiguration.touchSlop) / step).toInt()
        repeat(moves) { moveBy(Offset(0f, step), delayMillis = FLICK_PERIOD_MILLIS) }
        up()
    }
    waitForIdle()
}

/** 시트의 처음 자리를 재기 전에 부른다. 창보다 1px 크게 재어 둔 내용이 바뀐 inset을 받아 다시 재진다([dispatchInsets] 참고). */
internal fun ComposeTestRule.dispatchSheetInsets(
    keyboard: Int = 0,
    navigationBar: Int = 0,
) {
    val insets =
        WindowInsetsCompat
            .Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, STATUS_BAR, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, navigationBar))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard))
            .setVisible(WindowInsetsCompat.Type.ime(), keyboard > 0)
            .build()
    runOnUiThread { ViewCompat.dispatchApplyWindowInsets(checkNotNull(latestDialog().window).decorView, insets) }
    waitForIdle()
}
