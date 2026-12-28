package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.AccessibilityManager
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class SnackbarTimerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state by lazy { composeRule.snackbarState() }
    private val accessibilityManager = FakeAccessibilityManager()
    private lateinit var scope: CoroutineScope
    private var hostPresent by mutableStateOf(true)
    private var darkTheme by mutableStateOf(false)
    private var fontScale by mutableStateOf(1f)

    /** [advanceTo]가 0으로 보는 시각. */
    private var origin = 0L

    @Test
    fun timesOutAfterFourSeconds() {
        setHost()
        assertTimesOutAround(4_000, show())
    }

    @Test
    fun touchPausesAndReleaseContinuesFromRemaining() {
        setHost()
        val result = show()
        advanceTo(3_000)
        val message = center(MESSAGE)
        root().performTouchInput { down(message) }
        advanceTo(13_000)
        assertFalse("held", result.isCompleted)
        root().performTouchInput { up() }
        deliverRelease()
        assertTimesOutAround(1_000, result)
    }

    @Test
    fun holdingActionPastTimeoutStillPerformsAction() {
        setHost()
        val result = show()
        advanceTo(3_900)
        val action = center(ACTION)
        root().performTouchInput { down(action) }
        advanceTo(6_000)
        assertFalse("held", result.isCompleted)
        root().performTouchInput { up() }
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.ACTION_PERFORMED, result.getCompleted())
    }

    @Test
    fun mousePressOnActionPauses() {
        setHost()
        val result = show()
        advanceTo(1_000)
        val action = center(ACTION)
        root().performMouseInput {
            moveTo(action)
            press()
        }
        advanceTo(6_000)
        assertFalse("held", result.isCompleted)
        root().performMouseInput { release() }
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.ACTION_PERFORMED, result.getCompleted())
    }

    @Test
    fun keyPressOnActionPauses() {
        setHost(InputMode.Keyboard)
        val result = show()
        composeRule.onNodeWithText(ACTION).requestFocus()
        advanceTo(1_000)
        composeRule.onNodeWithText(ACTION).assertIsFocused()
        root().performKeyInput { keyDown(Key.Enter) }
        advanceTo(6_000)
        assertFalse("held", result.isCompleted)
        root().performKeyInput { keyUp(Key.Enter) }
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.ACTION_PERFORMED, result.getCompleted())
    }

    @Test
    fun twoFingersPauseUntilLastLifts() {
        setHost()
        val result = show()
        advanceTo(3_000)
        val message = center(MESSAGE)
        root().performTouchInput {
            down(0, message)
            down(1, message + Offset(20f, 0f))
        }
        advanceTo(6_000)
        root().performTouchInput { up(0) }
        composeRule.writeNow {}
        advanceTo(9_000)
        assertFalse("one finger left", result.isCompleted)
        root().performTouchInput { up(1) }
        deliverRelease()
        assertTimesOutAround(1_000, result)
    }

    @Test
    fun longPressAfterMergedTapContinuesFromRemaining() {
        setHost()
        val result = show()
        advanceTo(1_000)
        tapMessageInOneNotification()
        assertLongPressLeavesHalfSecond(result)
    }

    @Test
    fun longPressAfterMergedActionPressContinuesFromRemaining() {
        setHost()
        val result = show()
        advanceTo(1_000)
        val action = center(ACTION)
        // 버튼 밖에서 떼어 동작 없이 취소한다. 마우스라서 손가락 감지는 관여하지 않는다.
        root().performMouseInput {
            moveTo(action, delayMillis = 0)
            press()
            moveTo(Offset.Zero, delayMillis = 0)
            release()
        }
        assertLongPressLeavesHalfSecond(result)
    }

    @Test
    fun reattachAfterMergedTapContinuesFromRemaining() {
        setHost()
        val result = show()
        advanceTo(1_000)
        tapMessageInOneNotification()
        advanceTo(3_000)
        detachHost()
        attachHost()
        assertTimesOutAround(1_000, result)
    }

    @Test
    fun longerRecommendedTimeoutIsUsed() {
        accessibilityManager.recommended = 10_000
        setHost()
        val result = show()
        advanceTo(9_900)
        assertFalse(result.isCompleted)
        advanceTo(10_100)
        assertEquals(PushlogSnackbarResult.TIMED_OUT, result.getCompleted())
    }

    @Test
    fun shorterRecommendedTimeoutIsIgnored() {
        accessibilityManager.recommended = 1_000
        setHost()
        assertTimesOutAround(4_000, show())
    }

    @Test
    fun infiniteTimeoutNeverExpires() {
        accessibilityManager.recommended = Long.MAX_VALUE
        setHost()
        val result = show()
        advanceTo(HOUR_MILLIS)
        assertFalse(result.isCompleted)
        val message = center(MESSAGE)
        root().performTouchInput { down(message) }
        advanceTo(HOUR_MILLIS + 1_000)
        root().performTouchInput { up() }
        composeRule.writeNow {}
        advanceTo(2 * HOUR_MILLIS)
        assertFalse("after a press", result.isCompleted)
        assertEquals(Long.MAX_VALUE, state.current?.remainingMillis)
        composeRule.bar().performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.settle()
        assertEquals(PushlogSnackbarResult.TIMED_OUT, result.getCompleted())
    }

    @Test
    fun recommendedTimeoutGetsContentFlags() {
        setHost()
        show(label = null)
        show(variant = PushlogSnackbarVariant.POSITIVE)
        val expected =
            listOf(
                TimeoutRequest(4_000, icons = false, text = true, controls = false),
                TimeoutRequest(4_000, icons = true, text = true, controls = true),
            )
        assertEquals(expected, accessibilityManager.requests)
    }

    @Test
    fun reattachedHostContinuesFromRemaining() {
        setHost()
        val result = show()
        advanceTo(3_000)
        detachHost()
        advanceTo(13_000)
        assertFalse("detached", result.isCompleted)
        attachHost()
        assertTimesOutAround(1_000, result)
        assertEquals("asked once per item", 1, accessibilityManager.requests.size)
    }

    @Test
    fun detachWhileTouchingDoesNotStayPaused() {
        setHost()
        val result = show()
        advanceTo(3_000)
        val message = center(MESSAGE)
        root().performTouchInput { down(message) }
        advanceTo(5_000)
        detachHost()
        attachHost()
        assertTimesOutAround(1_000, result)
    }

    @Test
    fun queuedItemGetsItsOwnFourSeconds() {
        setHost()
        val first = show()
        val second = scope.async { state.show(QUEUED_MESSAGE, strategy = PushlogSnackbarStrategy.QUEUED) }
        assertTimesOutAround(4_000, first)
        advanceUntilDrawn(QUEUED_MESSAGE)
        assertTimesOutAround(4_000, second)
    }

    // 끝난 항목은 만료돼도 아무 일이 없어 결과로는 알 수 없다. 타이머는 멈출 때만 남은 시간을 줄이므로 그 값을 본다.
    @Test
    fun timerStopsWhenExitStarts() {
        setHost()
        show()
        val item = checkNotNull(state.current)
        advanceTo(1_000)
        assertEquals("control: still running", 4_000L, item.remainingMillis)
        scope.async { state.show(QUEUED_MESSAGE) }
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        assertTrue("still exiting", composeRule.isMessageDrawn(MESSAGE))
        val remaining = checkNotNull(item.remainingMillis)
        assertEquals(3_000f, remaining.toFloat(), 50f)
        advanceUntilDrawn(QUEUED_MESSAGE)
        assertEquals("after the exit", remaining, item.remainingMillis)
    }

    @Test
    fun themeChangeDoesNotRestartTimer() {
        setHost()
        val result = show()
        advanceTo(2_000)
        val heightBefore = messageHeight()
        composeRule.writeNow {
            darkTheme = true
            fontScale = 2f
        }
        composeRule.mainClock.advanceTimeByFrame()
        assertNotEquals("control: the change reached the bar", heightBefore, messageHeight())
        assertTimesOutAround(4_000, result)
    }

    private fun setHost(inputMode: InputMode = InputMode.Touch) {
        scope =
            composeRule.setSnackbarHost(state, { hostPresent }, inputMode) { host ->
                CompositionLocalProvider(
                    LocalAccessibilityManager provides accessibilityManager,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale),
                ) {
                    PushlogTheme(darkTheme = darkTheme, content = host)
                }
            }
    }

    /** 스낵바를 띄우고 막대가 입장하기 시작한 프레임을 0으로 삼는다. */
    private fun show(
        label: String? = ACTION,
        variant: PushlogSnackbarVariant = PushlogSnackbarVariant.DEFAULT,
    ): Deferred<PushlogSnackbarResult> {
        val message = if (variant == PushlogSnackbarVariant.DEFAULT) MESSAGE else "$MESSAGE $variant"
        val result = scope.async { state.show(message, label, variant) }
        advanceUntilDrawn(message)
        return result
    }

    private fun detachHost() {
        composeRule.writeNow { hostPresent = false }
        composeRule.mainClock.advanceTimeByFrame()
        assertFalse(composeRule.isMessageDrawn(MESSAGE))
    }

    private fun attachHost() {
        composeRule.writeNow { hostPresent = true }
        advanceUntilDrawn(MESSAGE)
    }

    private fun advanceUntilDrawn(message: String) {
        repeat(TRANSITION_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            if (composeRule.isMessageDrawn(message)) return markOrigin()
        }
        throw AssertionError("not drawn in $TRANSITION_FRAMES frames")
    }

    /** 멈춘 시계에서는 뗌이 `advanceTimeBy`가 끝난 뒤에야 타이머 코루틴에 전달된다. 바로 보내고 뗀 시각을 0으로 삼는다. */
    private fun deliverRelease() {
        composeRule.writeNow {}
        markOrigin()
    }

    private fun markOrigin() {
        origin = composeRule.mainClock.currentTime
    }

    private fun advanceTo(millis: Long) = composeRule.mainClock.advanceTimeBy(origin + millis - composeRule.mainClock.currentTime)

    /** 시계가 프레임 단위로 가고 시작과 뗌이 한두 프레임 늦게 전달되어 앞뒤로 50ms를 둔다. */
    private fun assertTimesOutAround(
        millis: Long,
        result: Deferred<PushlogSnackbarResult>,
    ) {
        advanceTo(millis - 50)
        assertFalse("ended before $millis ms", result.isCompleted)
        advanceTo(millis + 50)
        assertTrue("still shown after $millis ms", result.isCompleted)
        assertEquals(PushlogSnackbarResult.TIMED_OUT, result.getCompleted())
    }

    /** 누름과 뗌을 잇달아 넣은 뒤에 스냅샷 알림을 한 번만 보낸다. 타이머 코루틴은 누른 상태를 보지 못한다. */
    private fun tapMessageInOneNotification() {
        val message = center(MESSAGE)
        root().performTouchInput {
            down(message)
            up()
        }
        composeRule.writeNow {}
    }

    private fun assertLongPressLeavesHalfSecond(result: Deferred<PushlogSnackbarResult>) {
        advanceTo(3_500)
        val message = center(MESSAGE)
        root().performTouchInput { down(message) }
        advanceTo(6_000)
        assertFalse("held", result.isCompleted)
        root().performTouchInput { up() }
        deliverRelease()
        assertTimesOutAround(500, result)
    }

    private fun root() = composeRule.onNodeWithTag(ROOT)

    private fun center(text: String): Offset =
        composeRule
            .onNodeWithText(text)
            .fetchSemanticsNode()
            .boundsInRoot.center

    private fun messageHeight(): Int =
        composeRule
            .onNodeWithText(MESSAGE)
            .fetchSemanticsNode()
            .size.height

    private data class TimeoutRequest(
        val original: Long,
        val icons: Boolean,
        val text: Boolean,
        val controls: Boolean,
    )

    /** [recommended]가 `null`이면 받은 시간을 그대로 돌려준다. */
    private class FakeAccessibilityManager : AccessibilityManager {
        var recommended: Long? = null
        val requests = mutableListOf<TimeoutRequest>()

        override fun calculateRecommendedTimeoutMillis(
            originalTimeoutMillis: Long,
            containsIcons: Boolean,
            containsText: Boolean,
            containsControls: Boolean,
        ): Long {
            requests += TimeoutRequest(originalTimeoutMillis, containsIcons, containsText, containsControls)
            return recommended ?: originalTimeoutMillis
        }
    }

    private companion object {
        const val QUEUED_MESSAGE = "보냈어요"
        const val HOUR_MILLIS = 3_600_000L

        // 퇴장 100ms와 입장이 시작되는 프레임을 모두 지난다.
        const val TRANSITION_FRAMES = 25
    }
}
