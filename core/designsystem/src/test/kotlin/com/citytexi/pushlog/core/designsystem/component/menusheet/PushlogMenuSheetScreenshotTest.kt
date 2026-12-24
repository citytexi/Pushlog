package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 포커스와 눌림은 프리뷰로 그릴 수 없어 상태를 넣고 직접 찍는다. 배치는 `app-preview`가 찍는다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class PushlogMenuSheetScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sources = List(LABELS.size) { MutableInteractionSource() }

    @Test
    fun focusedFirst() = capture("menu_sheet_focus_first", target = 0, FocusInteraction.Focus())

    @Test
    fun focusedMiddle() = capture("menu_sheet_focus_middle", target = 1, FocusInteraction.Focus())

    @Test
    fun focusedLast() = capture("menu_sheet_focus_last", target = 2, FocusInteraction.Focus())

    @Test
    fun pressedMiddle() = capture("menu_sheet_pressed", target = 1, PressInteraction.Press(Offset.Zero))

    /** 상태를 넣고 전환이 끝난 뒤 한 번만 찍는다. 시계를 멈추고 직접 흘린다. */
    private fun capture(
        name: String,
        target: Int,
        interaction: Interaction,
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                    val icon = rememberVectorPainter(PreviewSampleIcons.Plus)
                    Column(Modifier.background(PushlogTheme.color.bg.layerFloating).padding(16.dp).width(320.dp)) {
                        LABELS.forEachIndexed { index, label ->
                            MenuSheetItemRow(
                                item = PushlogMenuSheetItem(label, {}, prefixIcon = icon),
                                alignStart = true,
                                isFirst = index == 0,
                                isLast = index == LABELS.lastIndex,
                                onClick = {},
                                interactionSource = sources[index],
                            )
                        }
                    }
                }
            }
        }
        composeRule.runOnIdle { sources[target].tryEmit(interaction) }
        composeRule.mainClock.advanceTimeBy(800)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    private object KeyboardMode : InputModeManager {
        override val inputMode = InputMode.Keyboard

        override fun requestInputMode(inputMode: InputMode): Boolean = false
    }

    private companion object {
        val LABELS = listOf("첫 항목", "가운데 항목", "마지막 항목")
    }
}
