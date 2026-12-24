package com.citytexi.pushlog.core.designsystem.component.overlay

import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 화면 좌표의 입력이 어느 창에 닿고 어떤 요청이 되는지. 몸통은 (150, 308)~(250, 368)이고 그 아래 8px가 띠다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PopupLayerTouchTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val host = PopupLayerHost()

    @Test
    fun outsideTapReachesPageAndRequestsOnce() {
        open()
        composeRule.tapScreen(BESIDE_BODY)
        assertEquals(1, host.pageClicks)
        assertEquals(OUTSIDE_ONCE, host.reasons)
    }

    @Test
    fun outsideTapDisabledStillReachesPage() {
        open(dismissOnOutsideTap = false)
        composeRule.tapScreen(BESIDE_BODY)
        assertEquals(1, host.pageClicks)
        composeRule.tapScreen(ON_STRIP)
        assertEquals(NONE, host.reasons)
    }

    @Test
    fun anchorTapSendsNothing() {
        open()
        composeRule.tapScreen(host.anchor.center)
        assertEquals("on the anchor", 1, host.anchorClicks)
        assertEquals("on the anchor", NONE, host.reasons)
        composeRule.tapScreen(IntOffset(host.anchor.left - 3, host.anchor.center.y))
        assertEquals("inside 48dp", 2, host.anchorClicks)
        assertEquals("inside 48dp", NONE, host.reasons)
        // 대조군: 48dp를 벗어나면 바깥 탭이다.
        composeRule.tapScreen(IntOffset(host.anchor.left - 6, host.anchor.center.y))
        assertEquals("outside 48dp", OUTSIDE_ONCE, host.reasons)
    }

    // 보이는 부분은 (0, 380)~(20, 420)이고 48dp까지 넓히면 오른쪽 끝이 34다. 잘린 부분까지 보면 20이다.
    @Test
    fun clippedAnchorIsWidenedFromVisiblePart() {
        host.anchor = IntRect(-60, 380, 20, 420)
        open()
        composeRule.tapScreen(IntOffset(30, 400))
        assertEquals(NONE, host.reasons)
        composeRule.tapScreen(IntOffset(38, 400))
        assertEquals(OUTSIDE_ONCE, host.reasons)
    }

    @Test
    fun clearedCoordinatesAreIgnored() {
        open()
        sendOutside(0f, 0f)
        assertEquals(NONE, host.reasons)
        sendOutside(5f, 5f)
        assertEquals(OUTSIDE_ONCE, host.reasons)
    }

    @Test
    fun filterConsumesOnlyIgnoredOutsideEvents() {
        val filter = OutsideTouchFilter { Rect(10f, 10f, 50f, 50f) }
        assertTrue("cleared", filter.consumes(MotionEvent.ACTION_OUTSIDE, 0f))
        assertTrue("on the anchor", filter.consumes(MotionEvent.ACTION_OUTSIDE, 20f))
        assertFalse("outside", filter.consumes(MotionEvent.ACTION_OUTSIDE, 60f))
        assertFalse("inside the window", filter.consumes(MotionEvent.ACTION_DOWN, 20f))
    }

    @Test
    fun bodyTapSendsNothing() {
        setPage()
        // 대조군: 닫혀 있으면 같은 탭이 뒤 화면의 버튼에 닿는다.
        composeRule.tapScreen(ON_BODY)
        assertEquals("closed", 1, host.pageClicks)
        composeRule.show(host)
        composeRule.tapScreen(ON_BODY)
        assertEquals(1, host.pageClicks)
        assertEquals(NONE, host.reasons)
    }

    @Test
    fun stripTapRequestsOutside() {
        open()
        composeRule.tapScreen(ON_STRIP)
        assertEquals(OUTSIDE_ONCE, host.reasons)
    }

    @Test
    fun touchableRegionAppliesOnlyChanges() {
        val applied = mutableListOf<IntRect>()
        val region = TouchableRegion { applied += it }
        val below = IntRect(0, 0, 100, 60)
        val flipped = IntRect(0, 8, 100, 68)
        region.update(below)
        region.update(below)
        region.update(flipped)
        assertEquals(listOf(below, flipped), applied)
    }

    @Test
    fun backGoesToPage() {
        var handled = 0
        val callback =
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    handled++
                }
            }
        open()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.addCallback(callback) }
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val time = SystemClock.uptimeMillis()
        listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { action ->
            automation.injectInputEvent(KeyEvent(time, time, action, KeyEvent.KEYCODE_BACK, 0), true)
        }
        composeRule.waitForIdle()
        assertEquals(1, handled)
        assertEquals(NONE, host.reasons)
    }

    // 위 테스트의 키는 창에 오지 않는다. 창이 뒤로 가기를 닫기로 바꾸지 않는지는 직접 보내야 드러난다.
    @Test
    fun backSentToWindowIsNotDismiss() {
        open()
        val root = checkNotNull(composeRule.popupRoot())
        composeRule.runOnUiThread {
            root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
            root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
        }
        composeRule.waitForIdle()
        assertEquals(NONE, host.reasons)
    }

    /** 화면 좌표 ([at], [at])의 이벤트를 소비하는지. */
    private fun OutsideTouchFilter.consumes(
        action: Int,
        at: Float,
    ): Boolean {
        val event = MotionEvent.obtain(0L, 0L, action, at, at, 0)
        return onTouch(composeRule.activity.window.decorView, event).also { event.recycle() }
    }

    private fun open(dismissOnOutsideTap: Boolean = true) {
        setPage(dismissOnOutsideTap)
        composeRule.show(host)
    }

    private fun setPage(dismissOnOutsideTap: Boolean = true) {
        composeRule.setContent { host.Page(dismissOnOutsideTap = dismissOnOutsideTap) }
        composeRule.waitForIdle()
    }

    private fun sendOutside(
        x: Float,
        y: Float,
    ) {
        val root = checkNotNull(composeRule.popupRoot())
        composeRule.runOnUiThread {
            val time = SystemClock.uptimeMillis()
            val event = MotionEvent.obtain(time, time, MotionEvent.ACTION_OUTSIDE, x, y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            root.dispatchTouchEvent(event)
            event.recycle()
        }
        composeRule.waitForIdle()
    }

    private companion object {
        val BESIDE_BODY = IntOffset(20, 340)
        val ON_BODY = IntOffset(200, 340)

        // 화살표(194~206)와 앵커의 뺀 자리(176~224)에서 모두 벗어난 곳.
        val ON_STRIP = IntOffset(155, 372)
        val NONE = emptyList<PushlogDismissReason>()
        val OUTSIDE_ONCE = listOf(PushlogDismissReason.OUTSIDE)
    }
}
