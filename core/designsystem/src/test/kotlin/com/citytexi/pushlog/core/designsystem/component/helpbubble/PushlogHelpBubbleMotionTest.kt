package com.citytexi.pushlog.core.designsystem.component.helpbubble

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import com.citytexi.pushlog.core.designsystem.component.overlay.FRAME_SLACK_MILLIS
import com.citytexi.pushlog.core.designsystem.component.overlay.changePaused
import com.citytexi.pushlog.core.designsystem.component.overlay.popupBody
import com.citytexi.pushlog.core.designsystem.component.overlay.popupPixels
import com.citytexi.pushlog.core.designsystem.component.overlay.popupRoot
import com.citytexi.pushlog.core.designsystem.component.overlay.popupWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogHelpBubbleMotionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val host = HelpBubbleHost()

    @Test
    fun enterGrowsFromSeedScale() {
        composeRule.setContent { host.Page(modifier = Modifier.width(WIDTH.dp)) }
        composeRule.waitForIdle()
        composeRule.changePaused(millis = 0) { host.visible = true }
        assertEquals("first frame", WIDTH * 0.9f, composeRule.popupBody().width, TOLERANCE)
        advance(MOTION_MILLIS + FRAME_SLACK_MILLIS)
        assertEquals("last frame", WIDTH.toFloat(), composeRule.popupBody().width, TOLERANCE)
    }

    @Test
    fun enterTakesSeedDuration() {
        composeRule.setContent { host.Page(modifier = Modifier.width(WIDTH.dp)) }
        composeRule.waitForIdle()
        composeRule.changePaused(millis = 0) { host.visible = true }
        advance(MOTION_MILLIS - 1)
        val before = composeRule.popupBody().width
        assertTrue("just before the end: $before", before < WIDTH)
        advance(FRAME_SLACK_MILLIS)
        assertEquals("just after the end", WIDTH.toFloat(), composeRule.popupBody().width)
    }

    @Test
    fun exitTakesSeedDuration() {
        host.visible = true
        composeRule.setContent { host.Page() }
        composeRule.waitForIdle()
        composeRule.changePaused(millis = 0) { host.visible = false }
        advance(MOTION_MILLIS - 1)
        assertNotNull("just before the end", composeRule.popupRoot())
        advance(FRAME_SLACK_MILLIS)
        assertNull("just after the end", composeRule.popupRoot())
    }

    @Test
    fun closeIconShrinksWhilePressed() {
        host.visible = true
        composeRule.setContent { host.Page(showCloseButton = true) }
        composeRule.waitForIdle()
        val before = closeIconWidth()
        composeRule.closeButton().performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(PRESS_MILLIS)
        composeRule.waitForIdle()
        // 38dp 버튼이 2dp 줄어드는 배율이다. 허용 오차는 양 끝에서 한 픽셀씩이다.
        assertEquals("pressed", before * 36 / 38, closeIconWidth(), 2f / PIXEL_SCALE)
        composeRule.closeButton().performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(PRESS_MILLIS)
        composeRule.waitForIdle()
        assertEquals("released", before, closeIconWidth())
    }

    private fun advance(millis: Long) {
        composeRule.mainClock.advanceTimeBy(millis, ignoreFrameDuration = true)
        composeRule.waitForIdle()
    }

    /** 칠해진 아이콘의 너비(dp). 줄어드는 길이가 1dp보다 짧아 창을 키워 그려서 잰다. */
    private fun closeIconWidth(): Float {
        val button = composeRule.closeButtonBounds().translate(-composeRule.popupWindow().topLeft.toOffset())
        val icon = button.deflate(ICON_INSET)
        val pixels = composeRule.popupPixels(PIXEL_SCALE)
        val painted = icon.columns().filter { x -> icon.rows().any { y -> Color(pixels.getPixel(x, y)).luminance() > 0.5f } }
        return (painted.last() - painted.first() + 1f) / PIXEL_SCALE
    }

    private fun Rect.columns(): IntRange = (left * PIXEL_SCALE).toInt() until (right * PIXEL_SCALE).toInt()

    private fun Rect.rows(): IntRange = (top * PIXEL_SCALE).toInt() until (bottom * PIXEL_SCALE).toInt()

    private companion object {
        const val WIDTH = 200
        const val TOLERANCE = 0.1f

        // SEED help-bubble 정의의 d4. 입장과 퇴장이 같다.
        const val MOTION_MILLIS = 200L
        const val PRESS_MILLIS = 300L
        const val PIXEL_SCALE = 16

        // 아이콘은 판정 영역 안쪽 12dp다. 4dp 떨어진 글은 들어오지 않게 조금만 넓게 본다.
        const val ICON_INSET = 10f
    }
}
