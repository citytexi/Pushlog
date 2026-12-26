package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.BottomSheetCloseButton
import com.citytexi.pushlog.core.designsystem.component.checkbox.PushlogCheckbox
import com.citytexi.pushlog.core.designsystem.component.inputbutton.PushlogInputButton
import com.citytexi.pushlog.core.designsystem.component.overlay.OverlayBody
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.component.quantitypicker.PushlogQuantityPicker
import com.citytexi.pushlog.core.designsystem.component.searchinput.PushlogSearchInput
import com.citytexi.pushlog.core.designsystem.component.selectbox.PushlogSelectBox
import com.citytexi.pushlog.core.designsystem.component.selectbox.PushlogSelectBoxType
import com.citytexi.pushlog.core.designsystem.component.switches.PushlogSwitch
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 표면은 [PAGE]의 (20, 20)에 놓인 100x40이다. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogFocusRingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val inputMode = FakeInputModeManager()
    private val source = MutableInteractionSource()
    private var enabled by mutableStateOf(true)
    private var focusRingColor by mutableStateOf(Color.Unspecified)
    private var windowInputMode: InputModeManager? = null

    @Test
    fun keyboardFocusDrawsRingOutsideGap() {
        showSurface()
        composeRule.onNode(hasClickAction()).requestFocus()
        val pixels = page()
        // 표면 끝에서 2dp 띄우고 2dp 두께.
        listOf(17, 16).forEach { assertColor(RING, pixels[70, it]) }
        listOf(18, 19, 15).forEach { assertColor(PAGE_COLOR, pixels[70, it]) }
        assertColor(RING, pixels[17, 40])
        assertColor(RING, pixels[122, 40])
        assertColor(RING, pixels[70, 62])
        assertColor(SURFACE, pixels[70, 20])
        assertEquals("no layout change", 100.dp, composeRule.onNode(hasClickAction()).getUnclippedBoundsInRoot().width)
    }

    @Test
    fun ringFollowsShape() {
        showSurface(cornerRadius = 12)
        composeRule.onNode(hasClickAction()).requestFocus()
        val pixels = page()
        // 모서리 반지름은 띄운 만큼 커져 표면과 나란하다. 네모난 고리라면 (17, 17)이 칠해진다.
        assertColor(PAGE_COLOR, pixels[17, 17])
        // 반지름 15인 가운데 선이 모서리 원의 중심 (32, 32)에서 45도로 지나는 자리.
        assertColor(RING, pixels[21, 21], tolerance = 0.15f)
    }

    @Test
    fun ringUsesGivenColor() {
        showSurface()
        composeRule.onNode(hasClickAction()).requestFocus()
        assertColor(RING, page()[70, 17])
        composeRule.runOnIdle { focusRingColor = Color.Magenta }
        assertColor(Color.Magenta, page()[70, 17])
        composeRule.runOnIdle { focusRingColor = Color.Unspecified }
        assertColor(RING, page()[70, 17])
    }

    @Test
    fun ringDisappearsOnceTouched() {
        showSurface()
        // 버튼은 터치 모드로 바뀌면 포커스를 잃을 수 있어, 포커스가 남은 경우를 직접 넣는다.
        composeRule.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        assertColor(RING, page()[70, 17])
        composeRule.runOnIdle { inputMode.inputMode = InputMode.Touch }
        assertNoRing()
        composeRule.runOnIdle { inputMode.inputMode = InputMode.Keyboard }
        assertColor(RING, page()[70, 17])
    }

    @Test
    fun focusWhileTouchingDrawsNothing() {
        inputMode.inputMode = InputMode.Touch
        showSurface()
        composeRule.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        assertNoRing()
        composeRule.onNode(hasClickAction()).performTouchInput { click() }
        assertNoRing()
    }

    @Test
    fun ringLeavesWithFocus() {
        showSurface()
        composeRule.onNode(hasClickAction()).requestFocus()
        assertColor(RING, page()[70, 17])
        enabled = false
        assertNoRing()
    }

    @Test
    fun checkboxRingSurroundsMarkOnly() {
        show { PushlogCheckbox(ToggleableState.Off, {}, label = "라벨", modifier = Modifier.width(200.dp)) }
        composeRule.onNode(hasClickAction()).requestFocus()
        val ring = ringBounds()
        assertTrue("mark is square: $ring", ring.first.count() in 20..40 && ring.first.count() == ring.second.count())
    }

    @Test
    fun switchRingSurroundsTrack() {
        show { PushlogSwitch(false, {}, label = "라벨", modifier = Modifier.width(200.dp)) }
        composeRule.onNode(hasClickAction()).requestFocus()
        val ring = ringBounds()
        assertTrue("track is wide: $ring", ring.first.count() in ring.second.count() + 5..80)
    }

    @Test
    fun selectBoxHasOneRingAroundCard() {
        show {
            PushlogSelectBox(
                label = "라벨",
                selected = false,
                onClick = {},
                type = PushlogSelectBoxType.MULTIPLE,
                modifier = Modifier.width(200.dp).testTag("card"),
            )
        }
        composeRule.onNode(hasClickAction()).requestFocus()
        val pixels = page()
        val card = composeRule.onNodeWithTag("card").getUnclippedBoundsInRoot()
        assertEquals(20 - 4..219 + 4, ringBounds().first)
        val inside = (22 until 218).sumOf { x -> (22 until card.bottom.value.toInt() - 2).count { y -> pixels.isRing(x, y) } }
        assertEquals("mark has no ring of its own", 0, inside)
    }

    // 판정 영역이 그리는 자리보다 크다. 고리는 보이는 버튼을 따른다.
    @Test
    fun quantityButtonRingFollowsVisibleButton() {
        show { PushlogQuantityPicker(3, {}, min = 1, max = 9, contentDescription = "수량", modifier = Modifier.testTag("picker")) }
        val picker = composeRule.onNodeWithTag("picker").getUnclippedBoundsInRoot()
        composeRule.onAllNodes(hasClickAction())[0].requestFocus()
        val ring = ringBounds()
        val expected = (picker.bottom - picker.top).value.toInt()
        assertTrue("ring $ring in $picker", ring.second.count() <= expected + 8)
    }

    @Test
    fun sheetCloseButtonRingSurroundsVisibleCircle() {
        show { BottomSheetCloseButton(onClick = {}) }
        composeRule.onNode(hasClickAction()).requestFocus()
        // 보이는 원은 28dp, 판정 영역은 44dp다.
        assertEquals(20 - 4..47 + 4, ringBounds().first)
    }

    // 지우기 아이콘은 20dp, 판정 영역은 44dp다. 입력 칸도 44dp 높이에서 자르므로 판정 영역을 따르면 위아래가 잘린다.
    @Test
    fun searchClearButtonRingSurroundsIcon() {
        show { PushlogSearchInput(rememberTextFieldState("커피"), {}, Modifier.width(200.dp)) }
        composeRule.onNodeWithContentDescription("지우기").requestFocus()
        val (x, y) = ringBounds()
        assertEquals(28 to 28, x.count() to y.count())
        assertEquals("centred in the 44dp row", 20 + 8, y.first)
    }

    @Test
    fun inputButtonClearRingSurroundsIcon() {
        show { PushlogInputButton("커피", {}, Modifier.width(200.dp), onClear = {}, contentDescription = "음료") }
        composeRule.onNodeWithContentDescription("지우기").requestFocus()
        val (x, y) = ringBounds()
        assertEquals(30 to 30, x.count() to y.count())
    }

    // 스크롤하는 본문은 위아래 끝에서 자른다. PushlogPopover와 PushlogBottomSheet의 KDoc이 알리는 4dp면 고리가 다 보인다.
    @Test
    fun verticalBodyPaddingKeepsRingOfFirstAndLastItem() {
        show {
            OverlayBody(PaddingValues(vertical = 4.dp), null, fogHeight = 20.dp, fogColor = PAGE_COLOR) {
                PushlogPressableSurface(SURFACE, SURFACE, RectangleShape, true, {}, Modifier.size(100.dp, 40.dp)) {}
            }
        }
        composeRule.onNode(hasClickAction()).requestFocus()
        assertEquals(40 + 8, ringBounds().second.count())
    }

    private fun showSurface(cornerRadius: Int = 0) =
        show {
            PushlogPressableSurface(
                color = SURFACE,
                pressedColor = SURFACE,
                shape = RoundedCornerShape(cornerRadius.dp),
                enabled = enabled,
                onClick = {},
                modifier = Modifier.size(100.dp, 40.dp),
                focusRingColor = focusRingColor,
                interactionSource = source,
            ) {}
        }

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            windowInputMode = LocalInputModeManager.current
            PushlogTheme(darkTheme = false) {
                CompositionLocalProvider(LocalInputModeManager provides inputMode) {
                    Box(
                        Modifier
                            .testTag(PAGE)
                            .size(300.dp)
                            .background(PAGE_COLOR)
                            .padding(20.dp),
                    ) { content() }
                }
            }
        }
        // 실제 창도 키보드 모드여야 버튼이 포커스를 받는다.
        composeRule.runOnIdle { windowInputMode?.requestInputMode(InputMode.Keyboard) }
    }

    private fun page(): PixelMap {
        composeRule.waitForIdle()
        return composeRule.bodyImage(PAGE)
    }

    private fun assertNoRing() {
        val pixels = page()
        for (x in 0 until pixels.width) for (y in 0 until pixels.height) assertTrue("ring at $x, $y", !pixels.isRing(x, y))
    }

    /** 고리 색 픽셀이 차지하는 가로와 세로 범위. */
    private fun ringBounds(): Pair<IntRange, IntRange> {
        val pixels = page()
        val points = (0 until pixels.width).flatMap { x -> (0 until pixels.height).filter { pixels.isRing(x, it) }.map { x to it } }
        assertTrue("ring is drawn", points.isNotEmpty())
        return (points.minOf { it.first }..points.maxOf { it.first }) to (points.minOf { it.second }..points.maxOf { it.second })
    }

    private fun PixelMap.isRing(
        x: Int,
        y: Int,
    ): Boolean = this[x, y].let { it.blue - it.red > 0.5f }

    private class FakeInputModeManager : InputModeManager {
        override var inputMode by mutableStateOf(InputMode.Keyboard)

        override fun requestInputMode(inputMode: InputMode): Boolean = false
    }

    private companion object {
        const val PAGE = "page"
        val PAGE_COLOR = Color.White
        val SURFACE = LightPalette.gray200
        val RING = LightPalette.blue600
    }
}
