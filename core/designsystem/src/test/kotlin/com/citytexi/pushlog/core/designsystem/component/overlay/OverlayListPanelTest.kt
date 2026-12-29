package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 너비를 앵커에 맞춘 앵커 레이어 안의 목록 겉면. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class OverlayListPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val layerReasons = mutableListOf<PushlogDismissReason>()
    private var dismissCount = 0

    @Test
    fun tapOnEmptySpaceKeepsPanelOpen() {
        show { Box(Modifier.height(CONTENT_HEIGHT.dp)) }
        val panel = composeRule.onNodeWithTag(PANEL).getUnclippedBoundsInRoot()

        composeRule.tapScreen(
            IntOffset(((panel.left + panel.right) / 2).value.toInt(), ((panel.top + panel.bottom) / 2).value.toInt()),
        )

        assertEquals(emptyList<PushlogDismissReason>(), layerReasons)
        assertEquals(0, dismissCount)
        // 대조군: 같은 방법으로 겉면 밖을 누르면 요청이 온다.
        composeRule.tapScreen(IntOffset(1, 1))
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), layerReasons)
    }

    @Test
    fun accessibilityDismissRequestsOnce() {
        show { Box(Modifier.height(CONTENT_HEIGHT.dp)) }

        // 조합이 끼지 않게 한 번에 두 번 부른다.
        composeRule.onNodeWithTag(PANEL).performSemanticsAction(SemanticsActions.Dismiss) { dismiss ->
            dismiss()
            dismiss()
        }
        composeRule.waitForIdle()

        assertEquals(1, dismissCount)
    }

    @Test
    fun contentIsClippedToCorners() {
        show { Box(Modifier.height(CONTENT_HEIGHT.dp).background(Color.Red)) }

        val pixels = composeRule.bodyImage(PANEL)

        assertColor(Color.Red, pixels[pixels.width / 2, pixels.height / 2])
        listOf(
            pixels[0, 0],
            pixels[pixels.width - 1, 0],
            pixels[0, pixels.height - 1],
            pixels[pixels.width - 1, pixels.height - 1],
        ).forEach { assertNotEquals(Color.Red, it) }
    }

    @Test
    fun contentFillsAnchorWidth() {
        show { Box(Modifier.height(CONTENT_HEIGHT.dp).testTag(CONTENT)) }

        assertEquals(ANCHOR_WIDTH.dp, composeRule.onNodeWithTag(CONTENT).getUnclippedBoundsInRoot().width)
    }

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.offset(20.dp, 300.dp)) {
                        Box(Modifier.size(ANCHOR_WIDTH.dp, 40.dp))
                        AnchorLayer(
                            visible = true,
                            onDismissRequest = { layerReasons += it },
                            placement = PushlogPlacement.BOTTOM,
                            gutter = 8.dp,
                            overflowPadding = 16.dp,
                            width = AnchorWidth.MatchAnchor,
                            maxHeight = 600.dp,
                            minHeightWhenCramped = 240.dp,
                            motion = testModalMotion(),
                            hiddenScale = ANCHOR_HIDDEN_SCALE,
                            dismissOnOutsideTap = true,
                            onExited = null,
                        ) { state ->
                            OverlayListPanel(
                                state = state,
                                paneTitle = PANE_TITLE,
                                onDismiss = { dismissCount++ },
                                modifier = Modifier.testTag(PANEL),
                                content = content,
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val PANEL = "panel"
        const val CONTENT = "content"
        const val ANCHOR_WIDTH = 200
        const val CONTENT_HEIGHT = 120
    }
}
