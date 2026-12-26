package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialog
import com.citytexi.pushlog.core.designsystem.component.dialog.PushlogAlertDialogPrimaryButton
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.setAnimatorScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** 입장 중의 입력. 시간은 창이 붙은 프레임부터 잰다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class ModalLayerEnterInputTest {
    // 앱의 창과 달리 테스트의 recomposer는 시스템의 애니메이터 배율을 읽지 않는다. 배율 0은 레이어가 설정에서 직접 읽는다.
    private val motionScale =
        object : MotionDurationScale {
            override var scaleFactor = 1f
        }

    @get:Rule
    val composeRule = createComposeRule(motionScale)

    private var visible by mutableStateOf(false)
    private val reasons = mutableListOf<PushlogDismissReason>()
    private var clicks = 0
    private lateinit var state: ModalLayerState

    private val button: SemanticsNodeInteraction get() = composeRule.onNodeWithTag(BUTTON)

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun secondTapDoesNotReachAlertButton() {
        setAlert()
        openPaused()
        advanceTwoFrames()
        tap(alertButton())
        assertEquals(0, clicks)
    }

    @Test
    fun alertStaysBlockedAfterShortMotion() {
        setAlert()
        openPaused()
        advance(250)
        tap(alertButton())
        assertEquals("motion is over, 300ms is not", 0, clicks)
        advance(50)
        tap(alertButton())
        assertEquals("last frames before 300ms", 0, clicks)
        advance(FRAME_SLACK_MILLIS)
        tap(alertButton())
        assertEquals(1, clicks)
    }

    @Test
    fun longMotionBlocksUntilItEnds() {
        motionScale.scaleFactor = 2f
        setLayer()
        openPaused()
        advance(400)
        assertTrue("motion is running: ${state.progress}", state.progress < 1f)
        tap()
        assertEquals("300ms is over, motion is not", 0, clicks)
        advance(200)
        tap()
        assertEquals("last frames of the motion", 0, clicks)
        advance(FRAME_SLACK_MILLIS)
        tap()
        assertEquals(1, clicks)
    }

    @Test
    fun removedAnimationsStillBlock() {
        composeRule.setAnimatorScale(0f)
        setLayer()
        openPaused()
        advanceTwoFrames()
        assertEquals("no motion", 1f, state.progress)
        tap()
        assertEquals(0, clicks)
        advance(UNBLOCKED_MILLIS)
        tap()
        assertEquals(1, clicks)
    }

    @Test
    fun layerOpenFromStartAlsoBlocks() {
        composeRule.mainClock.autoAdvance = false
        visible = true
        var firstProgress: Float? = null
        setLayer { if (firstProgress == null) firstProgress = it.progress }
        advanceTwoFrames()
        assertEquals(1f, firstProgress)
        assertEquals(1f, state.progress)
        tap()
        assertEquals(0, clicks)
        advance(UNBLOCKED_MILLIS)
        tap()
        assertEquals(1, clicks)
    }

    @Test
    fun childOpenedWithClosedParentAlsoBlocks() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                TestModalLayer(visible, "parent", { reasons += it }) {
                    TestModalLayer(visible = true, "child", { reasons += it }) { ClickButton() }
                }
            }
        }
        openPaused()
        advanceTwoFrames()
        tap()
        assertEquals(0, clicks)
        advance(UNBLOCKED_MILLIS)
        tap()
        assertEquals(1, clicks)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun recreatedWindowIsNotBlockedAgain() {
        var density by mutableFloatStateOf(1f)
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density)) { Layer {} }
        }
        open()
        val first = latestDialog()
        composeRule.mainClock.autoAdvance = false
        changeNow { density = 1.5f }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        assertNotSame("window is recreated", first, latestDialog())
        advanceTwoFrames()
        tap()
        assertEquals(1, clicks)
    }

    @Test
    fun outsideTapIsBlockedThenWorks() {
        setLayer()
        openPaused()
        advanceTwoFrames()
        composeRule.tapOutside()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        advance(UNBLOCKED_MILLIS)
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun backWorksWhileBlocked() {
        setLayer()
        openPaused()
        advanceTwoFrames()
        composeRule.runOnUiThread { sendBack() }
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
    }

    @Test
    fun accessibilityAndKeysWorkWhileBlocked() {
        setLayer()
        openPaused()
        val openedAt = composeRule.mainClock.currentTime
        advanceTwoFrames()
        button.performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals("accessibility click", 1, clicks)
        button.requestFocus()
        composeRule.onNode(isDialog()).performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        assertEquals("enter key", 2, clicks)
        composeRule.onNodeWithTag(PANE).performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
        val elapsed = composeRule.mainClock.currentTime - openedAt
        assertTrue("still blocked at $elapsed", elapsed < ENTER_MILLIS)
    }

    @Test
    fun reopeningDuringExitBlocksAgain() {
        setLayer()
        open()
        composeRule.mainClock.autoAdvance = false
        changeNow { visible = false }
        advance(100)
        assertTrue("exit is under way: ${state.progress}", state.progress in 0.05f..0.95f)
        openPaused()
        // 다시 열린 상태는 한 프레임 뒤에 창의 조합에 닿는다.
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue(state.acceptsInput)
        tap()
        assertEquals(0, clicks)
        advance(UNBLOCKED_MILLIS)
        tap()
        assertEquals(1, clicks)
        assertEquals("window is reused", 1, ShadowDialog.getShownDialogs().size)
    }

    @Test
    fun quickTogglesDoNotStayBlocked() {
        setLayer()
        toggleInConsecutiveFrames(true, false, true)
        tap()
        assertEquals("from closed", 1, clicks)
        toggleInConsecutiveFrames(false, true)
        tap()
        assertEquals("from open", 2, clicks)
    }

    @Test
    fun pressHeldAcrossUnblockDoesNotClick() {
        setLayer()
        openPaused()
        advanceTwoFrames()
        button.performTouchInput { down(center) }
        advance(UNBLOCKED_MILLIS)
        button.performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(0, clicks)
        tap()
        assertEquals("a new tap works", 1, clicks)
    }

    @Test
    fun unblockingDoesNotRecomposeContent() {
        var compositions = 0
        setLayer { SideEffect { compositions++ } }
        openPaused()
        advance(UNBLOCKED_MILLIS)
        tap()
        assertEquals("unblocked", 1, clicks)
        assertEquals(1, compositions)
    }

    private fun setAlert() =
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogAlertDialog(visible, { reasons += it }, "정말 삭제할까요", PushlogAlertDialogPrimaryButton(PRIMARY, { clicks++ }))
            }
        }

    private fun setLayer(content: @Composable BoxScope.(ModalLayerState) -> Unit = {}) = composeRule.setContent { Layer(content) }

    @Composable
    private fun Layer(content: @Composable BoxScope.(ModalLayerState) -> Unit) {
        PushlogTheme(darkTheme = false) {
            TestModalLayer(visible, PANE, { reasons += it }) {
                state = it
                ClickButton()
                content(it)
            }
        }
    }

    @Composable
    private fun ClickButton() = Box(Modifier.size(80.dp).testTag(BUTTON).clickable { clicks++ })

    private fun alertButton(): SemanticsNodeInteraction = composeRule.onNodeWithText(PRIMARY)

    /** 시간을 흘리지 않고 누른다. */
    private fun tap(node: SemanticsNodeInteraction = button) {
        node.performTouchInput {
            down(center)
            up()
        }
        composeRule.waitForIdle()
    }

    private fun open() {
        visible = true
        composeRule.waitForIdle()
    }

    /** 열고 창이 붙은 프레임에서 멈춘다. 입장은 다음 프레임에 시작한다. */
    private fun openPaused() {
        composeRule.mainClock.autoAdvance = false
        changeNow { visible = true }
        composeRule.mainClock.advanceTimeByFrame()
        // 새 창의 내용은 창이 붙을 때 조합된다. 메인 루퍼를 돌려 붙인다. 시계는 가지 않는다.
        composeRule.waitForIdle()
    }

    private fun toggleInConsecutiveFrames(vararg targets: Boolean) {
        composeRule.mainClock.autoAdvance = false
        targets.forEach { target ->
            changeNow { visible = target }
            composeRule.mainClock.advanceTimeByFrame()
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    // 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다.
    private fun changeNow(change: () -> Unit) =
        composeRule.runOnUiThread {
            change()
            Snapshot.sendApplyNotifications()
        }

    private fun advanceTwoFrames() = repeat(2) { composeRule.mainClock.advanceTimeByFrame() }

    private fun advance(millis: Long) = composeRule.mainClock.advanceTimeBy(millis, ignoreFrameDuration = true)

    private companion object {
        const val PANE = "pane"
        const val BUTTON = "button"
        const val PRIMARY = "삭제"
        const val UNBLOCKED_MILLIS = ENTER_MILLIS + FRAME_SLACK_MILLIS
    }
}
