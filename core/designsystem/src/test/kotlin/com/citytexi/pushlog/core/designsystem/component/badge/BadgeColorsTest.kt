package com.citytexi.pushlog.core.designsystem.component.badge

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeTone.BRAND
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeTone.CRITICAL
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeTone.INFORMATIVE
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeTone.NEUTRAL
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeTone.POSITIVE
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeTone.WARNING
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeVariant.OUTLINE
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeVariant.SOLID
import com.citytexi.pushlog.core.designsystem.component.badge.PushlogBadgeVariant.WEAK
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPalette
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.LightPalette
import com.citytexi.pushlog.core.designsystem.theme.color.LightPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.PushlogColors
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BadgeColorsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun lightColorsMatchSeed() = assertColors(darkTheme = false, expectedColors(LightPushlogColors, LightPalette.gray800))

    @Test
    fun darkColorsMatchSeed() = assertColors(darkTheme = true, expectedColors(DarkPushlogColors, DarkPalette.gray800))

    private fun assertColors(
        darkTheme: Boolean,
        expected: Map<Pair<PushlogBadgeVariant, PushlogBadgeTone>, Triple<Color, Color, Color>>,
    ) {
        val actual = mutableMapOf<Pair<PushlogBadgeVariant, PushlogBadgeTone>, Triple<Color, Color, Color>>()
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                PushlogBadgeVariant.entries.forEach { variant ->
                    PushlogBadgeTone.entries.forEach { tone ->
                        actual[variant to tone] =
                            Triple(tone.surfaceColor(variant), tone.contentColor(variant), tone.borderColor(variant))
                    }
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(18, actual.size)
        assertEquals(expected, actual)
    }

    /** 값은 (배경, 글자, 테두리)다. */
    private fun expectedColors(
        colors: PushlogColors,
        gray800: Color,
    ): Map<Pair<PushlogBadgeVariant, PushlogBadgeTone>, Triple<Color, Color, Color>> {
        val bg = colors.bg
        val fg = colors.fg
        val stroke = colors.stroke
        val none = Color.Transparent
        return mapOf(
            (WEAK to NEUTRAL) to Triple(bg.neutralWeak, fg.neutralMuted, none),
            (WEAK to BRAND) to Triple(bg.brandWeak, fg.brandContrast, none),
            (WEAK to INFORMATIVE) to Triple(bg.informativeWeak, fg.informativeContrast, none),
            (WEAK to POSITIVE) to Triple(bg.positiveWeak, fg.positiveContrast, none),
            (WEAK to WARNING) to Triple(bg.warningWeak, fg.warningContrast, none),
            (WEAK to CRITICAL) to Triple(bg.criticalWeak, fg.criticalContrast, none),
            (SOLID to NEUTRAL) to Triple(gray800, fg.onNeutralSolid, none),
            (SOLID to BRAND) to Triple(bg.brandSolid, fg.onBrandSolid, none),
            (SOLID to INFORMATIVE) to Triple(bg.informativeSolid, fg.onInformativeSolid, none),
            (SOLID to POSITIVE) to Triple(bg.positiveSolid, fg.onPositiveSolid, none),
            (SOLID to WARNING) to Triple(bg.warningSolid, fg.onWarningSolid, none),
            (SOLID to CRITICAL) to Triple(bg.criticalSolid, fg.onCriticalSolid, none),
            (OUTLINE to NEUTRAL) to Triple(none, fg.neutralMuted, stroke.neutralWeak),
            (OUTLINE to BRAND) to Triple(none, fg.brand, stroke.brandWeak),
            (OUTLINE to INFORMATIVE) to Triple(none, fg.informative, stroke.informativeWeak),
            (OUTLINE to POSITIVE) to Triple(none, fg.positive, stroke.positiveWeak),
            (OUTLINE to WARNING) to Triple(none, fg.warning, stroke.warningWeak),
            (OUTLINE to CRITICAL) to Triple(none, fg.critical, stroke.criticalWeak),
        )
    }
}
