package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w600dp-h600dp")
class PushlogPressableSurfaceTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()
    private var lastPress: PressInteraction.Press? = null

    @Test
    fun contentScaleUsesSurfaceSize() {
        setWideContentSurface()
        press()
        val d = composeRule.density.density
        val row = centerRow()
        val content = row.count { it == CONTENT.toArgb() }
        val surface = row.count { it == BASE.toArgb() || it == PRESSED.toArgb() }
        val bySurface = (100 * d * pressedScaleFactor(300 * d, 40 * d, d)).roundToInt()
        val byContent = (100 * d * pressedScaleFactor(100 * d, 20 * d, d)).roundToInt()
        assertTrue("content $content should be near $bySurface", abs(content - bySurface) <= 1)
        assertNotEquals("ratio must not come from the content's own size", byContent, content)
        // 줄어든 내용의 양 끝은 소수 픽셀이라 두 색이 섞인 픽셀이 한 개씩 생긴다. 그래서 허용 오차가 2다.
        assertTrue("surface does not shrink: ${surface + content}", abs(surface + content - (300 * d).roundToInt()) <= 2)
        assertEquals("left edge stays painted", PRESSED.toArgb(), row.first())
        assertEquals("right edge stays painted", PRESSED.toArgb(), row.last())
    }

    @Test
    fun contentScaleKeepsSurfaceColorSwap() {
        setWideContentSurface()
        press()
        val image = capture()
        val x = (5 * composeRule.density.density).roundToInt()
        assertEquals(PRESSED.toArgb(), image[x, image.height / 2].toArgb())
    }

    @Test
    fun singleSelectionSurfaceIsRadioButton() {
        var clicks = 0
        setSurface(selected = true, selectionMode = PressableSelectionMode.SINGLE, onClick = { clicks++ })
        val node = composeRule.onNodeWithTag(TAG)
        node
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
        assertFalse(node.fetchSemanticsNode().config.contains(SemanticsProperties.ToggleableState))
        node.performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun toggleSelectionSurfaceStaysCheckbox() {
        setSurface(selected = false)
        composeRule
            .onNodeWithTag(TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsOff()
    }

    @Test
    fun pressedBorderShowsOnlyWhilePressed() {
        setSurface(scaleScope = PressScaleScope.CONTENT, pressedBorder = BorderStroke(4.dp, BORDER))
        assertEquals(BASE.toArgb(), borderPixel())
        press()
        assertEquals(BORDER.toArgb(), borderPixel())
        release()
        assertEquals(BASE.toArgb(), borderPixel())
    }

    @Test
    fun pressedBorderHiddenWhenDisabled() {
        setSurface(enabled = false, scaleScope = PressScaleScope.CONTENT, pressedBorder = BorderStroke(4.dp, BORDER))
        press()
        assertEquals(BASE.toArgb(), borderPixel())
    }

    // 내용이 표면을 다 덮고 있다가 줄면 그 아래의 구분선이 드러난다.
    @Test
    fun dividerStaysWhenContentShrinks() {
        setSurface(scaleScope = PressScaleScope.CONTENT, bottomDivider = BorderStroke(1.dp, BORDER)) {
            Box(Modifier.fillMaxSize().background(CONTENT))
        }
        assertEquals("below the content", setOf(CONTENT.toArgb()), rowFromBottom(0))
        press()
        assertEquals("keeps the full width", setOf(BORDER.toArgb()), rowFromBottom(0))
        assertFalse("1dp thick", BORDER.toArgb() in rowFromBottom(1))
    }

    @Test
    fun readOnlySurfaceIsFocusableAndDisabledInSemantics() {
        var clicks = 0
        setSurface(readOnly = true, onClick = { clicks++ }) { BasicText(LABEL) }
        val node = composeRule.onNodeWithTag(TAG)
        node
            .assertTextEquals(LABEL)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        node.requestFocus()
        node.assertIsFocused()
        node.performTouchInput { click() }
        composeRule.waitForIdle()
        assertEquals(0, clicks)
    }

    @Test
    fun readOnlySurfaceShowsNoPressedColor() {
        setSurface(readOnly = true)
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag(TAG).performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(300)
        // 같은 source를 쓰는 다른 요소가 눌린 경우처럼 Press를 직접 넣어도 눌림 모양이 없어야 한다.
        press()
        val image = capture()
        assertEquals(BASE.toArgb(), image[image.width / 2, image.height / 2].toArgb())
        // 축소되면 가장자리 픽셀이 표면 밖이 된다. 가장자리까지 표면 색이면 줄지 않은 것이다.
        val row = centerRow()
        assertTrue("surface does not shrink", row.all { it == BASE.toArgb() })
    }

    @Test
    fun readOnlySurfaceHidesPressedBorderAndContentScale() {
        setSurface(readOnly = true, scaleScope = PressScaleScope.CONTENT, pressedBorder = BorderStroke(4.dp, BORDER)) {
            Box(Modifier.size(50.dp).background(CONTENT))
        }
        val before = centerRow()
        press()
        assertEquals("no pressed border", BASE.toArgb(), borderPixel())
        assertEquals("content does not shrink", before, centerRow())
    }

    @Test
    fun readOnlyRejectsSelectionSurface() {
        assertThrows(IllegalArgumentException::class.java) {
            setSurface(selected = true, readOnly = true)
        }
    }

    @Test
    fun disabledWinsOverReadOnly() {
        setSurface(enabled = false, readOnly = true)
        val node = composeRule.onNodeWithTag(TAG)
        node.assertIsNotEnabled()
        // 포커스를 받을 수 없는 노드에는 RequestFocus 동작이 없어 requestFocus()가 실행되지 않는다. 그래서 포커스 키와 동작이 모두 없는지 본다.
        node
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.RequestFocus))
    }

    private fun setWideContentSurface() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogPressableSurface(
                    color = BASE,
                    pressedColor = PRESSED,
                    shape = RectangleShape,
                    enabled = true,
                    onClick = {},
                    modifier = Modifier.testTag(TAG).size(300.dp, 40.dp),
                    scaleScope = PressScaleScope.CONTENT,
                    interactionSource = source,
                ) {
                    Box(Modifier.size(100.dp, 20.dp).background(CONTENT))
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun setSurface(
        enabled: Boolean = true,
        selected: Boolean? = null,
        selectionMode: PressableSelectionMode = PressableSelectionMode.TOGGLE,
        scaleScope: PressScaleScope = PressScaleScope.SELF,
        pressedBorder: BorderStroke? = null,
        bottomDivider: BorderStroke? = null,
        readOnly: Boolean = false,
        size: Dp = 100.dp,
        onClick: () -> Unit = {},
        content: @Composable () -> Unit = {},
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogPressableSurface(
                    color = BASE,
                    pressedColor = PRESSED,
                    shape = RectangleShape,
                    enabled = enabled,
                    onClick = onClick,
                    modifier = Modifier.testTag(TAG).size(size),
                    readOnly = readOnly,
                    selected = selected,
                    selectionMode = selectionMode,
                    scaleScope = scaleScope,
                    pressedBorder = pressedBorder,
                    bottomDivider = bottomDivider,
                    interactionSource = source,
                    content = content,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun capture(): PixelMap = composeRule.onNodeWithTag(TAG).captureToImage().toPixelMap()

    private fun centerRow(): List<Int> {
        val image = capture()
        val y = image.height / 2
        return (0 until image.width).map { image[it, y].toArgb() }
    }

    /** 바닥에서 [dp] 위에 있는 가로줄의 색들. */
    private fun rowFromBottom(dp: Int): Set<Int> {
        val image = capture()
        val y = image.height - 1 - (dp * composeRule.density.density).roundToInt()
        return (0 until image.width).map { image[it, y].toArgb() }.toSet()
    }

    private fun borderPixel(): Int {
        val image = capture()
        return image[composeRule.density.density.roundToInt(), image.height / 2].toArgb()
    }

    /** 비활성에서는 탭 처리가 Press를 내보내지 않으므로 상호작용을 직접 주입해 표면 자체의 방어를 본다. */
    private fun press() {
        composeRule.runOnIdle { lastPress = PressInteraction.Press(Offset.Zero).also { source.tryEmit(it) } }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
    }

    private fun release() {
        composeRule.runOnIdle { lastPress?.let { source.tryEmit(PressInteraction.Release(it)) } }
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
    }

    private companion object {
        const val TAG = "surface"
        val BASE = Color(0xFF00FF00)
        val PRESSED = Color(0xFFFF0000)
        val CONTENT = Color(0xFFFFFF00)
        val BORDER = Color(0xFF0000FF)
        const val LABEL = "label"
    }
}
