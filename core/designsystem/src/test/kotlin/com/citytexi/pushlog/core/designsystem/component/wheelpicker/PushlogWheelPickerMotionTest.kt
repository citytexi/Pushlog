package com.citytexi.pushlog.core.designsystem.component.wheelpicker

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PushlogWheelPickerMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableIntStateOf(3)
    private val changes = mutableListOf<Pair<Int, Int>>()

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun snapUsesSeedDuration() {
        setWheel()
        composeRule.mainClock.autoAdvance = false
        column().performTouchInput { click(center + Offset(0f, composeRule.wheelItemPx())) }
        // 1칸은 220 + 40 = 260ms. 애니메이션은 탭 뒤 첫 프레임에 시작하므로 259ms 시점엔 아직 움직이는 중이다.
        composeRule.mainClock.advanceTimeBy(ONE_CELL_MILLIS - 1, ignoreFrameDuration = true)
        assertEquals(emptyList<Pair<Int, Int>>(), changes)
        // 시작 프레임과 끝 프레임의 어긋남(각 한 프레임)만큼 더 가면 정착한다.
        composeRule.mainClock.advanceTimeBy(FRAME_SLACK_MILLIS, ignoreFrameDuration = true)
        assertEquals(listOf(4 to 1), changes)
        composeRule.mainClock.autoAdvance = true
    }

    @Test
    fun reduceMotionSnapsEverything() {
        composeRule.setAnimatorScale(0f)
        setWheel()
        val tap = composeRule.elapsedUntilIdle { column().performTouchInput { click(center + Offset(0f, composeRule.wheelItemPx())) } }
        assertTrue("tap took $tap ms", tap < WHEEL_MOTION_BASE_MILLIS)
        assertEquals(4 to 1, changes.last())
        column().requestFocus()
        val key = composeRule.elapsedUntilIdle { column().performKeyInput { pressKey(Key.DirectionDown) } }
        assertTrue("key took $key ms", key < WHEEL_MOTION_BASE_MILLIS)
        assertEquals(5 to 1, changes.last())
        column().flingUp()
        val fling = composeRule.elapsedUntilIdle {}
        assertTrue("fling took $fling ms", fling < WHEEL_MOTION_BASE_MILLIS)
        // 끈 거리(묶음 높이, 5칸 남짓)보다 멀리 간다. 감속 목표 칸으로 곧바로 옮긴 것이다.
        assertTrue("fling delta ${changes.last().second}", changes.last().second > FLING_DRAG_CELLS)
    }

    private fun setWheel() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogWheelPicker("group", Modifier.width(WheelTestWidth)) {
                    PushlogWheelPickerColumn((0..99).toList(), value, { v, d ->
                        changes += v to d
                        value = v
                    }, WHEEL_COLUMN)
                }
            }
        }
    }

    private fun column() = composeRule.onNodeWithContentDescription(WHEEL_COLUMN)

    private companion object {
        const val ONE_CELL_MILLIS = 260L
        const val FRAME_SLACK_MILLIS = 48L
        const val FLING_DRAG_CELLS = 6
    }
}
