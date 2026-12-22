package com.citytexi.pushlog.preview.component

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h1600dp-mdpi")
class PushlogPopoverPreviewScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the placement picker anchors the popover to its centered button`() {
        composeRule.setContent { PushlogTheme(darkTheme = false) { PushlogPopoverPreviewContent() } }
        composeRule.onNodeWithText("BOTTOM_END").performClick()
        val button = composeRule.onNode(hasText("Open at the placement") and hasClickAction())
        val anchor = button.getBoundsInRoot()
        button.performClick()
        val popover = composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "BOTTOM_END")).getBoundsInRoot()
        assertEquals(anchor.right, popover.right)
        assertEquals(anchor.bottom + 8.dp, popover.top)
        assertEquals(400f, ((anchor.left + anchor.right) / 2).value, absoluteTolerance = 1f)
    }
}
