package com.citytexi.pushlog.core.designsystem.component.pressable

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.component.overlay.changeNow
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** v1 rule은 launch를 그 자리에서 실행해 snap이 한 프레임 늦는 경우를 재현하지 못한다. 그래서 v2 rule을 쓴다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PressableGradientTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var source by mutableStateOf(MutableInteractionSource())
    private var gradient by mutableStateOf<PressableGradient?>(GRADIENT)
    private var color by mutableStateOf(Color.Transparent)
    private var pressedColor by mutableStateOf(Color.Transparent)
    private var drawOnApply = false
    private var drawnOnApply: Color? = null
    private var onSolidApplied: () -> Unit = {}

    @Test
    fun gradientSwitchesOnPress() {
        setSurface()
        assertColor(IDLE_BRUSH, center())
        composeRule.mainClock.autoAdvance = false
        val press = PressInteraction.Press(Offset.Zero)
        emit(press)
        composeRule.mainClock.advanceTimeByFrame()
        assertColor(PRESSED_BRUSH, center())
        emit(PressInteraction.Release(press))
        composeRule.mainClock.advanceTimeByFrame()
        assertColor(IDLE_BRUSH, center())
    }

    // 스크롤 영역 안의 짧은 탭은 손을 뗀 뒤에 Press와 Release가 잇달아 온다.
    @Test
    fun releaseRightAfterPressReturnsToIdle() {
        setSurface()
        val press = PressInteraction.Press(Offset.Zero)
        emit(press, PressInteraction.Release(press))
        assertColor(IDLE_BRUSH, center())
    }

    @Test
    fun pressSurvivesColorToGradient() {
        useSolid()
        setSurface()
        val press = PressInteraction.Press(Offset.Zero)
        emit(press)
        assertColor(PRESSED_SOLID, center())
        composeRule.runOnIdle { useGradient() }
        assertColor(PRESSED_BRUSH, center())
        emit(PressInteraction.Release(press))
        assertColor(IDLE_BRUSH, center())
    }

    @Test
    fun pressSurvivesGradientToColor() {
        setSurface()
        val press = PressInteraction.Press(Offset.Zero)
        emit(press)
        assertColor(PRESSED_BRUSH, center())
        composeRule.runOnIdle { useSolid() }
        assertColor(PRESSED_SOLID, center())
        emit(PressInteraction.Release(press))
        assertColor(IDLE_SOLID, center())
    }

    @Test
    fun gradientToColorNeverShowsBehind() {
        setSurface()
        composeRule.mainClock.autoAdvance = false
        drawOnApply = true
        composeRule.runOnUiThread { useSolid() }
        val frames = nextFrames()
        assertColor(IDLE_SOLID, checkNotNull(drawnOnApply))
        assertTrue("reaches the solid color: $frames", isClose(frames.last(), IDLE_SOLID))
        frames.forEach { assertTrue("only the old or the new background: $frames", isClose(it, IDLE_BRUSH) || isClose(it, IDLE_SOLID)) }
    }

    // 앞선 전환이 도는 중에 snap하면 그 전환이 멈추기를 기다린다. 그 사이에 온 눌림도 마지막 목표가 되어야 한다.
    @Test
    fun pressWhileSnappingEndsPressed() {
        useSolid()
        setSurface()
        composeRule.mainClock.autoAdvance = false
        composeRule.changeNow { useGradient() }
        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }
        val press = PressInteraction.Press(Offset.Zero)
        onSolidApplied = {
            onSolidApplied = {}
            assertTrue(source.tryEmit(press))
        }
        composeRule.changeNow { useSolid() }
        val frames = nextFrames()
        assertTrue("only a background or its press: $frames", frames.all { isClose(it, IDLE_BRUSH) || isClose(it, PRESSED_SOLID) })
        assertColor(PRESSED_SOLID, frames.last())
        emit(PressInteraction.Release(press))
        assertColor(IDLE_SOLID, nextFrames().last())
    }

    // snap이 끝난 뒤에도 애니메이션 값을 다시 읽어야 눌림이 보인다.
    @Test
    fun pressAnimatesAfterGradientToColor() {
        setSurface()
        drawOnApply = true
        composeRule.runOnIdle { useSolid() }
        assertColor(IDLE_SOLID, center())
        composeRule.mainClock.autoAdvance = false
        emit(PressInteraction.Press(Offset.Zero))
        val frames = nextFrames()
        assertTrue("$frames", frames.any { !isClose(it, IDLE_SOLID) && !isClose(it, PRESSED_SOLID) })
        assertColor(PRESSED_SOLID, frames.last())
    }

    @Test
    fun colorToColorStillAnimates() {
        useSolid()
        setSurface()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { color = PRESSED_SOLID }
        val frames = nextFrames()
        assertTrue("$frames", frames.any { !isClose(it, IDLE_SOLID) && !isClose(it, PRESSED_SOLID) })
        assertColor(PRESSED_SOLID, frames.last())
    }

    @Test
    fun replacingInteractionSourceClearsPress() {
        setSurface()
        emit(PressInteraction.Press(Offset.Zero))
        assertColor(PRESSED_BRUSH, center())
        composeRule.runOnIdle { source = MutableInteractionSource() }
        assertColor(IDLE_BRUSH, center())
    }

    @Test
    fun movingClearsGradientPress() {
        assertMoveClearsPress(idle = IDLE_BRUSH, pressed = PRESSED_BRUSH)
    }

    @Test
    fun movingClearsColorPress() {
        useSolid()
        assertMoveClearsPress(idle = IDLE_SOLID, pressed = PRESSED_SOLID)
    }

    @Test
    fun rejectsSelectableGradient() {
        assertThrows(IllegalArgumentException::class.java) { setSurface(selected = false) }
    }

    @Test
    fun rejectsReadOnlyGradient() {
        assertThrows(IllegalArgumentException::class.java) { setSurface(readOnly = true) }
    }

    private fun useSolid() {
        gradient = null
        color = IDLE_SOLID
        pressedColor = PRESSED_SOLID
    }

    private fun useGradient() {
        gradient = GRADIENT
        color = Color.Transparent
        pressedColor = Color.Transparent
    }

    /** 누른 채 다른 부모로 옮기면 같은 노드가 떨어졌다 다시 붙는다. */
    private fun assertMoveClearsPress(
        idle: Color,
        pressed: Color,
    ) {
        var moved by mutableStateOf(false)
        composeRule.setContent {
            val surface = remember { movableContentOf { Surface() } }
            PushlogTheme(darkTheme = false) {
                Box(Modifier.testTag(TAG).background(BEHIND)) {
                    if (moved) Box { surface() } else surface()
                }
            }
        }
        emit(PressInteraction.Press(Offset.Zero))
        assertColor(pressed, center())
        composeRule.runOnIdle { moved = true }
        assertColor(idle, center())
    }

    @Composable
    private fun Surface(
        selected: Boolean? = null,
        readOnly: Boolean = false,
    ) = PushlogPressableSurface(
        color = color,
        pressedColor = pressedColor,
        shape = RectangleShape,
        enabled = true,
        onClick = {},
        modifier = Modifier.size(SIZE_DP.dp),
        readOnly = readOnly,
        selected = selected,
        gradient = gradient,
        interactionSource = source,
    ) {}

    private fun setSurface(
        selected: Boolean? = null,
        readOnly: Boolean = false,
    ) {
        composeRule.setContent {
            val view = LocalView.current
            val solid = gradient == null
            // launch한 snap보다 먼저 그려지는 프레임을 만든다.
            SideEffect {
                if (drawOnApply && solid && drawnOnApply == null) drawnOnApply = drawNow(view)
                if (solid) onSolidApplied()
            }
            PushlogTheme(darkTheme = false) {
                Box(Modifier.testTag(TAG).background(BEHIND)) {
                    Surface(selected, readOnly)
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun emit(vararg interactions: PressInteraction) =
        composeRule.runOnUiThread { interactions.forEach { assertTrue(source.tryEmit(it)) } }

    private fun drawNow(view: View): Color {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val center = (SIZE_DP / 2 * composeRule.density.density).toInt()
        return Color(bitmap.getPixel(center, center))
    }

    private fun center(): Color {
        composeRule.waitForIdle()
        return composeRule.bodyImage(TAG).let { it[it.width / 2, it.height / 2] }
    }

    /** 단색 전환이 끝나고도 남을 만큼 프레임마다 찍은 가운데 색. */
    private fun nextFrames(): List<Color> =
        List(FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            center()
        }

    private fun isClose(
        a: Color,
        b: Color,
    ): Boolean = abs(a.red - b.red) < 0.02f && abs(a.green - b.green) < 0.02f && abs(a.blue - b.blue) < 0.02f

    private companion object {
        const val TAG = "page"
        const val SIZE_DP = 100
        const val FRAMES = 20
        val BEHIND = Color.Red
        val IDLE_BRUSH = Color.Blue
        val PRESSED_BRUSH = Color.Cyan
        val GRADIENT = PressableGradient(SolidColor(IDLE_BRUSH), SolidColor(PRESSED_BRUSH))
        val IDLE_SOLID = Color.Green
        val PRESSED_SOLID = Color.Black
    }
}
