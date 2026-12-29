package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** v1 rule은 launch를 그 자리에서 실행해 기기에서의 순서를 재현하지 못한다. 그래서 v2 rule을 쓴다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogPressInsetBackgroundTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var source by mutableStateOf(MutableInteractionSource())
    private var enabled by mutableStateOf(true)
    private var highlighted by mutableStateOf(false)
    private var moved by mutableStateOf(false)
    private var compositions = 0

    @Before
    fun setBox() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                val row =
                    remember {
                        movableContentOf {
                            SideEffect { compositions++ }
                            Box(
                                Modifier
                                    .size(WIDTH.dp, HEIGHT.dp)
                                    .background(BASE)
                                    .pushlogPressInsetBackground(source, PRESSED, INSET.dp, RADIUS.dp, enabled, highlighted),
                            )
                        }
                    }
                if (moved) Box { row() } else row()
            }
        }
        composeRule.waitForIdle()
    }

    // 스크롤 영역 안의 짧은 탭은 손을 뗀 뒤에 Press와 Release가 잇달아 온다.
    @Test
    fun releaseRightAfterPressReturnsToIdle() {
        val idle = pixels()
        val press = PressInteraction.Press(Offset.Zero)
        emit(press, PressInteraction.Release(press))
        assertEquals(idle, pixels())
    }

    @Test
    fun pressRightAfterReleaseStaysPressed() {
        val first = PressInteraction.Press(Offset.Zero)
        emit(first)
        val pressed = pixels()
        assertTrue("$pressed", PRESSED.toArgb() in pressed)
        emit(PressInteraction.Release(first), PressInteraction.Press(Offset.Zero))
        assertEquals(pressed, pixels())
    }

    @Test
    fun pressedBackgroundIsInset() {
        emit(PressInteraction.Press(Offset.Zero))
        val row = middleRow()
        val density = composeRule.density.density
        val inset = (INSET * density).toInt()
        assertEquals((WIDTH * density).toInt() - 2 * inset, row.count { it == PRESSED.toArgb() })
        assertEquals("left edge", inset, row.indexOf(PRESSED.toArgb()))
    }

    @Test
    fun highlightDrawsSameBackground() {
        val idle = pixels()
        val press = PressInteraction.Press(Offset.Zero)
        emit(press)
        val pressed = pixels()
        emit(PressInteraction.Release(press))
        assertEquals(idle, pixels())

        highlighted = true
        assertEquals(pressed, pixels())
        highlighted = false
        assertEquals(idle, pixels())
    }

    @Test
    fun disabledDrawsNothing() {
        val idle = pixels()
        enabled = false
        composeRule.waitForIdle()
        emit(PressInteraction.Press(Offset.Zero))
        assertEquals(idle, pixels())
        highlighted = true
        assertEquals(idle, pixels())
    }

    @Test
    fun newInteractionSourceClearsPress() {
        val idle = pixels()
        emit(PressInteraction.Press(Offset.Zero))
        val pressed = pixels()
        assertTrue("$pressed", PRESSED.toArgb() in pressed)

        source = MutableInteractionSource()
        assertEquals(idle, pixels())
        emit(PressInteraction.Press(Offset.Zero))
        assertEquals("new source is tracked", pressed, pixels())
    }

    @Test
    fun reattachedNodeClearsPress() {
        val idle = pixels()
        emit(PressInteraction.Press(Offset.Zero))
        val pressed = pixels()
        assertTrue("$pressed", PRESSED.toArgb() in pressed)

        moved = true
        assertEquals(idle, pixels())
        emit(PressInteraction.Press(Offset.Zero))
        assertEquals("press is tracked again", pressed, pixels())
    }

    @Test
    fun animationDoesNotRecompose() {
        val before = compositions
        emit(PressInteraction.Press(Offset.Zero))
        assertTrue(PRESSED.toArgb() in pixels())
        assertEquals(before, compositions)
    }

    private fun emit(vararg interactions: PressInteraction) {
        composeRule.runOnIdle { interactions.forEach { assertTrue(source.tryEmit(it)) } }
        composeRule.waitForIdle()
    }

    /** 색마다 칠해진 픽셀 수. 모서리에서 섞인 색도 함께 센다. */
    private fun pixels(): Map<Int, Int> {
        composeRule.waitForIdle()
        val image = composeRule.onRoot().captureToImage().toPixelMap()
        return (0 until image.height)
            .flatMap { y -> (0 until image.width).map { x -> image[x, y].toArgb() } }
            .groupingBy { it }
            .eachCount()
    }

    private fun middleRow(): List<Int> {
        val image = composeRule.onRoot().captureToImage().toPixelMap()
        val y = (HEIGHT * composeRule.density.density / 2).toInt()
        return (0 until image.width).map { image[it, y].toArgb() }
    }

    private companion object {
        const val WIDTH = 100
        const val HEIGHT = 40
        const val INSET = 8
        const val RADIUS = 12
        val BASE = Color(0xFF00FF00)
        val PRESSED = Color(0xFFFF0000)
    }
}
