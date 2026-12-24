package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.CRITICAL_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.CRITICAL_WEAK
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.INFORMATIVE_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.INFORMATIVE_WEAK
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.MAGIC
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.NEUTRAL_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.NEUTRAL_WEAK
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.POSITIVE_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.POSITIVE_WEAK
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.WARNING_SOLID
import com.citytexi.pushlog.core.designsystem.component.pagebanner.PushlogPageBannerVariant.WARNING_WEAK
import com.citytexi.pushlog.core.designsystem.component.pressable.PressableGradient
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.LightPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.PushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.toBrush
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageBannerColorsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lightColorsMatchSeed() = assertColors(darkTheme = false, LightPushlogColors)

    @Test
    fun darkColorsMatchSeed() = assertColors(darkTheme = true, DarkPushlogColors)

    private fun assertColors(
        darkTheme: Boolean,
        colors: PushlogColors,
    ) {
        val actual = mutableMapOf<PushlogPageBannerVariant, Triple<Color, Color, Color>>()
        val gradients = mutableMapOf<PushlogPageBannerVariant, PressableGradient?>()
        val rings = mutableMapOf<PushlogPageBannerVariant, Color>()
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                PushlogPageBannerVariant.entries.forEach {
                    actual[it] = Triple(it.surfaceColor(), it.pressedSurfaceColor(), it.contentColor())
                    gradients[it] = it.gradient()
                    rings[it] = it.focusRingColor()
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(expectedColors(colors), actual)
        val magic = PressableGradient(colors.gradient.glowMagic.toBrush(88f), colors.gradient.glowMagicPressed.toBrush(88f))
        assertEquals(PushlogPageBannerVariant.entries.associateWith { if (it == MAGIC) magic else null }, gradients)
        assertEquals(expectedRings(colors), rings)
    }

    /** 값은 (배경, 눌림 배경, 글자)다. */
    private fun expectedColors(colors: PushlogColors): Map<PushlogPageBannerVariant, Triple<Color, Color, Color>> {
        val bg = colors.bg
        val fg = colors.fg
        return mapOf(
            NEUTRAL_WEAK to Triple(bg.neutralWeak, bg.neutralWeakPressed, fg.neutral),
            NEUTRAL_SOLID to Triple(bg.neutralSolid, bg.neutralSolidPressed, fg.onNeutralSolid),
            INFORMATIVE_WEAK to Triple(bg.informativeWeak, bg.informativeWeakPressed, fg.informativeContrast),
            INFORMATIVE_SOLID to Triple(bg.informativeSolid, bg.informativeSolidPressed, fg.onInformativeSolid),
            POSITIVE_WEAK to Triple(bg.positiveWeak, bg.positiveWeakPressed, fg.positiveContrast),
            POSITIVE_SOLID to Triple(bg.positiveSolid, bg.positiveSolidPressed, fg.onPositiveSolid),
            WARNING_WEAK to Triple(bg.warningWeak, bg.warningWeakPressed, fg.warningContrast),
            WARNING_SOLID to Triple(bg.warningSolid, bg.warningSolidPressed, fg.onWarningSolid),
            CRITICAL_WEAK to Triple(bg.criticalWeak, bg.criticalWeakPressed, fg.criticalContrast),
            CRITICAL_SOLID to Triple(bg.criticalSolid, bg.criticalSolidPressed, fg.onCriticalSolid),
            MAGIC to Triple(bg.transparent, bg.transparent, fg.neutral),
        )
    }

    private fun expectedRings(colors: PushlogColors): Map<PushlogPageBannerVariant, Color> {
        val solid =
            mapOf(
                NEUTRAL_SOLID to colors.fg.onNeutralSolid,
                INFORMATIVE_SOLID to colors.fg.onInformativeSolid,
                POSITIVE_SOLID to colors.fg.onPositiveSolid,
                WARNING_SOLID to colors.fg.onWarningSolid,
                CRITICAL_SOLID to colors.fg.onCriticalSolid,
            )
        return PushlogPageBannerVariant.entries.associateWith { solid[it] ?: Color.Unspecified }
    }
}
