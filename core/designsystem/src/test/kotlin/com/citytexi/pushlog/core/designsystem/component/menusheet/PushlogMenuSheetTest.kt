package com.citytexi.pushlog.core.designsystem.component.menusheet

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.DRAGGED_SHEET
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.dragAndHold
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.releaseStill
import com.citytexi.pushlog.core.designsystem.component.bottomsheet.sheetTop
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.sendBack
import com.citytexi.pushlog.core.designsystem.component.overlay.tapOutside
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.ui.preview.PreviewSampleIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogMenuSheetTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    /** 닫기 요청의 이유와 누른 항목의 라벨을 온 순서대로 담는다. */
    private val calls = mutableListOf<Any>()

    @Test
    fun paneAndHandleDismissWithoutCloseButton() {
        show()
        composeRule.onNodeWithText(CLOSE).assertDoesNotExist()
        listOf(composeRule.onNodeWithTag(DRAGGED_SHEET), composeRule.onNodeWithContentDescription(HANDLE)).forEach {
            calls.clear()
            it.performSemanticsAction(SemanticsActions.Dismiss)
            composeRule.waitForIdle()
            assertEquals(listOf<Any>(PushlogDismissReason.CLOSE_BUTTON), calls)
        }
    }

    @Test
    fun backOutsideAndDragSendReasons() {
        show()
        composeRule.pressBack()
        composeRule.tapOutside()
        composeRule.dragAndHold(Offset(200f, composeRule.sheetTop() + 10f), distance = 100f)
        composeRule.releaseStill()
        assertEquals(listOf<Any>(PushlogDismissReason.BACK, PushlogDismissReason.OUTSIDE, PushlogDismissReason.DRAG), calls)
    }

    @Test
    fun outsideTapDisabledSendsNothing() {
        show(dismissOnOutsideTap = false)
        composeRule.tapOutside()
        assertEquals(emptyList<Any>(), calls)
        composeRule.pressBack()
        assertEquals(listOf<Any>(PushlogDismissReason.BACK), calls)
    }

    @Test
    fun closeButtonSendsCloseButton() {
        show(showCloseButton = true)
        composeRule.onNodeWithText(CLOSE).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf<Any>(PushlogDismissReason.CLOSE_BUTTON), calls)
    }

    @Test
    fun sameItemTwiceInOneFrameRunsOnce() {
        show()
        val edit = clickAction(EDIT)
        assertFirstOnly(EDIT, edit, edit)
    }

    @Test
    fun twoItemsInOneFrameRunOnce() {
        show()
        assertFirstOnly(EDIT, clickAction(EDIT), clickAction(DELETE))
    }

    @Test
    fun backAndItemInOneFrameSendOne() {
        show()
        val edit = clickAction(EDIT)
        assertFirstOnly(PushlogDismissReason.BACK, ::sendBack, edit)
        assertFirstOnly(EDIT, edit, ::sendBack)
        val dismiss = action(composeRule.onNodeWithTag(DRAGGED_SHEET), SemanticsActions.Dismiss)
        assertFirstOnly(EDIT, edit, dismiss)
    }

    @Test
    fun itemWorksAfterRejection() {
        show()
        composeRule.pressBack()
        repeat(2) {
            composeRule.onNodeWithText(EDIT).performClick()
            composeRule.waitForIdle()
        }
        assertEquals(listOf(PushlogDismissReason.BACK, EDIT, EDIT), calls)
    }

    @Test
    fun itemReadsAsOneButton() {
        composeRule.setContent {
            val icon = rememberVectorPainter(PreviewSampleIcons.Plus)
            Sheet(groups = listOf(PushlogMenuSheetGroup(listOf(PushlogMenuSheetItem(EDIT, {}, "설명", icon)))))
        }
        composeRule.onAllNodes(hasClickAction()).assertCountEquals(1)
        composeRule
            .onNode(hasClickAction())
            .assertTextEquals(EDIT, "설명")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun titleIsPaneTitleAndHeading() {
        show()
        composeRule.onNodeWithTag(DRAGGED_SHEET).assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, TITLE))
        composeRule.onNodeWithText(TITLE).assert(isHeading())
    }

    @Test
    fun missingNameThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogMenuSheet(true, {}, emptyList()) }
        }
    }

    @Test
    fun descriptionWithoutTitleThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogMenuSheet(true, {}, emptyList(), description = "설명", contentDescription = "이름") }
        }
    }

    @Test
    fun closedSheetIsNotChecked() {
        composeRule.setContent { PushlogMenuSheet(false, {}, emptyList(), description = "설명") }
        composeRule.waitForIdle()
        assertNull(ShadowDialog.getLatestDialog())
    }

    @Test
    fun emptyGroupsOpenWithoutItems() {
        var groups by mutableStateOf(emptyList<PushlogMenuSheetGroup>())
        composeRule.setContent { Sheet(groups) }
        listOf(emptyList(), List(2) { PushlogMenuSheetGroup(emptyList()) }).forEach {
            groups = it
            composeRule.waitForIdle()
            composeRule.onNodeWithText(TITLE).assertExists()
            composeRule.onNodeWithContentDescription(HANDLE).assertExists()
            composeRule.onNode(hasClickAction()).assertDoesNotExist()
        }
    }

    /** 한 프레임에 [inputs]를 차례로 보내면 첫 입력의 [expected]만 와야 한다. */
    private fun assertFirstOnly(
        expected: Any,
        vararg inputs: () -> Unit,
    ) {
        calls.clear()
        composeRule.runOnUiThread { inputs.forEach { it() } }
        composeRule.waitForIdle()
        assertEquals(listOf(expected), calls)
    }

    private fun clickAction(label: String): () -> Unit = action(composeRule.onNodeWithText(label), SemanticsActions.OnClick)

    private fun action(
        node: SemanticsNodeInteraction,
        key: SemanticsPropertyKey<AccessibilityAction<() -> Boolean>>,
    ): () -> Unit {
        val action = node.fetchSemanticsNode().config[key].action
        return { checkNotNull(action).invoke() }
    }

    private fun show(
        showCloseButton: Boolean = false,
        dismissOnOutsideTap: Boolean = true,
    ) {
        val items = listOf(EDIT, DELETE).map { PushlogMenuSheetItem(it, { calls += it }) }
        composeRule.setContent { Sheet(listOf(PushlogMenuSheetGroup(items)), showCloseButton, dismissOnOutsideTap) }
    }

    @Composable
    private fun Sheet(
        groups: List<PushlogMenuSheetGroup>,
        showCloseButton: Boolean = false,
        dismissOnOutsideTap: Boolean = true,
    ) {
        PushlogTheme(darkTheme = false) {
            PushlogMenuSheet(
                visible = true,
                onDismissRequest = { calls += it },
                groups = groups,
                modifier = Modifier.testTag(DRAGGED_SHEET),
                title = TITLE,
                showCloseButton = showCloseButton,
                dismissOnOutsideTap = dismissOnOutsideTap,
            )
        }
    }

    private companion object {
        const val TITLE = "제목"
        const val EDIT = "수정하기"
        const val DELETE = "삭제하기"
        const val CLOSE = "닫기"
        const val HANDLE = "시트 손잡이"
    }
}
