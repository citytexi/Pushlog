package com.citytexi.pushlog.core.designsystem.component.select

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.KeyEvent.ACTION_DOWN
import android.view.KeyEvent.ACTION_UP
import android.view.KeyEvent.KEYCODE_MOVE_END
import android.view.KeyEvent.KEYCODE_TAB
import android.view.MotionEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.DpRect
import androidx.core.view.drawToBitmap
import androidx.test.platform.app.InstrumentationRegistry
import com.citytexi.pushlog.core.designsystem.component.overlay.changeNow
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 닫기를 요청한 뒤 조합되기 전에 목록으로 온 입력이 강조를 만들지 않는지 본다.
 * 퇴장 중에는 의미 정보가 지워져 강조를 직접 볼 수 없다. 키보드 강조는 스크롤로, 마우스 강조는 그림으로 본다.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class SelectClosingHighlightTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun moveKeyAfterCloseRequest() {
        show()
        val reopen = composeRule.selectTrigger().clickAction()
        open()
        closeThen { press(KEYCODE_MOVE_END) }
        reopenDuringExit(reopen)
        assertEquals(0f, composeRule.scrollValue())

        // 대조군: 닫기를 요청하지 않았으면 같은 키가 스크롤한다.
        composeRule.runOnUiThread { press(KEYCODE_MOVE_END) }
        composeRule.waitForIdle()
        assertTrue(composeRule.scrollValue() > 0f)
    }

    @Test
    fun tabAfterCloseRequest() {
        show()
        val reopen = composeRule.selectTrigger().clickAction()
        open()
        val before = scrollUntilNextRowIsHidden()
        closeThen { press(KEYCODE_TAB) }
        reopenDuringExit(reopen)
        assertEquals(before, composeRule.scrollValue())
    }

    // 대조군이 없으면 포커스가 옮겨 가지 않아도 위 테스트가 통과한다.
    @Test
    fun tabWhileOpenScrolls() {
        show()
        open()
        val before = scrollUntilNextRowIsHidden()
        composeRule.runOnUiThread { press(KEYCODE_TAB) }
        composeRule.waitForIdle()
        assertTrue(composeRule.scrollValue() > before)
    }

    @Test
    fun mouseMoveAfterCloseRequest() {
        show()
        open()
        val rows = listOf(2, 3).map { composeRule.rowBounds(it) }
        composeRule.runOnUiThread { hover(rows[1], MotionEvent.ACTION_HOVER_ENTER) }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow {
            sendBack()
            hover(rows[0], MotionEvent.ACTION_HOVER_MOVE)
        }
        composeRule.mainClock.advanceTimeBy(EXIT_END_MILLIS)
        composeRule.assertSelectWindows(1)
        val (moved, other) = rowBackgrounds(rows)
        assertEquals(other, moved)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        // 대조군: 열려 있는 동안 움직이면 그 줄의 배경만 달라진다.
        open()
        composeRule.runOnUiThread {
            hover(rows[1], MotionEvent.ACTION_HOVER_ENTER)
            hover(rows[0], MotionEvent.ACTION_HOVER_MOVE)
        }
        composeRule.waitForIdle()
        val (highlighted, plain) = rowBackgrounds(rows)
        assertNotEquals(plain, highlighted)
    }

    /** 포커스가 한 줄만 옮겨 가도 스크롤되는 자리까지 내려가고, 그때의 스크롤 값을 돌려준다. */
    private fun scrollUntilNextRowIsHidden(): Float {
        while (composeRule.scrollValue() == 0f) {
            composeRule.selectPane().performKeyInput { pressKey(Key.DirectionDown) }
            composeRule.waitForIdle()
        }
        return composeRule.scrollValue()
    }

    /** [rows]마다 글자가 없는 오른쪽의 색. 밀도가 1이라 dp와 px가 같다. */
    private fun rowBackgrounds(rows: List<DpRect>): List<Int> {
        val image = composeRule.runOnUiThread { checkNotNull(latestDialog().window).decorView.drawToBitmap() }
        return rows.map { image.getPixel(BLANK_X, it.centerY.toInt()) }
    }

    /**
     * [row]의 가운데로 마우스를 옮긴다. 메인 스레드에서 부른다.
     * `performMouseInput`은 메인 스레드에서 부를 수 없어 닫기 요청과 한 번에 보내지 못한다.
     */
    private fun hover(
        row: DpRect,
        action: Int,
    ) {
        val time = SystemClock.uptimeMillis()
        val mouse = MotionEvent.PointerProperties().apply { toolType = MotionEvent.TOOL_TYPE_MOUSE }
        val position =
            MotionEvent.PointerCoords().apply {
                x = BLANK_X.toFloat()
                y = row.centerY
            }
        val event =
            MotionEvent.obtain(time, time, action, 1, arrayOf(mouse), arrayOf(position), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
        checkNotNull(latestDialog().window).decorView.dispatchGenericMotionEvent(event)
        event.recycle()
    }

    private fun closeThen(input: () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow {
            sendBack()
            input()
        }
    }

    private fun reopenDuringExit(reopen: () -> Unit) {
        composeRule.mainClock.advanceTimeBy(EXITING_MILLIS)
        composeRule.assertSelectWindows(1)
        composeRule.changeNow(reopen)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    /** 메인 스레드에서 부른다. */
    private fun press(code: Int) {
        latestDialog().dispatchKeyEvent(KeyEvent(ACTION_DOWN, code))
        latestDialog().dispatchKeyEvent(KeyEvent(ACTION_UP, code))
    }

    private fun open() {
        composeRule.selectTrigger().performClick()
        composeRule.waitForIdle()
        composeRule.assertSelectWindows(1)
    }

    private fun show() {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogSelect(
                    value = null,
                    onValueChange = {},
                    groups = listOf(PushlogSelectGroup(numberedItems(ITEM_COUNT))),
                    contentDescription = SELECT_NAME,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private val DpRect.centerY get() = ((top + bottom) / 2).value

    private companion object {
        // 한 화면에 다 들어가지 않는 수.
        const val ITEM_COUNT = 40

        // 퇴장 모션의 중간.
        const val EXITING_MILLIS = 48L

        // 퇴장이 끝나기 직전. 강조 배경은 천천히 나타나 중간에는 색이 한 단계도 다르지 않다.
        const val EXIT_END_MILLIS = 80L
        const val BLANK_X = 300
    }
}
