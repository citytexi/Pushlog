package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.component.pressable.KeyboardMode
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.LightPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.PushlogColors
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val PAGE = "page"

/** callout은 [PAGE]의 (20, 20)에 놓인 260x50이다. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class CalloutFocusRingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var windowInputMode: InputModeManager? = null

    @Test
    fun rootRingLight() = assertRootRing(darkTheme = false, LightPushlogColors)

    @Test
    fun rootRingDark() = assertRootRing(darkTheme = true, DarkPushlogColors)

    @Test
    fun closeRingLight() = assertCloseRing(darkTheme = false, LightPushlogColors)

    @Test
    fun closeRingDark() = assertCloseRing(darkTheme = true, DarkPushlogColors)

    private fun assertRootRing(
        darkTheme: Boolean,
        colors: PushlogColors,
    ) {
        showFocused(darkTheme) { PushlogActionableCallout("본문", {}) }
        val page = colors.bg.layerDefault
        assertOutside(gap = page, ring = colors.stroke.focusRing, beyond = page, beyondEnd = page)
    }

    private fun assertCloseRing(
        darkTheme: Boolean,
        colors: PushlogColors,
    ) {
        showFocused(darkTheme) { PushlogDismissibleCallout("본문", {}) }
        val surface = colors.bg.neutralWeak
        // 끝 쪽 고리는 callout의 가장자리 밖에 그려진다.
        assertOutside(gap = surface, ring = colors.stroke.focusRing, beyond = surface, beyondEnd = colors.bg.layerDefault)
    }

    private fun showFocused(
        darkTheme: Boolean,
        callout: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            windowInputMode = LocalInputModeManager.current
            PushlogTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                    Box(
                        Modifier
                            .testTag(PAGE)
                            .width(300.dp)
                            .background(PushlogTheme.color.bg.layerDefault)
                            .padding(20.dp),
                    ) { callout() }
                }
            }
        }
        // 실제 창도 키보드 모드여야 버튼이 포커스를 받는다.
        composeRule.runOnIdle { windowInputMode?.requestInputMode(InputMode.Keyboard) }
        composeRule.onNode(hasClickAction()).requestFocus()
    }

    /** 누르는 영역의 네 변 가운데에서 바깥으로 2px은 [gap], 다음 2px은 [ring], 그다음은 [beyond]다. 끝 쪽만 [beyondEnd]다. */
    private fun assertOutside(
        gap: Color,
        ring: Color,
        beyond: Color,
        beyondEnd: Color,
    ) {
        val target = composeRule.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        val left = target.left.value.toInt()
        val top = target.top.value.toInt()
        val right = target.right.value.toInt() - 1
        val bottom = target.bottom.value.toInt() - 1
        val centerX = (left + right) / 2
        val centerY = (top + bottom) / 2
        val image = composeRule.bodyImage(PAGE)
        listOf(gap, gap, ring, ring, beyond).forEachIndexed { index, color ->
            val distance = index + 1
            assertColor(color, image[left - distance, centerY], tolerance = 0.01f)
            assertColor(color, image[centerX, top - distance], tolerance = 0.01f)
            assertColor(color, image[centerX, bottom + distance], tolerance = 0.01f)
        }
        listOf(gap, gap, ring, ring, beyondEnd).forEachIndexed { index, color ->
            assertColor(color, image[right + index + 1, centerY], tolerance = 0.01f)
        }
    }
}
