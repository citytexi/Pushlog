package com.citytexi.pushlog.core.designsystem.component.callout

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 눌림과 포커스는 프리뷰로 그릴 수 없어 상태를 넣고 직접 찍는다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class PushlogCalloutScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()
    private val icon = ColorPainter(Color.Black)
    private var windowInputMode: InputModeManager? = null

    @Test
    fun pressedLight() = captureState("callout_pressed_light", darkTheme = false, PressInteraction.Press(Offset.Zero))

    @Test
    fun pressedDark() = captureState("callout_pressed_dark", darkTheme = true, PressInteraction.Press(Offset.Zero))

    @Test
    fun focusedLight() = captureState("callout_focus_light", darkTheme = false, FocusInteraction.Focus())

    @Test
    fun focusedDark() = captureState("callout_focus_dark", darkTheme = true, FocusInteraction.Focus())

    @Test
    fun innerFocusLight() = captureInnerFocus("light", darkTheme = false)

    @Test
    fun innerFocusDark() = captureInnerFocus("dark", darkTheme = true)

    @Test
    fun rtlLight() = captureRtl("callout_rtl_light", darkTheme = false)

    @Test
    fun rtlDark() = captureRtl("callout_rtl_dark", darkTheme = true)

    /** 톤마다 평소 모습 아래에 [interaction]을 넣은 모습을 둔다. */
    private fun captureState(
        name: String,
        darkTheme: Boolean,
        interaction: Interaction,
    ) {
        show(darkTheme) {
            listOf(PushlogCalloutTone.NEUTRAL, PushlogCalloutTone.MAGIC).forEach { tone ->
                PushlogActionableCallout("평소 모습입니다.", {}, tone = tone, title = tone.name, prefixIcon = icon)
                PushlogActionableCallout(
                    description = "상태를 넣은 모습입니다.",
                    onClick = {},
                    tone = tone,
                    title = tone.name,
                    prefixIcon = icon,
                    interactionSource = source,
                )
            }
        }
        composeRule.runOnIdle { source.tryEmit(interaction) }
        capture(name)
    }

    private fun captureInnerFocus(
        theme: String,
        darkTheme: Boolean,
    ) {
        show(darkTheme) {
            PushlogDismissibleCallout(
                description = "닫기 버튼 가까이까지 이어지는 조금 긴 안내 글입니다.",
                onDismissRequest = {},
                prefixIcon = icon,
                link = PushlogCalloutLink("자세히 보기") {},
            )
        }
        // 실제 창도 키보드 모드여야 버튼과 링크가 포커스를 받는다.
        composeRule.runOnIdle { windowInputMode?.requestInputMode(InputMode.Keyboard) }
        val isClose = hasContentDescription("닫기")
        captureFocused("callout_focus_close_$theme", isClose)
        captureFocused("callout_focus_link_$theme", hasClickAction() and !isClose)
    }

    private fun captureFocused(
        name: String,
        target: SemanticsMatcher,
    ) {
        composeRule.onNode(target).requestFocus()
        capture(name)
    }

    private fun captureRtl(
        name: String,
        darkTheme: Boolean,
    ) {
        show(darkTheme, LayoutDirection.Rtl) {
            listOf(PushlogCalloutTone.NEUTRAL, PushlogCalloutTone.MAGIC).forEach {
                PushlogActionableCallout("안내 글입니다.", {}, tone = it, title = it.name, prefixIcon = icon)
            }
        }
        capture(name)
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private fun show(
        darkTheme: Boolean,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = composeRule.setContent {
        windowInputMode = LocalInputModeManager.current
        PushlogTheme(darkTheme = darkTheme) {
            CompositionLocalProvider(LocalInputModeManager provides KeyboardMode, LocalLayoutDirection provides direction) {
                Column(
                    Modifier.background(PushlogTheme.color.bg.layerDefault).padding(16.dp).width(320.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) { content() }
            }
        }
    }

    private object KeyboardMode : InputModeManager {
        override val inputMode = InputMode.Keyboard

        override fun requestInputMode(inputMode: InputMode): Boolean = false
    }
}
