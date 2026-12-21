package com.citytexi.pushlog.core.designsystem.component.slider

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PushlogSliderGestureTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableFloatStateOf(0f)
    private var changes = 0
    private var finished = 0
    private var scroll: ScrollState? = null
    private var shown by mutableStateOf(true)

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun trackTapJumpsAndCommitsOnce() {
        setSlider()
        // 탭 점프(150ms 전에 뗌)에는 말풍선이 한 프레임도 뜨지 않는다. 점프 모션과 말풍선 등장 시간(d4)을 넘게 프레임마다 본다.
        composeRule.mainClock.autoAdvance = false
        slider().performTouchInput { down(composeRule.sliderPoint(75f)) }
        repeat(3) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertDoesNotExist()
        }
        slider().performTouchInput { up() }
        repeat(INDICATOR_SAMPLE_FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertDoesNotExist()
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(75f, value)
        assertEquals(1, finished)
    }

    @Test
    fun dragCallsChangeManyTimesAndCommitsOnce() {
        setSlider()
        val step = composeRule.dpToPx(20f)
        slider().performTouchInput {
            down(composeRule.sliderPoint(0f))
            repeat(5) { moveBy(Offset(step, 0f)) }
        }
        composeRule.waitForIdle()
        // 끄는 동안 말풍선이 보인다.
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertIsDisplayed()
        slider().performTouchInput { up() }
        composeRule.waitForIdle()
        assertTrue("changes $changes", changes >= 3)
        assertTrue(value > 0f)
        assertEquals(1, finished)
    }

    @Test
    fun unchangedGestureDoesNotCommit() {
        setSlider()
        slider().performTouchInput { click(composeRule.sliderPoint(0f)) }
        composeRule.waitForIdle()
        assertEquals(0f, value)
        assertEquals(0, finished)
    }

    @Test
    fun thumbTapDoesNotJump() {
        setSlider()
        slider().performTouchInput { click(composeRule.sliderPoint(0f) + Offset(composeRule.dpToPx(10f), 0f)) }
        composeRule.waitForIdle()
        assertEquals(0, changes)
        assertEquals(0, finished)
    }

    @Test
    fun longPressJumpsAt150ms() {
        setSlider()
        composeRule.mainClock.autoAdvance = false
        slider().performTouchInput { down(composeRule.sliderPoint(75f)) }
        composeRule.mainClock.advanceTimeBy(149, ignoreFrameDuration = true)
        assertEquals(0f, value)
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertDoesNotExist()
        composeRule.mainClock.advanceTimeBy(1, ignoreFrameDuration = true)
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(75f, value)
        // 등장 모션(d4)이 끝나면 보인다.
        composeRule.mainClock.advanceTimeBy(250)
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertIsDisplayed()
        // 점프 뒤에도 슬롭을 넘어야 끌기다.
        slider().performTouchInput { moveBy(Offset(composeRule.dpToPx(4f), 0f)) }
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(75f, value)
        slider().performTouchInput { moveBy(Offset(composeRule.dpToPx(20f), 0f)) }
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue("value $value", value > 75f)
        slider().performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(1, finished)
    }

    @Test
    fun cancelBefore150msChangesNothing() {
        setSlider(inScroll = true)
        composeRule.mainClock.autoAdvance = false
        slider().performTouchInput { down(composeRule.sliderPoint(75f)) }
        composeRule.mainClock.advanceTimeBy(100, ignoreFrameDuration = true)
        slider().performTouchInput { moveBy(Offset(0f, -composeRule.dpToPx(40f))) }
        composeRule.mainClock.advanceTimeByFrame()
        slider().performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(0f, value)
        assertEquals(0, changes)
        assertEquals(0, finished)
    }

    @Test
    fun cancelAfterLongPressJumpKeepsValueAndCommitsOnce() {
        setSlider(inScroll = true)
        composeRule.mainClock.autoAdvance = false
        slider().performTouchInput { down(composeRule.sliderPoint(75f)) }
        composeRule.mainClock.advanceTimeBy(150, ignoreFrameDuration = true)
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(75f, value)
        slider().performTouchInput { moveBy(Offset(0f, -composeRule.dpToPx(40f))) }
        composeRule.mainClock.advanceTimeByFrame()
        // 세로 이동은 부모 스크롤이 가져갔다. 그래서 누름이 취소되는 경로를 탄다.
        assertTrue("scroll ${scroll?.value}", (scroll?.value ?: 0) > 0)
        slider().performTouchInput { up() }
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(75f, value)
        assertEquals(1, finished)
    }

    // 점프 뒤 누르는 중 slider가 사라지면 누름 코루틴이 취소된다. 점프한 값은 알렸으므로 확정도 한 번 보낸다.
    @Test
    fun removedAfterLongPressJumpCommitsOnce() {
        setSlider()
        composeRule.mainClock.autoAdvance = false
        slider().performTouchInput { down(composeRule.sliderPoint(75f)) }
        composeRule.mainClock.advanceTimeBy(150, ignoreFrameDuration = true)
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(75f, value)
        shown = false
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(1, changes)
        assertEquals(1, finished)
    }

    // 끌기 중 slider가 사라지면 draggable은 끌기 끝을 알리지 않는다. 바뀐 값의 확정을 한 번 보낸다.
    @Test
    fun removedWhileDraggingCommitsOnce() {
        setSlider()
        composeRule.mainClock.autoAdvance = false
        slider().performTouchInput { down(composeRule.sliderPoint(0f)) }
        repeat(5) {
            slider().performTouchInput { moveBy(Offset(composeRule.dpToPx(20f), 0f)) }
            composeRule.mainClock.advanceTimeByFrame()
        }
        assertTrue("value $value", value > 0f)
        shown = false
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(1, finished)
    }

    // 점프 전에 slider가 사라지면 값도 확정도 없다.
    @Test
    fun removedBeforeLongPressJumpChangesNothing() {
        setSlider()
        composeRule.mainClock.autoAdvance = false
        slider().performTouchInput { down(composeRule.sliderPoint(75f)) }
        composeRule.mainClock.advanceTimeBy(100, ignoreFrameDuration = true)
        shown = false
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(0f, value)
        assertEquals(0, changes)
        assertEquals(0, finished)
    }

    @Test
    fun horizontalDragInVerticalScrollChangesValueOnly() {
        setSlider(inScroll = true)
        val step = composeRule.dpToPx(20f)
        slider().performTouchInput {
            down(composeRule.sliderPoint(0f))
            repeat(5) { moveBy(Offset(step, 0f)) }
            up()
        }
        composeRule.waitForIdle()
        assertTrue(value > 0f)
        assertEquals(0, scroll?.value)
    }

    @Test
    fun verticalSwipeScrollsParent() {
        setSlider(inScroll = true)
        slider().performTouchInput {
            down(composeRule.sliderPoint(50f))
            moveBy(Offset(0f, -composeRule.dpToPx(60f)))
            moveBy(Offset(0f, -composeRule.dpToPx(60f)))
            up()
        }
        composeRule.waitForIdle()
        assertTrue("scroll ${scroll?.value}", (scroll?.value ?: 0) > 0)
        assertEquals(0f, value)
        assertEquals(0, finished)
    }

    @Test
    fun rtlTapMirrors() {
        value = 50f
        setSlider(rtl = true)
        val rightEnd = Offset(composeRule.dpToPx(SliderTestWidth.value - 1f), composeRule.dpToPx(SliderTestControlCenterY.value))
        slider().performTouchInput { click(rightEnd) }
        composeRule.waitForIdle()
        assertEquals(0f, value)
    }

    @Test
    fun thumbFollowsFingerWhileParentLags() {
        setSlider(step = null, rejectChanges = true)
        val sliderLeft = slider().getBoundsInRoot().left
        val start = composeRule.sliderPoint(0f)
        val step = composeRule.dpToPx(30f)
        slider().performTouchInput {
            down(start)
            repeat(3) { moveBy(Offset(step, 0f)) }
        }
        composeRule.waitForIdle()
        val fingerX = with(composeRule.density) { sliderLeft.toPx() } + start.x + step * 3
        val thumbX = with(composeRule.density) { thumb().getBoundsInRoot().let { (it.left + it.right) / 2 }.toPx() }
        assertEquals(fingerX, thumbX, composeRule.dpToPx(1f))
        slider().performTouchInput { up() }
        composeRule.waitForIdle()
        val restX = with(composeRule.density) { thumb().getBoundsInRoot().let { (it.left + it.right) / 2 }.toPx() }
        assertEquals(with(composeRule.density) { sliderLeft.toPx() } + start.x, restX, composeRule.dpToPx(1f))
        assertEquals(0f, value)
    }

    @Test
    fun readOnlyIgnoresGesturesButFocuses() {
        setSlider(readOnly = true)
        slider().performTouchInput { click(composeRule.sliderPoint(75f)) }
        slider().performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(0, changes)
        thumb().requestFocus()
        thumb().assertIsFocused()
        thumb().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Disabled))
    }

    @Test
    fun disabledIgnoresGesturesAndFocus() {
        setSlider(enabled = false)
        slider().performTouchInput { click(composeRule.sliderPoint(75f)) }
        slider().performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(0, changes)
        thumb().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
        thumb().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
    }

    @Test
    fun reduceMotionMovesInstantly() {
        composeRule.setAnimatorScale(0f)
        setSlider()
        // 시계를 자동으로 돌려 idle까지 걸린 시간을 잰다. 모션이 돌면 d3(150ms) 이상 걸린다.
        assertTrue(elapsedUntilIdle { slider().performTouchInput { click(composeRule.sliderPoint(75f)) } } < MOTION_MILLIS)
        assertEquals(75f, value)
        val target = with(composeRule.density) { slider().getBoundsInRoot().left.toPx() } + composeRule.sliderPoint(75f).x
        val thumbX = with(composeRule.density) { thumb().getBoundsInRoot().let { (it.left + it.right) / 2 }.toPx() }
        assertEquals(target, thumbX, composeRule.dpToPx(1f))
        // 누르면 thumb가 바로 1.2배가 된다.
        assertTrue(elapsedUntilIdle { slider().performTouchInput { down(composeRule.sliderPoint(75f)) } } < MOTION_MILLIS)
        assertEquals(24f, thumb().getBoundsInRoot().let { it.right - it.left }.value, 0.5f)
        slider().performTouchInput { up() }
        composeRule.waitForIdle()
        // 150ms 점프 뒤 말풍선이 등장 모션 없이 바로 보인다.
        composeRule.mainClock.autoAdvance = false
        slider().performTouchInput { down(composeRule.sliderPoint(25f)) }
        composeRule.mainClock.advanceTimeBy(150, ignoreFrameDuration = true)
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.onNodeWithTag(SLIDER_VALUE_INDICATOR_TAG).assertIsDisplayed()
        slider().performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
    }

    private fun elapsedUntilIdle(action: () -> Unit): Long {
        composeRule.waitForIdle()
        val before = composeRule.mainClock.currentTime
        action()
        composeRule.waitForIdle()
        return composeRule.mainClock.currentTime - before
    }

    private fun slider() = composeRule.onNodeWithTag(SLIDER_TAG)

    private fun thumb() = composeRule.onNode(isSliderThumb)

    private companion object {
        // PushlogTheme.motion.duration.d3
        const val MOTION_MILLIS = 150L

        // 약 320ms. 점프 모션(d3)과 말풍선 등장(d4)보다 길다.
        const val INDICATOR_SAMPLE_FRAMES = 20
    }

    private fun setSlider(
        step: Float? = 1f,
        inScroll: Boolean = false,
        rtl: Boolean = false,
        enabled: Boolean = true,
        readOnly: Boolean = false,
        rejectChanges: Boolean = false,
    ) {
        composeRule.setContent {
            PushlogTheme {
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    val slider: @Composable () -> Unit = {
                        // 누르는 중 노드를 떼는 테스트가 끈다.
                        if (shown) {
                            PushlogSlider(
                                value = value,
                                onValueChange = {
                                    changes++
                                    if (!rejectChanges) value = it
                                },
                                valueRange = 0f..100f,
                                step = step,
                                onValueChangeFinished = { finished++ },
                                contentDescription = "음량",
                                enabled = enabled,
                                readOnly = readOnly,
                                modifier = Modifier.width(SliderTestWidth).testTag(SLIDER_TAG),
                            )
                        }
                    }
                    if (inScroll) {
                        val state = rememberScrollState()
                        scroll = state
                        Column(Modifier.height(300.dp).verticalScroll(state)) {
                            Spacer(Modifier.height(80.dp))
                            slider()
                            Spacer(Modifier.height(800.dp))
                        }
                    } else {
                        Box(Modifier.padding(top = 80.dp)) { slider() }
                    }
                }
            }
        }
    }
}
