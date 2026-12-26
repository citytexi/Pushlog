package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutTone.CRITICAL
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutTone.INFORMATIVE
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutTone.MAGIC
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutTone.NEUTRAL
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutTone.POSITIVE
import com.citytexi.pushlog.core.designsystem.component.callout.PushlogCalloutTone.WARNING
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
class CalloutColorsTest {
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
        val actual = mutableMapOf<PushlogCalloutTone, Triple<Color, Color, Color>>()
        val gradients = mutableMapOf<PushlogCalloutTone, PressableGradient?>()
        composeRule.setContent {
            PushlogTheme(darkTheme = darkTheme) {
                PushlogCalloutTone.entries.forEach {
                    actual[it] = Triple(it.surfaceColor(), it.pressedSurfaceColor(), it.contentColor())
                    gradients[it] = it.gradient()
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(expectedColors(colors), actual)
        val magic = PressableGradient(colors.gradient.glowMagic.toBrush(88f), colors.gradient.glowMagicPressed.toBrush(88f))
        assertEquals(PushlogCalloutTone.entries.associateWith { if (it == MAGIC) magic else null }, gradients)
    }

    /** 값은 (배경, 눌림 배경, 글자)다. */
    private fun expectedColors(colors: PushlogColors): Map<PushlogCalloutTone, Triple<Color, Color, Color>> {
        val bg = colors.bg
        val fg = colors.fg
        return mapOf(
            NEUTRAL to Triple(bg.neutralWeak, bg.neutralWeakPressed, fg.neutral),
            INFORMATIVE to Triple(bg.informativeWeak, bg.informativeWeakPressed, fg.informativeContrast),
            POSITIVE to Triple(bg.positiveWeak, bg.positiveWeakPressed, fg.positiveContrast),
            WARNING to Triple(bg.warningWeak, bg.warningWeakPressed, fg.warningContrast),
            CRITICAL to Triple(bg.criticalWeak, bg.criticalWeakPressed, fg.criticalContrast),
            MAGIC to Triple(bg.transparent, bg.transparent, fg.neutral),
        )
    }
}
