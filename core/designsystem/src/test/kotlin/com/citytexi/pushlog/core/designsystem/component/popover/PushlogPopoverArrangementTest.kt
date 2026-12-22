package com.citytexi.pushlog.core.designsystem.component.popover

import android.content.pm.ApplicationInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogPlacement
import com.citytexi.pushlog.core.designsystem.component.overlay.dispatchInsets
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** popover가 인자를 넘기는 자리와 세 칸의 너비. 앵커는 (380, 400)의 40dp 정사각형이고 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h800dp-mdpi")
class PushlogPopoverArrangementTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var placement by mutableStateOf(PushlogPlacement.BOTTOM)
    private var bodyPadding by mutableStateOf<PaddingValues?>(null)
    private var direction by mutableStateOf(LayoutDirection.Ltr)

    @Test
    fun placementReachesLayer() {
        show()
        assertEquals("below", 448.dp, bounds(POPOVER).top)
        placement = PushlogPlacement.TOP
        composeRule.waitForIdle()
        assertEquals("above", 392.dp, bounds(POPOVER).bottom)
        placement = PushlogPlacement.END
        composeRule.waitForIdle()
        assertEquals("beside", 428.dp, bounds(POPOVER).left)
    }

    @Test
    fun bodyPaddingReachesBody() {
        show()
        val headerBottom = bounds(BODY).top
        assertEquals("default", 24.dp, bounds(BODY).left - bounds(POPOVER).left)
        bodyPadding = PaddingValues(start = 10.dp, top = 7.dp)
        composeRule.waitForIdle()
        assertEquals("start", 10.dp, bounds(BODY).left - bounds(POPOVER).left)
        assertEquals("top", 7.dp, bounds(BODY).top - headerBottom)
    }

    @Test
    fun defaultBodyPaddingIsHorizontalOnBothSides() {
        show(bodyWidth = 480)
        assertEquals(24.dp, bounds(BODY).left - bounds(POPOVER).left)
        assertEquals(24.dp, bounds(POPOVER).right - bounds(BODY).right)
    }

    @Test
    fun longTitleWidensPopoverAndBody() {
        show(title = "가".repeat(17))
        val width = bounds(POPOVER).width
        assertTrue("fits the title: $width", width > 320.dp && width < 480.dp)
        assertEquals("one line", bounds(POPOVER).right - 52.dp, textRight("가".repeat(17)))
        assertEquals("body fills", width, bodyContainer().width)
    }

    @Test
    fun wideFooterWidensPopoverAndBody() {
        show(footerWidth = 380)
        assertEquals((380 + 48).dp, bounds(POPOVER).width)
        assertEquals("body fills", bounds(POPOVER).width, bodyContainer().width)
    }

    @Test
    fun closeButtonIsAtEndAndFooterAtStart() {
        show(footerWidth = 100)
        assertEquals(24.dp, bounds(FOOTER).left - bounds(POPOVER).left)
        assertEquals(9.dp, bounds(POPOVER).right - closeButton().right)
    }

    @Test
    fun rtlMirrorsCloseButtonAndFooter() {
        // 라이브러리의 테스트 앱에는 supportsRtl이 없어 Dialog의 뷰가 방향을 무시한다.
        composeRule.activity.applicationInfo.run { flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL }
        direction = LayoutDirection.Rtl
        // 푸터 칸은 적어도 320dp라 popover가 그보다 넓어야 칸이 놓인 쪽이 드러난다.
        show(title = "가".repeat(17), footerWidth = 100)
        assertTrue("${bounds(POPOVER).width}", bounds(POPOVER).width > 320.dp)
        assertEquals(24.dp, bounds(POPOVER).right - bounds(FOOTER).right)
        assertEquals(9.dp, closeButton().left - bounds(POPOVER).left)
    }

    @Test
    fun closedPopoverNeedsNoName() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogPopover(visible = false, onDismissRequest = {}) {}
                PushlogPopover(visible = false, onDismissRequest = {}, description = "설명") {}
            }
        }
        composeRule.waitForIdle()
    }

    // KDoc이 fillMaxWidth를 권하는 이유다.
    @Test
    fun listWithoutFillFollowsVisibleRows() {
        composeRule.setContent {
            OnAnchor {
                val list = rememberLazyListState()
                PushlogPopover(true, {}, Modifier.testTag(POPOVER), title = "제목", bodyScrollableState = list) {
                    LazyColumn(Modifier.testTag("list"), list) { items(60) { Box(Modifier.size(if (it < 30) 100.dp else 400.dp, 40.dp)) } }
                }
            }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        assertEquals(320.dp, bounds(POPOVER).width)
        composeRule.onNodeWithTag("list").performScrollToIndex(59)
        assertEquals(448.dp, bounds(POPOVER).width)
    }

    @Test
    fun modifierCannotLeaveWidthRange() {
        var width by mutableStateOf(100)
        composeRule.setContent {
            OnAnchor {
                PushlogPopover(true, {}, Modifier.testTag(POPOVER).size(width.dp, 200.dp), title = "제목") { Box(Modifier.size(10.dp)) }
            }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        listOf(100 to 320, 400 to 400, 700 to 480).forEach { (asked, expected) ->
            width = asked
            composeRule.waitForIdle()
            assertEquals("asked $asked", expected.dp, bounds(POPOVER).width)
        }
    }

    private fun show(
        title: String = "제목",
        bodyWidth: Int = 10,
        footerWidth: Int = 10,
    ) {
        composeRule.setContent {
            OnAnchor {
                PushlogPopover(
                    visible = true,
                    onDismissRequest = {},
                    modifier = Modifier.testTag(POPOVER),
                    placement = placement,
                    title = title,
                    bodyPadding = bodyPadding ?: PushlogPopoverDefaults.BodyPadding,
                    footer = { Box(Modifier.size(footerWidth.dp, 40.dp).testTag(FOOTER)) },
                ) { Box(Modifier.size(bodyWidth.dp, 40.dp).testTag(BODY)) }
            }
        }
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
    }

    @Composable
    private fun OnAnchor(popover: @Composable () -> Unit) {
        PushlogTheme(darkTheme = false) {
            Box(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.offset(x = if (direction == LayoutDirection.Ltr) 380.dp else 0.dp, y = 400.dp).size(40.dp)) { popover() }
                }
            }
        }
    }

    private fun bounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun closeButton(): DpRect = composeRule.onNodeWithContentDescription("닫기").getUnclippedBoundsInRoot()

    private fun textRight(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().right

    private fun bodyContainer(): DpRect =
        composeRule
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and hasAnyDescendant(hasTestTag(BODY)))
            .getUnclippedBoundsInRoot()

    private companion object {
        const val POPOVER = "popover"
        const val BODY = "body"
        const val FOOTER = "footer"
    }
}
