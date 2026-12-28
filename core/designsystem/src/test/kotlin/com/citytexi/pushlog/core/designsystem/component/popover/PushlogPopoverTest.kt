package com.citytexi.pushlog.core.designsystem.component.popover

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.enableScreenReader
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.component.overlay.tapOutside
import com.citytexi.pushlog.core.designsystem.component.overlay.tapScreen
import com.citytexi.pushlog.core.designsystem.component.overlay.traversalFrom
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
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
class PushlogPopoverTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)
    private val reasons = mutableListOf<PushlogDismissReason>()

    @Test
    fun closeButtonSendsCloseButtonOnce() {
        setPopover()
        composeRule.onNodeWithContentDescription(CLOSE).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
        composeRule.onNodeWithTag(POPOVER).assertExists()
    }

    @Test
    fun accessibilityDismissSendsCloseButton() {
        setPopover()
        composeRule.onNodeWithTag(POPOVER).performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
    }

    @Test
    fun closeRequestsInOneFrameAreSentOnce() {
        setPopover()
        val close = composeRule.onNodeWithContentDescription(CLOSE).fetchSemanticsNode().config[SemanticsActions.OnClick]
        composeRule.runOnUiThread { repeat(2) { close.action?.invoke() } }
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
        // 거부한 답이 조합된 뒤의 요청은 다시 나간다.
        composeRule.runOnUiThread { close.action?.invoke() }
        composeRule.waitForIdle()
        assertEquals(List(2) { PushlogDismissReason.CLOSE_BUTTON }, reasons)
    }

    @Test
    fun backAndOutsideReachCaller() {
        setPopover()
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
        reasons.clear()
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun outsideTapDisabledSendsNothing() {
        composeRule.setContent {
            OnAnchor { PushlogPopover(visible, { reasons += it }, title = TITLE, dismissOnOutsideTap = false) { Text(BODY) } }
        }
        composeRule.tapOutside()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
    }

    @Test
    fun rejectedRequestKeepsPopoverOpen() {
        setPopover()
        repeat(2) { composeRule.pressBack() }
        assertEquals(List(2) { PushlogDismissReason.BACK }, reasons)
        assertTrue(latestDialog().isShowing)
        composeRule.onNodeWithText(BODY).assertIsDisplayed()
    }

    @Test
    fun doubleTapOnAnchorKeepsPopoverOpen() {
        visible = false
        composeRule.setContent {
            OnAnchor(onAnchorTap = { visible = true }) { PushlogPopover(visible, { reasons += it }, title = TITLE) { Text(BODY) } }
        }
        val anchor = IntOffset(200, 20)
        composeRule.mainClock.autoAdvance = false
        composeRule.tapScreen(anchor)
        assertTrue("first tap opens", visible)
        composeRule.runOnUiThread { Snapshot.sendApplyNotifications() }
        composeRule.mainClock.advanceTimeByFrame()
        // 창은 프레임이 끝난 뒤 붙는다. 시계는 가지 않는다.
        composeRule.waitForIdle()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        val beforeTap = composeRule.mainClock.currentTime
        composeRule.tapScreen(anchor)
        assertEquals("tapping takes no time", beforeTap, composeRule.mainClock.currentTime)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithText(BODY).assertIsDisplayed()
        composeRule.tapScreen(anchor)
        assertEquals("the same tap closes once open", listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun missingTitleAndDescriptionThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogPopover(visible, { reasons += it }) {} }
        }
    }

    @Test
    fun descriptionWithoutTitleThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogPopover(visible, { reasons += it }, description = "설명", contentDescription = "이름") {} }
        }
    }

    @Test
    fun titleIsPaneTitleAndHeading() {
        setPopover()
        composeRule.onNodeWithTag(POPOVER).assert(hasPaneTitle(TITLE))
        composeRule.onNodeWithText(TITLE).assert(isHeading())
    }

    @Test
    fun contentDescriptionIsPaneTitleWithoutTitle() {
        composeRule.setContent {
            OnAnchor { PushlogPopover(visible, {}, Modifier.testTag(POPOVER), contentDescription = "이름") { Text(BODY) } }
        }
        composeRule.onNodeWithTag(POPOVER).assert(hasPaneTitle("이름"))
        composeRule.onNode(isHeading()).assertDoesNotExist()
    }

    @Test
    fun tapOnEmptyAreaDoesNotDismiss() {
        setPopover()
        val popover = composeRule.onNodeWithTag(POPOVER)
        // 짧은 본문 옆, 푸터 여백, 닫기 버튼 판정 영역 바로 밖의 제목 줄.
        listOf<(Offset, Offset) -> Offset>(
            { center, _ -> center },
            { _, bottomRight -> bottomRight + Offset(-30f, -2f) },
            { _, bottomRight -> Offset(bottomRight.x - 70f, 38f) },
        ).forEach { spot ->
            popover.performTouchInput { click(spot(center, bottomRight)) }
            composeRule.waitForIdle()
        }
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        // 같은 손짓이 popover 밖에서는 닫기 요청이 되는지 본다.
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun screenReaderReadsHeaderBodyFooterThenClose() {
        enableScreenReader(composeRule.activity)
        setPopover()
        val expected =
            listOf(TITLE, BODY, FOOTER).associateWith { composeRule.onNodeWithText(it).fetchSemanticsNode().id } +
                (CLOSE to composeRule.onNodeWithContentDescription(CLOSE).fetchSemanticsNode().id)
        val names = expected.entries.associate { (name, id) -> id to name }
        val order = composeRule.traversalFrom(expected.getValue(TITLE)).mapNotNull(names::get)
        assertEquals(listOf(TITLE, BODY, FOOTER, CLOSE), order)
    }

    @Test
    fun clearingSelectionInOnExitedKeepsContentDuringExit() {
        var selection by mutableStateOf<Color?>(Color.Red)
        var exits = 0
        composeRule.setContent {
            OnAnchor {
                PushlogPopover(
                    visible = visible,
                    onDismissRequest = { visible = false },
                    modifier = Modifier.testTag(POPOVER),
                    title = TITLE,
                    onExited = {
                        exits++
                        selection = null
                    },
                ) {
                    selection?.let { Box(Modifier.fillMaxWidth().height(200.dp).background(it)) }
                }
            }
        }
        val dialog = latestDialog()
        val center =
            composeRule
                .onNodeWithTag(POPOVER)
                .fetchSemanticsNode()
                .boundsInRoot.center
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            sendBack()
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(HALF_EXIT_MILLIS)
        assertFalse(visible)
        assertTrue(dialog.isShowing)
        assertEquals(0, exits)
        // 퇴장 중에는 내용이 의미 정보 트리에 없어 픽셀로 본다.
        val pixel = composeRule.onNode(isDialog()).captureToImage().toPixelMap()[center.x.toInt(), center.y.toInt()]
        assertTrue("fading: $pixel", pixel.alpha in 0.05f..0.95f)
        assertTrue("still red: $pixel", pixel.red > 0.9f && pixel.green < 0.1f)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertFalse(dialog.isShowing)
        assertEquals(1, exits)
        assertNull(selection)
    }

    @Test
    fun lazyColumnBodyComposesAndScrolls() {
        composeRule.setContent {
            OnAnchor {
                val list = rememberLazyListState()
                PushlogPopover(
                    visible = visible,
                    onDismissRequest = { reasons += it },
                    title = TITLE,
                    bodyPadding = PaddingValues(0.dp),
                    bodyScrollableState = list,
                ) {
                    LazyColumn(Modifier.testTag(LIST), list) { items(ITEMS) { Text("줄 $it", Modifier.fillMaxWidth().height(40.dp)) } }
                }
            }
        }
        composeRule.onNodeWithText("줄 0").assertIsDisplayed()
        composeRule.onNodeWithText("줄 ${ITEMS - 1}").assertDoesNotExist()
        repeat(SWIPES) { composeRule.onNodeWithTag(LIST).performTouchInput { swipeUp() } }
        composeRule.onNodeWithText("줄 ${ITEMS - 1}").assertIsDisplayed()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    private fun setPopover() =
        composeRule.setContent {
            OnAnchor {
                PushlogPopover(
                    visible = visible,
                    onDismissRequest = { reasons += it },
                    modifier = Modifier.testTag(POPOVER),
                    title = TITLE,
                    footer = { Text(FOOTER) },
                ) { Text(BODY, Modifier.height(200.dp)) }
            }
        }

    /** 화면 왼쪽 위에 앵커를 두고 그 아래에 popover를 연다. */
    @Composable
    private fun OnAnchor(
        onAnchorTap: () -> Unit = {},
        popover: @Composable () -> Unit,
    ) {
        PushlogTheme(darkTheme = false) {
            Box {
                Box(Modifier.fillMaxWidth().height(40.dp).clickable(onClick = onAnchorTap))
                popover()
            }
        }
    }

    private fun hasPaneTitle(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    private companion object {
        const val POPOVER = "popover"
        const val LIST = "list"
        const val TITLE = "제목"
        const val BODY = "본문"
        const val FOOTER = "푸터"
        const val CLOSE = "닫기"
        const val ITEMS = 30
        const val SWIPES = 6

        // SEED popover 정의의 퇴장 시간 d2의 절반.
        const val HALF_EXIT_MILLIS = 50L
    }
}
