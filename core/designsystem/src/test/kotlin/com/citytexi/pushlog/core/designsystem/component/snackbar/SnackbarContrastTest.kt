package com.citytexi.pushlog.core.designsystem.component.snackbar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.citytexi.pushlog.core.designsystem.theme.color.DarkPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.LightPushlogColors
import com.citytexi.pushlog.core.designsystem.theme.color.PushlogColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** 막대가 쓰는 색이 막대 바탕(`bg.neutralSolid`) 위에서 읽히는지 본다. */
class SnackbarContrastTest {
    @Test
    fun light() = assertReadable(LightPushlogColors, LightSnackbarAccentColors)

    @Test
    fun dark() = assertReadable(DarkPushlogColors, DarkSnackbarAccentColors)

    private fun assertReadable(
        colors: PushlogColors,
        accents: SnackbarAccentColors,
    ) {
        val background = colors.bg.neutralSolid
        assertAtLeast("message", TEXT_MIN, colors.fg.onNeutralSolid, background)
        assertAtLeast("action", TEXT_MIN, accents.action, background)
        assertAtLeast("positive", NON_TEXT_MIN, accents.positive, background)
        assertAtLeast("critical", NON_TEXT_MIN, accents.critical, background)
    }

    private fun assertAtLeast(
        name: String,
        min: Double,
        foreground: Color,
        background: Color,
    ) {
        val la = foreground.luminance()
        val lb = background.luminance()
        val ratio = (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
        assertTrue("$name contrast $ratio < $min", ratio >= min)
    }

    private companion object {
        const val TEXT_MIN = 4.5
        const val NON_TEXT_MIN = 3.0
    }
}
