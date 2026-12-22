package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import android.accessibilityservice.AccessibilityServiceInfo
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.core.view.descendants
import com.citytexi.pushlog.core.designsystem.component.overlay.EXIT_MILLIS
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.assertColor
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.overlayPaneTitle
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.component.overlay.tapOutside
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogBottomSheetTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)
    private val reasons = mutableListOf<PushlogDismissReason>()

    @Test
    fun closeButtonSendsCloseButtonOnce() {
        setSheet()
        composeRule.onNodeWithContentDescription(CLOSE).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
        composeRule.onNodeWithTag(SHEET).assertExists()
    }

    @Test
    fun closeRequestsInOneFrameAreSentOnce() {
        setSheet()
        val close = composeRule.onNodeWithContentDescription(CLOSE).fetchSemanticsNode().config[SemanticsActions.OnClick]
        val handle = composeRule.onNodeWithContentDescription(HANDLE).fetchSemanticsNode().config[SemanticsActions.Dismiss]
        composeRule.runOnUiThread {
            close.action?.invoke()
            close.action?.invoke()
            handle.action?.invoke()
        }
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
    }

    @Test
    fun backAndOutsideReachCaller() {
        setSheet()
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
        reasons.clear()
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun outsideTapDisabledSendsNothing() {
        composeRule.setContent {
            PushlogBottomSheet(visible, { reasons += it }, title = TITLE, dismissOnOutsideTap = false) { Text(BODY) }
        }
        composeRule.tapOutside()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
    }

    @Test
    fun handleDismissActionSendsCloseButton() {
        setSheet()
        composeRule.onNodeWithContentDescription(HANDLE).performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
    }

    @Test
    fun missingTitleAndDescriptionThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogBottomSheet(visible, { reasons += it }) {} }
        }
    }

    @Test
    fun descriptionWithoutTitleThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogBottomSheet(visible, { reasons += it }, description = "설명", contentDescription = "이름") {} }
        }
    }

    @Test
    fun closedSheetNeedsNoTitle() {
        visible = false
        composeRule.setContent { PushlogBottomSheet(visible, { reasons += it }, description = "설명") {} }
        assertNull(ShadowDialog.getLatestDialog())
    }

    @Test
    fun titleFromSelectionClearedInOnExited() {
        var item by mutableStateOf<String?>(null)
        visible = false
        composeRule.setContent {
            PushlogBottomSheet(visible, { visible = false }, Modifier.testTag(SHEET), title = item, onExited = { item = null }) {}
        }
        listOf("첫째", "둘째").forEach {
            item = it
            visible = true
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(SHEET).assert(hasPaneTitle(it))
            composeRule.pressBack()
            assertFalse(latestDialog().isShowing)
            assertNull(item)
        }
    }

    @Test
    fun titleClearedTogetherWithVisible() {
        var item by mutableStateOf<String?>(TITLE)
        var exits = 0
        composeRule.setContent {
            PushlogBottomSheet(item != null, { item = null }, Modifier.testTag(SHEET), title = item, onExited = { exits++ }) {}
        }
        composeRule.onNodeWithTag(SHEET).assert(hasPaneTitle(TITLE))
        composeRule.pressBack()
        assertFalse(latestDialog().isShowing)
        assertEquals(1, exits)
    }

    @Test
    fun paneTitleKeepsLastShownNameDuringExit() {
        var name by mutableStateOf<String?>("첫째")
        var shown by mutableStateOf(true)
        val names = mutableListOf<String>()
        composeRule.setContent { names += overlayPaneTitle(shown, name) }
        name = "둘째"
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            name = null
            shown = false
        }
        composeRule.waitForIdle()
        assertEquals(listOf("첫째", "둘째", "둘째"), names)
    }

    @Test
    fun titleIsPaneTitleAndHeading() {
        setSheet()
        composeRule.onNodeWithTag(SHEET).assert(hasPaneTitle(TITLE))
        composeRule.onNodeWithText(TITLE).assert(isHeading())
    }

    @Test
    fun contentDescriptionIsPaneTitleWithoutTitle() {
        composeRule.setContent {
            PushlogBottomSheet(visible, {}, Modifier.testTag(SHEET), contentDescription = "이름") { Text("본문") }
        }
        composeRule.onNodeWithTag(SHEET).assert(hasPaneTitle("이름"))
        composeRule.onNode(isHeading()).assertDoesNotExist()
    }

    @Test
    fun tapOnEmptySheetAreaDoesNotDismiss() {
        setSheet()
        assertEmptyAreaTapsSendNothing()
    }

    @Test
    fun tapOnEmptySheetAreaDoesNotDismissWithoutDrag() {
        setSheet(dismissOnDrag = false)
        assertEmptyAreaTapsSendNothing()
    }

    @Test
    fun screenReaderReadsHandleHeaderBodyFooterThenClose() {
        enableScreenReader()
        setSheet()
        val expected =
            listOf(HANDLE, CLOSE).associateWith { composeRule.onNodeWithContentDescription(it).fetchSemanticsNode().id } +
                listOf(TITLE, BODY, FOOTER).associateWith { composeRule.onNodeWithText(it).fetchSemanticsNode().id }
        val names = expected.entries.associate { (name, id) -> id to name }
        val order = generateSequence(expected[HANDLE]) { traversalNext(it) }.take(MAX_NODES).mapNotNull(names::get).toList()
        assertEquals(listOf(HANDLE, TITLE, BODY, FOOTER, CLOSE), order)
    }

    @Test
    fun sheetOverSheetClosesTopFirst() {
        var childVisible by mutableStateOf(true)
        val childReasons = mutableListOf<PushlogDismissReason>()
        composeRule.setContent {
            PushlogBottomSheet(visible, { reasons += it }, Modifier.testTag(SHEET), title = TITLE) {
                Text(BODY)
                PushlogBottomSheet(
                    visible = childVisible,
                    onDismissRequest = {
                        childReasons += it
                        childVisible = false
                    },
                    modifier = Modifier.testTag(CHILD),
                    title = "자식",
                ) { Text("자식 본문") }
            }
        }
        composeRule.onNodeWithTag(CHILD).assertExists()
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), childReasons)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        composeRule.onNodeWithTag(CHILD).assertDoesNotExist()
        composeRule.onNodeWithTag(SHEET).assertExists()
    }

    @Test
    fun clearingSelectionInOnExitedKeepsContentDuringExit() {
        var selection by mutableStateOf<Color?>(Color.Red)
        var exits = 0
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = visible,
                    onDismissRequest = { visible = false },
                    title = TITLE,
                    onExited = {
                        exits++
                        selection = null
                    },
                ) {
                    selection?.let { Box(Modifier.fillMaxWidth().height(400.dp).background(it)) }
                }
            }
        }
        val dialog = latestDialog()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            sendBack()
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(EXIT_MILLIS / 2)
        assertFalse(visible)
        assertTrue(dialog.isShowing)
        assertEquals(0, exits)
        // 퇴장 중에는 내용이 의미 정보 트리에 없어 픽셀로 본다. 화면 아래쪽은 아직 본문이 덮고 있다.
        val window = composeRule.onNode(isDialog()).captureToImage().toPixelMap()
        assertColor(Color.Red, window[window.width / 2, window.height - 20])
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertFalse(dialog.isShowing)
        assertEquals(1, exits)
        assertNull(selection)
    }

    private fun assertEmptyAreaTapsSendNothing() {
        val sheet = composeRule.onNodeWithTag(SHEET)
        sheet.performTouchInput { click(center) }
        composeRule.waitForIdle()
        // 푸터 옆은 스크롤도 버튼도 없는 자리다.
        sheet.performTouchInput { click(bottomLeft + Offset(2f, -2f)) }
        composeRule.waitForIdle()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        // 같은 손짓이 시트 밖에서는 닫기 요청이 되는지 본다.
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    private fun setSheet(dismissOnDrag: Boolean = true) =
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = visible,
                    onDismissRequest = { reasons += it },
                    modifier = Modifier.testTag(SHEET),
                    title = TITLE,
                    showHandle = true,
                    dismissOnDrag = dismissOnDrag,
                    footer = { Text(FOOTER) },
                ) { Text(BODY, Modifier.height(300.dp)) }
            }
        }

    // Compose는 서비스가 켜져 있을 때만 읽는 순서를 계산한다. 창이 뜨기 전에 부른다.
    private fun enableScreenReader() {
        val manager = composeRule.activity.getSystemService(AccessibilityManager::class.java)
        shadowOf(manager).setEnabledAccessibilityServiceList(listOf(AccessibilityServiceInfo()))
        shadowOf(manager).setEnabled(true)
    }

    // 스크린 리더가 이 노드 다음에 읽을 노드의 id. 없으면 null.
    private fun traversalNext(nodeId: Int): Int? =
        composeRule.runOnIdle {
            val views = (checkNotNull(latestDialog().window).decorView as ViewGroup).descendants
            val provider = views.firstNotNullOf(View::getAccessibilityNodeProvider)
            val info = checkNotNull(provider.createAccessibilityNodeInfo(nodeId))
            provider.addExtraDataToAccessibilityNodeInfo(nodeId, info, TRAVERSAL_BEFORE, null)
            info.extras.getInt(TRAVERSAL_BEFORE, -1).takeIf { it != -1 }
        }

    private fun hasPaneTitle(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    private companion object {
        const val SHEET = "sheet"
        const val CHILD = "child"
        const val TITLE = "제목"
        const val BODY = "본문"
        const val FOOTER = "푸터"
        const val CLOSE = "닫기"
        const val HANDLE = "시트 손잡이"
        const val MAX_NODES = 20

        // Compose가 테스트에 열어 둔 키다(AndroidComposeViewAccessibilityDelegateCompat).
        const val TRAVERSAL_BEFORE = "android.view.accessibility.extra.EXTRA_DATA_TEST_TRAVERSALBEFORE_VAL"
    }
}
