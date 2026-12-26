package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.bodyImage
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.CRITICAL_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.INFORMATIVE_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.NEUTRAL_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.NEUTRAL_WEAK
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.POSITIVE_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.WARNING_SOLID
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

/** 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-mdpi")
class PageBannerFocusRingTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()
    private var windowInputMode: InputModeManager? = null

    @Test
    fun ringPlacementLight() = assertRings(darkTheme = false, LightPushlogColors)

    @Test
    fun ringPlacementDark() = assertRings(darkTheme = true, DarkPushlogColors)

    @Test
    fun closeRingLight() = assertCloseRings(darkTheme = false, LightPushlogColors)

    @Test
    fun closeRingDark() = assertCloseRings(darkTheme = true, DarkPushlogColors)

    @Test
    fun actionRingLight() = assertActionRings(darkTheme = false, LightPushlogColors)

    @Test
    fun actionRingDark() = assertActionRings(darkTheme = true, DarkPushlogColors)

    private fun assertRings(
        darkTheme: Boolean,
        colors: PushlogColors,
    ) {
        val rings = colors.rings()
        show(darkTheme) {
            rings.keys.forEach { PushlogActionablePageBanner("본문", {}, Modifier.testTag(it.name), it, interactionSource = source) }
        }
        composeRule.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        rings.forEach { (variant, pair) ->
            val (surface, ring) = pair
            val expected =
                if (variant == NEUTRAL_WEAK) {
                    listOf(ring, ring, surface, surface, surface)
                } else {
                    listOf(surface, surface, ring, ring, surface)
                }
            assertEdges(composeRule.bodyImage(variant.name), expected)
        }
    }

    private fun assertCloseRings(
        darkTheme: Boolean,
        colors: PushlogColors,
    ) = assertButtonRings(darkTheme, colors) { PushlogDismissiblePageBanner("본문", {}, Modifier.testTag(it.name), it) }

    private fun assertActionRings(
        darkTheme: Boolean,
        colors: PushlogColors,
    ) = assertButtonRings(darkTheme, colors) {
        // 본문이 한 줄이면 action의 판정 영역이 배너 위로 1px 나가 그 변의 배경이 배너가 아니다.
        PushlogPageBanner("본문\n본문", Modifier.testTag(it.name), it, action = PushlogPageBannerAction("보기") {})
    }

    /** 배너 안의 버튼마다 실제로 포커스를 주고, 고리가 판정 영역의 가장 바깥 2dp인지 본다. */
    private fun assertButtonRings(
        darkTheme: Boolean,
        colors: PushlogColors,
        banner: @Composable (PushlogPageBannerVariant) -> Unit,
    ) {
        val rings = colors.rings()
        show(darkTheme) { rings.keys.forEach { banner(it) } }
        // 실제 창도 키보드 모드여야 버튼이 포커스를 받는다.
        composeRule.runOnIdle { windowInputMode?.requestInputMode(InputMode.Keyboard) }
        rings.forEach { (variant, pair) ->
            val (surface, ring) = pair
            val button = composeRule.onNode(hasClickAction() and hasAnyAncestor(hasTestTag(variant.name)))
            button.requestFocus()
            assertEdges(button.captureToImage().toPixelMap(), listOf(ring, ring, surface, surface))
        }
    }

    /** variant마다의 (배경, 배경 위에 보이는 고리). */
    private fun PushlogColors.rings(): Map<PushlogPageBannerVariant, Pair<Color, Color>> =
        mapOf(
            NEUTRAL_SOLID to (bg.neutralSolid to fg.onNeutralSolid),
            INFORMATIVE_SOLID to (bg.informativeSolid to fg.onInformativeSolid),
            POSITIVE_SOLID to (bg.positiveSolid to fg.onPositiveSolid),
            WARNING_SOLID to (bg.warningSolid to fg.onWarningSolid),
            CRITICAL_SOLID to (bg.criticalSolid to fg.onCriticalSolid),
            NEUTRAL_WEAK to (bg.neutralWeak to stroke.focusRing),
        ).mapValues { (_, pair) ->
            // onWarningSolid는 반투명이라 배경 위에 겹친 색이 보인다.
            pair.first to pair.second.compositeOver(pair.first)
        }

    private fun show(
        darkTheme: Boolean,
        content: @Composable () -> Unit,
    ) = composeRule.setContent {
        windowInputMode = LocalInputModeManager.current
        PushlogTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                Column(Modifier.width(300.dp)) { content() }
            }
        }
    }

    /** 네 변의 가운데에서 안쪽으로 가며 본 픽셀이 [expected]와 같다. */
    private fun assertEdges(
        image: PixelMap,
        expected: List<Color>,
    ) {
        val centerX = image.width / 2
        val centerY = image.height / 2
        expected.forEachIndexed { distance, color ->
            assertColor(color, image[distance, centerY], tolerance = 0.01f)
            assertColor(color, image[centerX, distance], tolerance = 0.01f)
            assertColor(color, image[image.width - 1 - distance, centerY], tolerance = 0.01f)
            assertColor(color, image[centerX, image.height - 1 - distance], tolerance = 0.01f)
        }
    }
}
