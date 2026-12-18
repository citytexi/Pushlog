package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import android.view.KeyEvent as NativeKeyEvent

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogWheelPickerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var items by mutableStateOf((0..9).toList())
    private var value by mutableIntStateOf(3)
    private var reference by mutableIntStateOf(3)
    private var accept = true
    private var enabled by mutableStateOf(true)
    private val changes = mutableListOf<Pair<Int, Int>>()
    private val centers = mutableListOf<Int>()
    private var textCalls = 0

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun dragSettleCallsOnceWithStepDelta() {
        setWheel()
        column().dragCells(composeRule, 2f)
        composeRule.waitForIdle()
        assertEquals(listOf(5 to 2), changes)
    }

    @Test
    fun flingManyTurnsReportsPhysicalDelta() {
        items = (1..12).toList()
        value = 12
        setWheel(loop = true)
        column().flingUp()
        composeRule.waitForIdle()
        assertEquals(1, changes.size)
        val (settled, delta) = changes.single()
        assertTrue("many turns, delta $delta", delta > 12)
        // 시작 인덱스 11에서 실제 지난 칸 수만큼 간 자리가 값이다.
        assertEquals(items[wheelIndex(11 + delta, 12)], settled)
    }

    @Test
    fun centerItemChangeEveryPassedItem() {
        setWheel()
        assertEquals(emptyList<Int>(), centers)
        value = 8
        composeRule.waitForIdle()
        assertEquals("external value is not a user move", emptyList<Int>(), centers)
        value = 3
        composeRule.waitForIdle()
        column().dragCells(composeRule, 3f)
        composeRule.waitForIdle()
        assertEquals(listOf(4, 5, 6), centers)
    }

    @Test
    fun rejectedValueSnapsBack() {
        accept = false
        setWheel(withReference = true)
        column().dragCells(composeRule, 2f)
        composeRule.waitForIdle()
        assertEquals(listOf(5 to 2), changes)
        column().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "v3"))
        assertDrawnAlike(column(), reference(), "snapped back to 3")
    }

    @Test
    fun externalValueMovesInstantlyWhenIdle() {
        setWheel(withReference = true)
        reference = 7
        val elapsed = composeRule.elapsedUntilIdle { value = 7 }
        assertTrue("instant, took $elapsed ms", elapsed < WHEEL_MOTION_BASE_MILLIS)
        assertDrawnAlike(column(), reference(), "moved to 7")
        assertEquals(emptyList<Pair<Int, Int>>(), changes)
    }

    @Test
    fun externalValueDuringInteractionResyncsAfter() {
        accept = false
        setWheel(withReference = true)
        column().dragCells(composeRule, 1f, release = false)
        composeRule.waitForIdle()
        val underFinger = column().captureToImage().toPixelMap().buffer
        value = 7
        composeRule.waitForIdle()
        assertTrue("stays under the finger", underFinger.contentEquals(column().captureToImage().toPixelMap().buffer))
        column().releaseStill()
        composeRule.waitForIdle()
        assertEquals(listOf(4 to 1), changes)
        reference = 7
        composeRule.waitForIdle()
        assertDrawnAlike(column(), reference(), "resynced to the latest value")
    }

    @Test
    fun itemsShrinkMidGestureClampsTarget() {
        items = (1..31).toList()
        value = 3
        setWheel()
        composeRule.mainClock.autoAdvance = false
        column().flingUp()
        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }
        items = (1..28).toList()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(28, changes.last().first)
        assertEquals(28, value)
    }

    @Test
    fun itemsAndValueShrinkTogether() {
        shrinkTogether(loop = false)
    }

    @Test
    fun itemsAndValueShrinkTogetherLoop() {
        shrinkTogether(loop = true)
    }

    // #38 계약: 31일 → 28일로 items와 value가 한 번에 줄면 알리지 않고 마지막 칸에 선다.
    private fun shrinkTogether(loop: Boolean) {
        items = (1..31).toList()
        value = 31
        setWheel(loop = loop)
        composeRule.waitForIdle()
        Snapshot.withMutableSnapshot {
            items = (1..28).toList()
            value = 28
        }
        composeRule.waitForIdle()
        assertEquals(emptyList<Pair<Int, Int>>(), changes)
        column().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "v28"))
        column().requestFocus()
        column().performKeyInput { pressKey(Key.DirectionUp) }
        composeRule.waitForIdle()
        assertEquals(listOf(27 to -1), changes)
    }

    @Test
    fun itemLabelChangeRedraws() {
        var prefix by mutableStateOf("a")
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Column(Modifier.width(WheelTestWidth)) {
                    PushlogWheelPicker("group") {
                        PushlogWheelPickerColumn(items, value, { _, _ -> }, WHEEL_COLUMN, itemLabel = { "$prefix$it" })
                    }
                    PushlogWheelPicker("reference group") {
                        PushlogWheelPickerColumn(items, value, { _, _ -> }, WHEEL_REFERENCE, itemLabel = { "b$it" })
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val before = column().captureToImage().toPixelMap().buffer
        assertFalse("labels differ before", before.contentEquals(reference().captureToImage().toPixelMap().buffer))
        prefix = "b"
        composeRule.waitForIdle()
        assertDrawnAlike(column(), reference(), "same items, new labels")
    }

    @Test
    fun keysNotConsumedWhenNothingMoves() {
        value = 9
        setWheel()
        column().requestFocus()
        assertFalse("bounded end", column().performKeyPress(keyDown(NativeKeyEvent.KEYCODE_DPAD_DOWN)))
        assertFalse("bounded end", column().performKeyPress(keyDown(NativeKeyEvent.KEYCODE_MOVE_END)))
        assertTrue("moves", column().performKeyPress(keyDown(NativeKeyEvent.KEYCODE_DPAD_UP)))
        composeRule.waitForIdle()
        assertEquals(listOf(8 to -1), changes)
    }

    @Test
    fun loopEndKeyConsumed() {
        value = 9
        setWheel(loop = true)
        column().requestFocus()
        assertTrue("loop wraps", column().performKeyPress(keyDown(NativeKeyEvent.KEYCODE_DPAD_DOWN)))
        composeRule.waitForIdle()
        assertEquals(listOf(0 to 1), changes)
    }

    @Test
    fun boundedColumnStopsAtEnds() {
        setWheel()
        column().dragCells(composeRule, -20f)
        composeRule.waitForIdle()
        assertEquals(0 to -3, changes.last())
        column().dragCells(composeRule, 30f)
        composeRule.waitForIdle()
        assertEquals(9 to 9, changes.last())
    }

    @Test
    fun loopWraps() {
        items = (1..12).toList()
        value = 12
        setWheel(loop = true)
        column().requestFocus()
        column().performKeyInput { pressKey(Key.DirectionDown) }
        composeRule.waitForIdle()
        assertEquals(listOf(1 to 1), changes)
    }

    @Test
    fun itemTapMovesToItem() {
        setWheel()
        val itemPx = composeRule.wheelItemPx()
        column().performTouchInput { click(center + Offset(0f, itemPx)) }
        composeRule.waitForIdle()
        assertEquals(listOf(4 to 1), changes)
        column().performTouchInput { click(center - Offset(0f, itemPx * 2)) }
        composeRule.waitForIdle()
        assertEquals(2 to -2, changes.last())
    }

    @Test
    fun emptyCellTapIgnored() {
        value = 0
        setWheel()
        val itemPx = composeRule.wheelItemPx()
        column().performTouchInput { click(center - Offset(0f, itemPx)) }
        column().performTouchInput { click(center - Offset(0f, itemPx * 2)) }
        composeRule.waitForIdle()
        assertEquals(emptyList<Pair<Int, Int>>(), changes)
        column().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "v0"))
    }

    // 정착 전에 열이 꺼지면 이동이 끝나도 알리지 않고 value 자리로 돌아간다.
    @Test
    fun disabledMidMotionDoesNotNotify() {
        setWheel(withReference = true)
        column().requestFocus()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        column().performKeyInput { pressKey(Key.DirectionDown) }
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        enabled = false
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(emptyList<Pair<Int, Int>>(), changes)
        column().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "v3"))
        assertDrawnAlike(column(), reference(), "back at 3")
    }

    // 움직이는 중 TalkBack 조절은 진행 중 이동의 목표를 기준으로 가까운 바퀴를 고른다.
    @Test
    fun setProgressMidMotionFromTarget() {
        items = (1..12).toList()
        value = 1
        setWheel(loop = true)
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        column().performSemanticsAction(SemanticsActions.SetProgress) { it(5f) }
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        column().performSemanticsAction(SemanticsActions.SetProgress) { it(10f) }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(listOf(11 to 10), changes)
    }

    @Test
    fun keysUpDownHomeEnd() {
        setWheel()
        column().requestFocus()
        pressAndSettle(Key.DirectionDown)
        assertEquals(4 to 1, changes.last())
        pressAndSettle(Key.DirectionUp)
        assertEquals(3 to -1, changes.last())
        pressAndSettle(Key.MoveHome)
        assertEquals(0 to -3, changes.last())
        pressAndSettle(Key.MoveEnd)
        assertEquals(9 to 9, changes.last())
        pressAndSettle(Key.MoveHome)
        changes.clear()
        column().performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionDown)
        }
        composeRule.waitForIdle()
        assertEquals(listOf(2 to 2), changes)
    }

    @Test
    fun keyRepeatMovesInstantly() {
        setWheel()
        column().requestFocus()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        val before = composeRule.mainClock.currentTime
        val native = NativeKeyEvent(0L, 0L, NativeKeyEvent.ACTION_DOWN, NativeKeyEvent.KEYCODE_DPAD_DOWN, 1)
        column().performKeyPress(KeyEvent(native))
        assertEquals(listOf(4 to 1), changes)
        assertEquals(before, composeRule.mainClock.currentTime)
        composeRule.mainClock.autoAdvance = true
    }

    @Test
    fun disabledAndReadOnly() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Column(Modifier.width(WheelTestWidth)) {
                    PushlogWheelPicker("disabled group", enabled = false) {
                        PushlogWheelPickerColumn(items, value, { v, d -> changes += v to d }, "disabled")
                    }
                    PushlogWheelPicker("read only group", readOnly = true) {
                        PushlogWheelPickerColumn(items, value, { v, d -> changes += v to d }, "read only")
                    }
                }
            }
        }
        val disabled = composeRule.onNodeWithContentDescription("disabled")
        disabled.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
        disabled.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
        disabled.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        disabled.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.RequestFocus))
        disabled.dragCells(composeRule, 2f)
        val readOnly = composeRule.onNodeWithContentDescription("read only")
        readOnly.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Disabled))
        readOnly.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        readOnly.requestFocus()
        readOnly.assertIsFocused()
        assertFalse("read only key not consumed", readOnly.performKeyPress(keyDown(NativeKeyEvent.KEYCODE_DPAD_DOWN)))
        readOnly.performKeyInput { pressKey(Key.DirectionDown) }
        readOnly.dragCells(composeRule, 2f)
        readOnly.performTouchInput { click(center + Offset(0f, composeRule.wheelItemPx())) }
        composeRule.waitForIdle()
        assertEquals(emptyList<Pair<Int, Int>>(), changes)
    }

    @Test
    fun semanticsAdjustable() {
        setWheel()
        column().assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(3f, 0f..9f, 8)))
        column().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "v3"))
        column().performSemanticsAction(SemanticsActions.SetProgress) { it(6f) }
        composeRule.waitForIdle()
        assertEquals(listOf(6 to 3), changes)
        column().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "v6"))
    }

    @Test
    fun dragDoesNotScrollParent() {
        value = 9
        var scroll: ScrollState? = null
        composeRule.setContent {
            val state = rememberScrollState().also { scroll = it }
            PushlogTheme(darkTheme = false) {
                Column(Modifier.width(WheelTestWidth).height(300.dp).verticalScroll(state)) {
                    Wheel(loop = false)
                    Spacer(Modifier.height(1000.dp))
                }
            }
        }
        column().dragCells(composeRule, 5f)
        composeRule.waitForIdle()
        assertEquals(0, scroll!!.value)
        assertEquals(emptyList<Pair<Int, Int>>(), changes)
    }

    @Test
    fun noRecompositionWhileScrolling() {
        setWheel()
        composeRule.waitForIdle()
        val before = textCalls
        column().performTouchInput {
            down(center)
            repeat(20) { moveBy(Offset(0f, -6f)) }
        }
        composeRule.waitForIdle()
        assertEquals("recomposed while scrolling", before, textCalls)
        column().releaseStill()
        composeRule.waitForIdle()
        assertTrue("the wheel moved", changes.isNotEmpty())
    }

    @Test
    fun requireOnBadItems() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent {
                PushlogTheme(darkTheme = false) {
                    PushlogWheelPicker("group") {
                        PushlogWheelPickerColumn(listOf(1, 2), 3, { _, _ -> }, WHEEL_COLUMN)
                    }
                }
            }
        }
    }

    @Test
    fun fontScaleIgnored() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Column(Modifier.width(WheelTestWidth)) {
                    Wheel(loop = false)
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                        PushlogWheelPicker("big") {
                            PushlogWheelPickerColumn(items, value, { _, _ -> }, WHEEL_REFERENCE)
                        }
                    }
                }
            }
        }
        assertDrawnAlike(reference(), column(), "font scale 2 draws like 1")
    }

    private fun keyDown(code: Int) = KeyEvent(NativeKeyEvent(NativeKeyEvent.ACTION_DOWN, code))

    private fun pressAndSettle(key: Key) {
        column().performKeyInput { pressKey(key) }
        composeRule.waitForIdle()
        assertTrue(abs(changes.last().second) > 0)
    }

    private fun setWheel(
        loop: Boolean = false,
        withReference: Boolean = false,
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Column(Modifier.width(WheelTestWidth)) {
                    Wheel(loop)
                    if (withReference) {
                        PushlogWheelPicker("reference group", enabled = enabled) {
                            PushlogWheelPickerColumn(items, reference, { _, _ -> }, WHEEL_REFERENCE, loop = loop)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Wheel(loop: Boolean) {
        PushlogWheelPicker("group", enabled = enabled) {
            PushlogWheelPickerColumn(
                items = items,
                value = value,
                onValueChange = { v, d ->
                    changes += v to d
                    if (accept) value = v
                },
                contentDescription = WHEEL_COLUMN,
                valueText = {
                    textCalls++
                    "v$it"
                },
                loop = loop,
                onCenterItemChange = { index, _ -> centers += index },
            )
        }
    }

    private fun column() = composeRule.onNodeWithContentDescription(WHEEL_COLUMN)

    private fun reference() = composeRule.onNodeWithContentDescription(WHEEL_REFERENCE)
}
