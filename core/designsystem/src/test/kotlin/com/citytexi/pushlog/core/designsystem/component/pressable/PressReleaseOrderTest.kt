package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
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
class PressReleaseOrderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()

    @Before
    fun setBox() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(100.dp).pushlogPressable(
                            interactionSource = source,
                            color = BASE,
                            pressedColor = PRESSED,
                            shape = RoundedCornerShape(0.dp),
                            enabled = true,
                            loading = false,
                            onClick = {},
                        ),
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    // 스크롤 영역 안의 짧은 탭은 손을 뗀 뒤에 Press와 Release가 잇달아 온다.
    @Test
    fun releaseRightAfterPressReturnsToIdle() {
        val idle = surfacePixels()
        val press = PressInteraction.Press(Offset.Zero)
        emit(press, PressInteraction.Release(press))
        assertEquals(idle, surfacePixels())
    }

    @Test
    fun pressRightAfterReleaseStaysPressed() {
        val first = PressInteraction.Press(Offset.Zero)
        emit(first)
        val pressed = surfacePixels()
        assertTrue("$pressed", PRESSED.toArgb() in pressed)
        emit(PressInteraction.Release(first), PressInteraction.Press(Offset.Zero))
        assertEquals(pressed, surfacePixels())
    }

    private fun emit(vararg interactions: PressInteraction) {
        composeRule.runOnIdle { interactions.forEach { assertTrue(source.tryEmit(it)) } }
        composeRule.waitForIdle()
    }

    /** 가운데 가로줄에서 표면 색마다 칠해진 픽셀 수. 색과 축소를 함께 잰다. */
    private fun surfacePixels(): Map<Int, Int> {
        val image = composeRule.onRoot().captureToImage().toPixelMap()
        val row = (0 until image.width).map { image[it, image.height / 2].toArgb() }
        return row.filter { it == BASE.toArgb() || it == PRESSED.toArgb() }.groupingBy { it }.eachCount()
    }

    private companion object {
        val BASE = Color(0xFF00FF00)
        val PRESSED = Color(0xFFFF0000)
    }
}
