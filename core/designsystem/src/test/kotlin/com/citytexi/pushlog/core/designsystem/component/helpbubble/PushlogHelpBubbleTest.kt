package com.citytexi.pushlog.core.designsystem.component.helpbubble

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import com.citytexi.pushlog.core.designsystem.component.overlay.POPUP_BODY
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.popupBody
import com.citytexi.pushlog.core.designsystem.component.overlay.popupRoot
import com.citytexi.pushlog.core.designsystem.component.overlay.tapScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogHelpBubbleTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val host = HelpBubbleHost()

    @Test
    fun anchorToggleClosesOnce() {
        composeRule.setContent { host.Page() }
        composeRule.tapScreen(HelpBubbleHost.CenterAnchor.center)
        assertNotNull("first tap", composeRule.popupRoot())
        composeRule.tapScreen(HelpBubbleHost.CenterAnchor.center)
        assertNull("second tap", composeRule.popupRoot())
        assertEquals(NONE, host.reasons)
        assertEquals(1, host.exits)
    }

    @Test
    fun closeButtonRequestsCloseButton() {
        host.visible = true
        composeRule.setContent { host.Page(showCloseButton = true) }
        val body = composeRule.popupBody()
        val button = composeRule.closeButtonBounds()
        assertEquals("width", 38f, button.width)
        assertEquals("height", 38f, button.height)
        assertEquals("top", body.top, button.top)
        assertEquals("end", body.right, button.right)
        composeRule.tapScreen(button.center.round())
        assertEquals(CLOSE_ONCE, host.reasons)
    }

    @Test
    fun textBesideCloseButtonIsNotCloseButton() {
        host.visible = true
        composeRule.setContent { host.Page(showCloseButton = true, description = LongText) }
        val button = composeRule.closeButtonBounds()
        composeRule.tapScreen(Offset(button.left - NEAR, button.center.y).round())
        assertEquals("beside", NONE, host.reasons)
        // 대조군: 판정 영역의 안쪽 끝이다.
        composeRule.tapScreen(Offset(button.left + 1f, button.center.y).round())
        assertEquals("inside", CLOSE_ONCE, host.reasons)
    }

    @Test
    fun outsideTapRequestsOutsideOnce() {
        host.visible = true
        composeRule.setContent { host.Page() }
        composeRule.tapScreen(OUTSIDE)
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), host.reasons)
    }

    @Test
    fun outsideTapDisabledSendsNothing() {
        host.visible = true
        composeRule.setContent { host.Page(dismissOnOutsideTap = false) }
        composeRule.tapScreen(OUTSIDE)
        assertEquals(NONE, host.reasons)
    }

    @Test
    fun announcesOnAppear() {
        host.visible = true
        composeRule.setContent { host.Page() }
        composeRule
            .onNodeWithTag(POPUP_BODY)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, TITLE))
    }

    @Test
    fun accessibilityDismissSendsCloseButton() {
        host.visible = true
        composeRule.setContent { host.Page(showCloseButton = false) }
        composeRule.onNodeWithTag(POPUP_BODY).performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitForIdle()
        assertEquals(CLOSE_ONCE, host.reasons)
    }

    @Test
    fun secondDismissBeforeAnswerIsDropped() {
        host.visible = true
        composeRule.setContent { host.Page() }
        val dismiss =
            checkNotNull(
                composeRule
                    .onNodeWithTag(POPUP_BODY)
                    .fetchSemanticsNode()
                    .config[SemanticsActions.Dismiss]
                    .action,
            )
        composeRule.runOnIdle {
            dismiss()
            dismiss()
        }
        composeRule.waitForIdle()
        assertEquals(CLOSE_ONCE, host.reasons)
    }

    @Test
    fun emptyTitleDoesNotThrow() {
        host.title = ""
        composeRule.setContent { host.Page() }
        composeRule.runOnIdle { host.visible = true }
        assertTrue(composeRule.popupBody().width >= MIN_BODY_LENGTH)
        composeRule.runOnIdle { host.visible = false }
        composeRule.waitForIdle()
        assertEquals(1, host.exits)
    }

    private companion object {
        val OUTSIDE = IntOffset(20, 700)
        val NONE = emptyList<PushlogDismissReason>()
        val CLOSE_ONCE = listOf(PushlogDismissReason.CLOSE_BUTTON)
        const val MIN_BODY_LENGTH = 40f

        // Compose는 48dp보다 작은 누름 영역을 48dp로 넓힌다. 38dp 버튼이면 사방 5dp라 그 안쪽을 누른다.
        const val NEAR = 3f
    }
}
