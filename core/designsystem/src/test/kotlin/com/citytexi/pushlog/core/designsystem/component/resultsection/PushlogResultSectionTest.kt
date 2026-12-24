package com.citytexi.pushlog.core.designsystem.component.resultsection

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogResultSectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var title by mutableStateOf<String?>(TITLE)
    private var description by mutableStateOf<String?>(DESCRIPTION)
    private var primary by mutableStateOf<PushlogResultSectionAction?>(null)
    private var secondary by mutableStateOf<PushlogResultSectionAction?>(null)

    @Test
    fun actionsInvokeCallbacks() {
        var primaryClicks = 0
        var secondaryClicks = 0
        primary = PushlogResultSectionAction(PRIMARY, onClick = { primaryClicks++ })
        secondary = PushlogResultSectionAction(SECONDARY, onClick = { secondaryClicks++ })
        show()

        composeRule.onNodeWithText(PRIMARY).performClick()
        assertEquals(1, primaryClicks)
        assertEquals(0, secondaryClicks)
        composeRule.onNodeWithText(SECONDARY).performClick()
        assertEquals(1, primaryClicks)
        assertEquals(1, secondaryClicks)
    }

    @Test
    fun disabledAndLoadingActionsIgnoreClicks() {
        var clicks = 0
        primary = PushlogResultSectionAction(PRIMARY, onClick = { clicks++ }, enabled = false)
        secondary = PushlogResultSectionAction(SECONDARY, onClick = { clicks++ }, loading = true)
        show()

        composeRule.onNodeWithText(PRIMARY).performClick()
        composeRule.onNodeWithText(SECONDARY).performClick()
        assertEquals(0, clicks)

        primary = PushlogResultSectionAction(PRIMARY, onClick = { clicks++ }, loading = true)
        secondary = PushlogResultSectionAction(SECONDARY, onClick = { clicks++ }, enabled = false)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(PRIMARY).performClick()
        composeRule.onNodeWithText(SECONDARY).performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun titleIsHeading() {
        show()

        composeRule.onNodeWithText(TITLE).assert(isHeading())
        composeRule.onNodeWithText(DESCRIPTION).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))
    }

    @Test
    fun missingElementsAreNotDrawn() {
        description = null
        show()
        assertNodes(texts = 1, buttons = 0)

        title = null
        description = DESCRIPTION
        assertNodes(texts = 1, buttons = 0)
        composeRule.onNodeWithText(DESCRIPTION).assertExists()

        description = null
        primary = PushlogResultSectionAction(PRIMARY, onClick = {})
        assertNodes(texts = 1, buttons = 1)

        primary = null
        assertNodes(texts = 0, buttons = 0)
    }

    @Test
    fun sizeMetricsUseThemeTokens() {
        val actual = mutableMapOf<PushlogResultSectionSize, List<Any>>()
        val expected = mutableMapOf<PushlogResultSectionSize, List<Any>>()
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                val typography = PushlogTheme.typography
                val dimension = PushlogTheme.dimension
                PushlogResultSectionSize.entries.forEach { size ->
                    size.metrics().let {
                        actual[size] = listOf(it.titleStyle, it.descriptionStyle, it.textGap, it.textBottom)
                    }
                }
                expected[PushlogResultSectionSize.MEDIUM] =
                    listOf(typography.t5Bold, typography.t4Regular, dimension.x2, dimension.x6)
                expected[PushlogResultSectionSize.LARGE] =
                    listOf(typography.t8Bold, typography.t5Regular, dimension.x3, dimension.x7)
            }
        }

        composeRule.runOnIdle { assertEquals(expected, actual) }
    }

    private fun assertNodes(
        texts: Int,
        buttons: Int,
    ) {
        composeRule.waitForIdle()
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).assertCountEquals(texts)
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(buttons)
    }

    private fun show() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogResultSection(
                    title = title,
                    description = description,
                    primaryAction = primary,
                    secondaryAction = secondary,
                )
            }
        }
    }

    private companion object {
        const val TITLE = "아직 알림이 없어요"
        const val DESCRIPTION = "알림을 받으면 여기에 모여요"
        const val PRIMARY = "새로 고침"
        const val SECONDARY = "도움말"
    }
}
