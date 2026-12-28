package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.DRAGGED_SHEET
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.sheetTop
import com.citytexi.pushlog.core.designsystem.component.overlay.FRAME_SLACK_MILLIS
import com.citytexi.pushlog.core.designsystem.component.overlay.changeNow
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** scrim은 내용보다 먼저 끝난다. 둘을 따로 잰다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogMenuSheetMotionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(false)

    @Test
    fun enterTakesSeedDurations() {
        open()
        val restingTop = composeRule.sheetTop()
        val restingScrim = scrimAlpha()
        change(false)
        advance(CONTENT_EXIT_MILLIS + FRAME_SLACK_MILLIS)

        change(true)
        advance(SCRIM_MILLIS - FRAME_MILLIS)
        assertTrue("scrim still entering: ${scrimAlpha()}", scrimAlpha() < restingScrim)
        // 곡선의 끝이 완만해 한 프레임만 넘겨야 150ms로 늘어난 것과 구분된다.
        advance(2 * FRAME_MILLIS)
        assertEquals("scrim", restingScrim, scrimAlpha())
        advance(CONTENT_ENTER_MILLIS - SCRIM_MILLIS - FRAME_MILLIS - 1)
        assertTrue("content still entering: ${composeRule.sheetTop()}", composeRule.sheetTop() > restingTop)
        advance(FRAME_SLACK_MILLIS)
        assertEquals("content", restingTop, composeRule.sheetTop())
    }

    @Test
    fun exitTakesSeedDurations() {
        open()
        change(false)
        advance(SCRIM_MILLIS - FRAME_MILLIS)
        assertTrue("scrim still exiting", scrimAlpha() > 0f)
        advance(3 * FRAME_MILLIS)
        assertEquals("scrim", 0f, scrimAlpha())
        advance(CONTENT_EXIT_MILLIS - SCRIM_MILLIS - 2 * FRAME_MILLIS - 1)
        assertTrue("content still exiting", latestDialog().isShowing)
        advance(FRAME_SLACK_MILLIS)
        assertFalse(latestDialog().isShowing)
    }

    /** 다 열린 채로 시계를 멈춘다. */
    private fun open() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogMenuSheet(
                    visible = visible,
                    onDismissRequest = {},
                    groups = listOf(PushlogMenuSheetGroup(listOf(PushlogMenuSheetItem("수정하기", {})))),
                    modifier = Modifier.testTag(DRAGGED_SHEET),
                    title = "제목",
                )
            }
        }
        visible = true
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
    }

    /** 바꾼 상태가 조합되고 모션이 시작하는 프레임까지 흘린다. */
    private fun change(value: Boolean) {
        composeRule.changeNow { visible = value }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
    }

    private fun advance(millis: Long) {
        composeRule.mainClock.advanceTimeBy(millis, ignoreFrameDuration = true)
        composeRule.waitForIdle()
    }

    /** 시트가 닿지 않는 창의 왼쪽 위에서 잰다. */
    private fun scrimAlpha(): Float =
        composeRule
            .onNode(isDialog())
            .captureToImage()
            .toPixelMap()[1, 1]
            .alpha

    private companion object {
        const val FRAME_MILLIS = 16L

        // SEED menu-sheet 정의의 d2(scrim), d6(입장), d4(퇴장).
        const val SCRIM_MILLIS = 100L
        const val CONTENT_ENTER_MILLIS = 300L
        const val CONTENT_EXIT_MILLIS = 200L
    }
}
