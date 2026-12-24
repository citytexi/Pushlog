package com.citytexi.pushlog.core.designsystem.component.pagebanner

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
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
class PushlogPageBannerScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val source = MutableInteractionSource()
    private val icon = ColorPainter(Color.Black)
    private var windowInputMode: InputModeManager? = null

    @Test
    fun pressedLight() = capturePressed("page_banner_pressed_light", darkTheme = false)

    @Test
    fun pressedDark() = capturePressed("page_banner_pressed_dark", darkTheme = true)

    @Test
    fun focusedLight() = captureFocused("page_banner_focus_light", darkTheme = false)

    @Test
    fun focusedDark() = captureFocused("page_banner_focus_dark", darkTheme = true)

    @Test
    fun innerFocusLight() = captureInnerFocus("light", darkTheme = false)

    @Test
    fun innerFocusDark() = captureInnerFocus("dark", darkTheme = true)

    @Test
    fun rtlLight() = captureRtl("page_banner_rtl_light", darkTheme = false)

    @Test
    fun rtlDark() = captureRtl("page_banner_rtl_dark", darkTheme = true)

    /** variant마다 평소 모습 아래에 눌린 모습을 둔다. */
    private fun capturePressed(
        name: String,
        darkTheme: Boolean,
    ) {
        show(darkTheme) {
            listOf(PushlogPageBannerVariant.NEUTRAL_WEAK, PushlogPageBannerVariant.MAGIC).forEach {
                Actionable(it)
                Actionable(it, source)
            }
        }
        composeRule.runOnIdle { source.tryEmit(PressInteraction.Press(Offset.Zero)) }
        capture(name)
    }

    private fun captureFocused(
        name: String,
        darkTheme: Boolean,
    ) {
        show(darkTheme) { PushlogPageBannerVariant.entries.forEach { Actionable(it, source) } }
        composeRule.runOnIdle { source.tryEmit(FocusInteraction.Focus()) }
        capture(name)
    }

    /** 포커스는 한 번에 하나뿐이라 대상마다 한 장씩 찍는다. */
    private fun captureInnerFocus(
        theme: String,
        darkTheme: Boolean,
    ) {
        val variants = listOf(PushlogPageBannerVariant.NEUTRAL_WEAK, PushlogPageBannerVariant.INFORMATIVE_SOLID)
        show(darkTheme) {
            variants.forEach {
                PushlogDismissiblePageBanner("닫는 안내입니다.", {}, Modifier.testTag("close_${it.name}"), it)
                PushlogPageBanner(
                    description = "버튼이 있는 안내입니다.",
                    modifier = Modifier.testTag("action_${it.name}"),
                    variant = it,
                    action = PushlogPageBannerAction("자세히 보기") {},
                )
            }
        }
        // 실제 창도 키보드 모드여야 버튼이 포커스를 받는다.
        composeRule.runOnIdle { windowInputMode?.requestInputMode(InputMode.Keyboard) }
        variants.flatMap { listOf("close_${it.name}", "action_${it.name}") }.forEach { tag ->
            composeRule.onNode(hasClickAction() and hasAnyAncestor(hasTestTag(tag))).requestFocus()
            capture("page_banner_focus_${tag.lowercase()}_$theme")
        }
    }

    private fun captureRtl(
        name: String,
        darkTheme: Boolean,
    ) {
        show(darkTheme, LayoutDirection.Rtl) {
            listOf(
                PushlogPageBannerVariant.NEUTRAL_WEAK,
                PushlogPageBannerVariant.INFORMATIVE_SOLID,
                PushlogPageBannerVariant.MAGIC,
            ).forEach { Actionable(it) }
        }
        capture(name)
    }

    @Composable
    private fun Actionable(
        variant: PushlogPageBannerVariant,
        interactionSource: MutableInteractionSource? = null,
    ) = PushlogActionablePageBanner(
        description = "안내 글입니다.",
        onClick = {},
        variant = variant,
        title = variant.name,
        prefixIcon = icon,
        interactionSource = interactionSource,
    )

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
