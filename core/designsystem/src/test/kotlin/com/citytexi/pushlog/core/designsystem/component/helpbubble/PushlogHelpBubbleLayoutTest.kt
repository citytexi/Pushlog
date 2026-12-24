package com.citytexi.pushlog.core.designsystem.component.helpbubble

import android.content.pm.ApplicationInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.overlay.popupBody
import org.junit.Assert.assertEquals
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
class PushlogHelpBubbleLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val host = HelpBubbleHost()

    @Test
    fun singleLineBesideAnchorIsFortyHigh() {
        open { host.Page(placement = PushlogPlacement.END) }
        val body = composeRule.popupBody()
        assertEquals(40f, body.height)
        assertEquals("centered text", body.center.y, composeRule.textBounds(TITLE).center.y)
    }

    @Test
    fun singleLineAboveAnchorKeepsItsHeight() {
        open { host.Page() }
        assertEquals(38f, composeRule.popupBody().height)
    }

    // 화살표 8과 간격 4를 더한 값이다.
    @Test
    fun bodyIsTwelveAboveAnchor() {
        open { host.Page() }
        assertEquals(HelpBubbleHost.CenterAnchor.top - 12f, composeRule.popupBody().bottom)
    }

    @Test
    fun maxWidthWrapsText() {
        open { host.Page(description = LongText) }
        assertEquals(280f, composeRule.popupBody().width)
    }

    @Test
    fun customMaxWidthWrapsText() = assertMaxWidth(200.dp, 200f)

    // 창 너비 400에서 화면 여백 16을 양쪽으로 뺀다.
    @Test
    fun infiniteMaxWidthKeepsScreenMargin() = assertMaxWidth(Dp.Infinity, 368f)

    @Test
    fun modifierWidthIsBodyWidth() {
        open { host.Page(placement = PushlogPlacement.END, modifier = Modifier.width(120.dp)) }
        assertEquals(120f, composeRule.popupBody().width)
    }

    @Test
    fun widenedBodyKeepsTextAtStart() {
        open { host.Page(modifier = Modifier.width(200.dp)) }
        val body = composeRule.popupBody()
        assertEquals(200f, body.width)
        assertEquals(body.left + 12f, composeRule.textBounds(TITLE).left)
    }

    @Test
    fun longUnbrokenTitleKeepsCloseButton() {
        host.title = "a".repeat(200)
        open { host.Page(showCloseButton = true) }
        val body = composeRule.popupBody()
        val button = composeRule.closeButtonBounds()
        assertEquals("body width", 280f, body.width)
        assertEquals("button width", 38f, button.width)
        assertEquals("button end", body.right, button.right)
        assertEquals("button top", body.top, button.top)
        // 아이콘은 판정 영역 안쪽 12dp다. 글과 4dp 떨어진다.
        assertEquals("gap", button.left + 12f - 4f, composeRule.textBounds(host.title).right)
    }

    @Test
    fun rtlPutsCloseButtonAtLeft() {
        // Popup은 방향을 뷰로 넘긴다. 라이브러리의 테스트 앱에는 supportsRtl이 없어 뷰가 이를 무시한다.
        composeRule.activity.applicationInfo.run { flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL }
        open { host.Page(showCloseButton = true, layoutDirection = LayoutDirection.Rtl) }
        val body = composeRule.popupBody()
        assertEquals(body.left, composeRule.closeButtonBounds().left)
        assertEquals(body.right - 12f, composeRule.textBounds(TITLE).right)
    }

    @Test
    @Config(qualifiers = "w400dp-h200dp-mdpi")
    fun tallTextScrollsToEnd() {
        open { host.Page(anchor = IntRect(180, 80, 220, 120), description = LongText, showCloseButton = true, fontScale = 2f) }
        val body = composeRule.popupBody()
        val button = composeRule.closeButtonBounds()
        assertTrue("$body", body.top >= 16f && body.bottom <= 184f)
        assertTrue("overflows", composeRule.textBounds(LongText).bottom > body.bottom)
        composeRule.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, FAR) }
        composeRule.waitForIdle()
        assertEquals("last line", body.bottom - 10f, composeRule.textBounds(LongText).bottom)
        assertEquals("close button", button, composeRule.closeButtonBounds())
        assertEquals("body", body, composeRule.popupBody())
    }

    @Test
    fun wideAnchorKeepsReadableWidth() = assertWidthBesideWideAnchor(fontScale = 1f, expected = 140f)

    @Test
    fun wideAnchorKeepsReadableWidthForLargeFont() = assertWidthBesideWideAnchor(fontScale = 2f, expected = 280f)

    private fun assertMaxWidth(
        maxWidth: Dp,
        expected: Float,
    ) {
        open { host.Page(description = LongText, maxWidth = maxWidth) }
        assertEquals(expected, composeRule.popupBody().width)
    }

    private fun assertWidthBesideWideAnchor(
        fontScale: Float,
        expected: Float,
    ) {
        open {
            host.Page(
                placement = PushlogPlacement.START,
                anchor = IntRect(0, 380, 400, 420),
                description = LongText,
                fontScale = fontScale,
            )
        }
        assertEquals(expected, composeRule.popupBody().width)
    }

    private fun open(page: @Composable () -> Unit) {
        host.visible = true
        composeRule.setContent(page)
        composeRule.waitForIdle()
    }

    private companion object {
        const val FAR = 10_000f
    }
}
