package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.CRITICAL_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.INFORMATIVE_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.NEUTRAL_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.NEUTRAL_WEAK
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.POSITIVE_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.WARNING_SOLID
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

/** 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class PageBannerFocusRingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()

    @Test
    fun ringPlacementLight() = assertRings(darkTheme = false, LightPushlogColors)

    @Test
    fun ringPlacementDark() = assertRings(darkTheme = true, DarkPushlogColors)

    private fun assertRings(
        darkTheme: Boolean,
        colors: PushlogColors,
    ) {
        val bg = colors.bg
        val fg = colors.fg
        // 값은 (배경, 고리)다.
        val solids =
            mapOf(
                NEUTRAL_SOLID to (bg.neutralSolid to fg.onNeutralSolid),
                INFORMATIVE_SOLID to (bg.informativeSolid to fg.onInformativeSolid),
                POSITIVE_SOLID to (bg.positiveSolid to fg.onPositiveSolid),
                WARNING_SOLID to (bg.warningSolid to fg.onWarningSolid),
                CRITICAL_SOLID to (bg.criticalSolid to fg.onCriticalSolid),
            )
        showFocused(darkTheme, solids.keys + NEUTRAL_WEAK)
        solids.forEach { (variant, pair) ->
            val (surface, color) = pair
            // onWarningSolid는 반투명이라 배경 위에 겹친 색이 보인다.
            val ring = color.compositeOver(surface)
            assertEdges(variant, listOf(surface, surface, ring, ring, surface))
        }
        val ring = colors.stroke.focusRing
        assertEdges(NEUTRAL_WEAK, listOf(ring, ring, bg.neutralWeak, bg.neutralWeak, bg.neutralWeak))
    }

    private fun showFocused(
        darkTheme: Boolean,
        variants: Set<PushlogPageBannerVariant>,
    ) {
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                    Column(Modifier.width(300.dp)) {
                        variants.forEach {
                            PushlogActionablePageBanner("본문", {}, Modifier.testTag(it.name), it, interactionSource = source)
                        }
                    }
                }
            }
        }
        composeRule.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        composeRule.waitForIdle()
    }

    /** 네 변의 가운데에서 안쪽으로 가며 본 픽셀이 [expected]와 같다. */
    private fun assertEdges(
        variant: PushlogPageBannerVariant,
        expected: List<Color>,
    ) {
        val image = composeRule.bodyImage(variant.name)
        val centerX = image.width / 2
        val centerY = image.height / 2
        expected.forEachIndexed { distance, color ->
            assertColor(color, image[distance, centerY], tolerance = 0.01f)
            assertColor(color, image[centerX, distance], tolerance = 0.01f)
            assertColor(color, image[image.width - 1 - distance, centerY], tolerance = 0.01f)
            assertColor(color, image[centerX, image.height - 1 - distance], tolerance = 0.01f)
        }
    }

    private object KeyboardMode : InputModeManager {
        override val inputMode = InputMode.Keyboard

        override fun requestInputMode(inputMode: InputMode): Boolean = false
    }
}
