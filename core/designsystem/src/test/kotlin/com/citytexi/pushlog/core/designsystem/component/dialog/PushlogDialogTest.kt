package com.citytexi.pushlog.core.designsystem.component.dialog

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.component.overlay.latestDialog
import com.citytexi.pushlog.core.designsystem.component.overlay.pressBack
import com.citytexi.pushlog.core.designsystem.component.overlay.tapOutside
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogDialogTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)
    private var title by mutableStateOf<String?>(TITLE)
    private val reasons = mutableListOf<PushlogDismissReason>()

    @Test
    fun outsideTapBackAndCloseButtonSendTheirReasons() {
        setDialog()
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
        reasons.clear()
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
        reasons.clear()
        composeRule.onNodeWithContentDescription(CLOSE).performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
        reasons.clear()
        composeRule.onNodeWithTag(DIALOG).performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitForIdle()
        assertEquals("accessibility dismiss", listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
    }

    @Test
    fun outsideTapDisabledSendsNothing() {
        setDialog(dismissOnOutsideTap = false)
        composeRule.tapOutside()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
    }

    @Test
    fun tapOnEmptyAreaDoesNotDismiss() {
        setDialog()
        val dialog = composeRule.onNodeWithTag(DIALOG)
        // 짧은 본문 옆, 푸터 여백, 닫기 버튼 판정 영역 바로 밖의 제목 줄.
        listOf<(Offset, Offset) -> Offset>(
            { center, _ -> center },
            { _, bottomRight -> bottomRight + Offset(-30f, -2f) },
            { _, bottomRight -> Offset(bottomRight.x - 70f, 39f) },
        ).forEach { spot ->
            dialog.performTouchInput { click(spot(center, bottomRight)) }
            composeRule.waitForIdle()
        }
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        // 같은 손짓이 dialog 밖에서는 닫기 요청이 되는지 본다.
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun rejectedRequestKeepsDialogOpen() {
        setDialog()
        repeat(2) { composeRule.pressBack() }
        assertEquals(List(2) { PushlogDismissReason.BACK }, reasons)
        assertTrue(latestDialog().isShowing)
        composeRule.onNodeWithText(BODY).assertIsDisplayed()
    }

    @Test
    fun missingTitleAndDescriptionThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogDialog(visible, { reasons += it }) {} }
        }
    }

    @Test
    fun descriptionWithoutTitleThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            composeRule.setContent { PushlogDialog(visible, { reasons += it }, description = "설명", contentDescription = "이름") {} }
        }
    }

    @Test
    fun closedDialogDoesNotCheckNames() {
        visible = false
        composeRule.setContent { PushlogDialog(visible, { reasons += it }, description = "설명") {} }
        composeRule.waitForIdle()
        assertEquals(null, ShadowDialog.getLatestDialog())
    }

    @Test
    fun titleIsPaneTitleAndHeading() {
        setDialog()
        composeRule.onNodeWithTag(DIALOG).assert(hasPaneTitle(TITLE))
        composeRule.onNodeWithText(TITLE).assert(isHeading())
    }

    @Test
    fun contentDescriptionIsPaneTitleWithoutTitle() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogDialog(visible, {}, Modifier.testTag(DIALOG), contentDescription = "이름") { Text(BODY) }
            }
        }
        composeRule.onNodeWithTag(DIALOG).assert(hasPaneTitle("이름"))
        composeRule.onNode(isHeading()).assertDoesNotExist()
    }

    @Test
    fun exitedCalledOnceAfterWindowIsGone() {
        val showingAtExit = mutableListOf<Boolean>()
        setDialog(onExited = { showingAtExit += latestDialog().isShowing })
        val dialog = latestDialog()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            visible = false
            // 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다.
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeBy(HALF_EXIT_MILLIS)
        assertTrue("exit is under way", dialog.isShowing)
        assertEquals(emptyList<Boolean>(), showingAtExit)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertFalse(dialog.isShowing)
        assertEquals(listOf(false), showingAtExit)
    }

    @Test
    fun clearingTitleWhileClosingFinishesExit() {
        var exits = 0
        setDialog(onExited = { exits++ })
        val dialog = latestDialog()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            visible = false
            title = null
            // 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다.
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeBy(HALF_EXIT_MILLIS)
        assertTrue("exit is under way", dialog.isShowing)
        composeRule.onNodeWithText(TITLE).assertDoesNotExist()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertFalse(dialog.isShowing)
        assertEquals(1, exits)
    }

    private fun setDialog(
        dismissOnOutsideTap: Boolean = true,
        onExited: (() -> Unit)? = null,
    ) = composeRule.setContent {
        PushlogTheme(darkTheme = false) {
            PushlogDialog(
                visible = visible,
                onDismissRequest = { reasons += it },
                modifier = Modifier.testTag(DIALOG),
                title = title,
                dismissOnOutsideTap = dismissOnOutsideTap,
                onExited = onExited,
                footer = { Text("푸터") },
            ) { Text(BODY, Modifier.height(200.dp)) }
        }
    }

    private fun hasPaneTitle(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    private companion object {
        const val DIALOG = "dialog"
        const val TITLE = "제목"
        const val BODY = "본문"
        const val CLOSE = "닫기"

        // SEED dialog 정의의 퇴장 시간 d2의 절반.
        const val HALF_EXIT_MILLIS = 50L
    }
}
