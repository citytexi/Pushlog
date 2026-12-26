package com.citytexi.pushlog.core.designsystem.component.dismissbutton

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DismissButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var clicks = 0

    @Before
    fun show() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Box(Modifier.padding(40.dp)) {
                    Box(Modifier.testTag(SLOT)) {
                        DismissButton(onClick = { clicks++ }, iconColor = Color.Black, focusRingShape = RoundedCornerShape(8.dp))
                    }
                }
            }
        }
    }

    @Test
    fun isNamedButton() {
        val config = button().fetchSemanticsNode().config
        assertEquals(listOf("닫기"), config[SemanticsProperties.ContentDescription])
        assertEquals(Role.Button, config[SemanticsProperties.Role])
    }

    @Test
    fun touchAreaIsLargerThanSlot() {
        button().assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp)
        composeRule.onNodeWithTag(SLOT).assertWidthIsEqualTo(16.dp).assertHeightIsEqualTo(16.dp)
    }

    @Test
    fun everyClickCallsBack() {
        button().performTouchInput { click() }
        button().performTouchInput { click(Offset(1f, 1f)) }
        assertEquals(2, clicks)
    }

    private fun button() = composeRule.onNode(hasClickAction())

    private companion object {
        const val SLOT = "slot"
    }
}
