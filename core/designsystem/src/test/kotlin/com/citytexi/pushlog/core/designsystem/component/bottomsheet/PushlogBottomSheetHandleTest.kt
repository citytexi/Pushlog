package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onChildAt
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.citytexi.pushlog.core.designsystem.component.overlay.PushlogDismissReason
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. 창 높이가 800이라 30%, 60%, 90% 자리의 위쪽 끝은 560, 320, 80이다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PushlogBottomSheetHandleTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(true)
    private var snapPoints by mutableStateOf<List<PushlogSheetSnapPoint>?>(THREE_SNAPS)
    private var dismissOnDrag by mutableStateOf(true)
    private val reasons = mutableListOf<PushlogDismissReason>()

    private val top: Float get() = composeRule.sheetTop()

    private val handle: SemanticsNodeInteraction get() = composeRule.onNodeWithContentDescription("시트 손잡이")

    @Test
    fun lowestSnapOnlyExpands() {
        setSheet()
        assertActions(expand = true, collapse = false)
        assertEquals("펼치기", label(SemanticsActions.Expand))
    }

    @Test
    fun middleSnapHasBothActions() {
        setSheet()
        expand()
        assertActions(expand = true, collapse = true)
        assertEquals("접기", label(SemanticsActions.Collapse))
    }

    @Test
    fun topSnapOnlyCollapses() {
        setSheet()
        expand()
        expand()
        assertActions(expand = false, collapse = true)
    }

    @Test
    fun actionsMoveOneSnap() {
        setSheet()
        expand()
        assertEquals(MIDDLE, top)
        expand()
        assertEquals(HIGH, top)
        collapse()
        assertEquals(MIDDLE, top)
        collapse()
        assertEquals(LOW, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun noActionsWithoutSnapPoints() {
        snapPoints = null
        setSheet()
        assertActions(expand = false, collapse = false)
    }

    @Test
    fun noActionsWhileKeyboardIsVisible() {
        setSheet()
        expand()
        composeRule.dispatchSheetInsets(KEYBOARD)
        assertActions(expand = false, collapse = false)
        tap()
        composeRule.dispatchSheetInsets()
        assertEquals("the snap is unchanged", MIDDLE, top)
        assertActions(expand = true, collapse = true)
    }

    @Test
    fun actionsWorkWhenDragDismissIsDisabled() {
        dismissOnDrag = false
        setSheet()
        expand()
        assertEquals(MIDDLE, top)
        collapse()
        assertEquals(LOW, top)
        tap()
        assertEquals(MIDDLE, top)
    }

    // 퇴장 중에는 의미 정보가 없다. 접근성 서비스가 받아 둔 동작을 부르는 것처럼 미리 꺼내 둔다.
    @Test
    fun actionsAreIgnoredWhileClosing() {
        setSheet()
        expand()
        val config = handle.fetchSemanticsNode().config
        val actions = listOf(SemanticsActions.Expand, SemanticsActions.Collapse).map { checkNotNull(config[it].action) }
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { visible = false }
        repeat(3) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
        }
        composeRule.runOnUiThread { actions.forEach { assertFalse(it()) } }
    }

    @Test
    fun tapExpandsOneSnap() {
        setSheet()
        tap()
        assertEquals(MIDDLE, top)
        tap()
        assertEquals(HIGH, top)
        tap()
        assertEquals("tap at the top does not close", HIGH, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun rapidHandleTapsStopAtTopWithoutDismiss() {
        setSheet()
        composeRule.mainClock.autoAdvance = false
        tap()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue("still moving to the middle: $top", top > MIDDLE && top < LOW)
        repeat(4) { tap() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(HIGH, top)
        assertEquals(NONE, reasons)
    }

    // 터치 영역은 시트 위쪽 끝 위로도 나가 있다.
    @Test
    fun handleAboveSheetIsBlockedDuringEnter() {
        setSheet()
        val gestures =
            mapOf<String, TouchInjectionScope.() -> Unit>(
                "tap" to { up() },
                "drag up" to {
                    repeat(DRAG_MOVES) { moveBy(Offset(0f, -30f), delayMillis = 0) }
                    up()
                },
            )
        val tops =
            gestures.mapValues { (name, finish) ->
                reopenPaused()
                composeRule.mainClock.advanceTimeBy(ALMOST_OPEN_MILLIS)
                // 입력 범위 안에서 top을 부르면 시트가 아니라 창의 위쪽 끝이 나온다.
                val aboveSheet = Offset(HANDLE_X, top - 10f)
                assertTrue("$name while opening: $top", top > LOW)
                composeRule.sheetWindow().performTouchInput {
                    down(aboveSheet)
                    finish()
                }
                composeRule.mainClock.autoAdvance = true
                composeRule.waitForIdle()
                top
            }
        assertEquals(gestures.mapValues { LOW }, tops)
        // 대조군: 다 열린 뒤에는 같은 자리의 탭이 한 칸 올린다.
        composeRule.sheetWindow().performTouchInput { click(Offset(HANDLE_X, LOW - 10f)) }
        composeRule.waitForIdle()
        assertEquals(MIDDLE, top)
    }

    // 끌기를 탭으로도 처리하면 낮은 자리에 놓은 시트가 한 칸 올라간다.
    @Test
    fun slowHandleDragDownStaysAtLowerSnap() {
        setSheet()
        expand()
        assertEquals(MIDDLE, top)
        composeRule.dragAndHold(Offset(HANDLE_X, top + 8f), 150f)
        assertEquals("the handle drags the sheet", MIDDLE + 150f, top, 1f)
        composeRule.releaseStill()
        assertEquals(LOW, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun keyboardWaitsForFingerOnHandle() {
        setSheet()
        expand()
        composeRule.dispatchSheetInsets(KEYBOARD)
        val outsideSheet = Offset(HANDLE_X, top - 8f)
        composeRule.sheetWindow().performTouchInput { down(outsideSheet) }
        composeRule.dispatchSheetInsets()
        assertEquals("only the height changes", HIGH, top)
        // 손잡이가 손가락보다 56 아래로 내려갔다. 조금이라도 움직이면 영역 밖이라 탭이 취소된다. 그대로 떼면 탭이라 한 칸 펼친다.
        composeRule.sheetWindow().performTouchInput { moveBy(Offset(1f, 0f)) }
        composeRule.releaseStill()
        assertEquals("returns to the remembered snap", MIDDLE, top)
    }

    // 움직이지 않은 손가락은 키보드가 사라져도 탭이다. 탭은 미룬 이동을 대신한다.
    @Test
    fun stillFingerOnHandleIsTapAfterKeyboardGone() {
        setSheet()
        expand()
        composeRule.dispatchSheetInsets(KEYBOARD)
        val outsideSheet = Offset(HANDLE_X, top - 8f)
        composeRule.sheetWindow().performTouchInput { down(outsideSheet) }
        composeRule.dispatchSheetInsets()
        composeRule.releaseStill()
        assertEquals("expands one snap", HIGH, top)
    }

    @Test
    fun tapWithoutSnapPointsDoesNothing() {
        snapPoints = null
        setSheet()
        val before = top
        tap()
        assertEquals(before, top)
        assertEquals(NONE, reasons)
    }

    @Test
    fun dismissActionStaysAtEverySnap() {
        setSheet()
        listOf(LOW, MIDDLE, HIGH).forEachIndexed { index, snap ->
            assertEquals(snap, top)
            assertTrue("dismiss at $snap", has(SemanticsActions.Dismiss))
            handle.performSemanticsAction(SemanticsActions.Dismiss)
            composeRule.waitForIdle()
            assertEquals(List(index + 1) { PushlogDismissReason.CLOSE_BUTTON }, reasons)
            if (snap != HIGH) expand()
        }
    }

    @Test
    fun touchBottomShortensTouchAreaWithoutMovingBar() {
        var touchBottom by mutableStateOf<Dp?>(null)
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                val scope = rememberCoroutineScope()
                val drag = remember { SheetDragState(scope, mutableIntStateOf(0), { error("not moved") }, { true }, { true }, { 8f }) }
                BottomSheetHandle(drag, { true }, Modifier, Modifier.testTag(HANDLE), touchBottom)
            }
        }
        val bar = composeRule.onNodeWithTag(HANDLE, useUnmergedTree = true).onChildAt(0)
        val barTop = bar.getUnclippedBoundsInRoot().top
        val full = handle.getUnclippedBoundsInRoot()
        assertEquals(44f, full.height.value)

        touchBottom = 24.dp
        composeRule.waitForIdle()

        val short = handle.getUnclippedBoundsInRoot()
        assertEquals(38f, short.height.value)
        assertEquals("the top edge stays", full.top, short.top)
        assertEquals("the bar stays", barTop, bar.getUnclippedBoundsInRoot().top)
    }

    private fun label(key: SemanticsPropertyKey<out AccessibilityAction<*>>): String? =
        handle
            .fetchSemanticsNode()
            .config
            .getOrNull(key)
            ?.label

    private fun has(key: SemanticsPropertyKey<*>): Boolean = key in handle.fetchSemanticsNode().config

    private fun assertActions(
        expand: Boolean,
        collapse: Boolean,
    ) {
        assertEquals("expand", expand, has(SemanticsActions.Expand))
        assertEquals("collapse", collapse, has(SemanticsActions.Collapse))
    }

    private fun expand() {
        handle.performSemanticsAction(SemanticsActions.Expand)
        composeRule.waitForIdle()
    }

    private fun collapse() {
        handle.performSemanticsAction(SemanticsActions.Collapse)
        composeRule.waitForIdle()
    }

    private fun tap() {
        handle.performTouchInput { click() }
        if (composeRule.mainClock.autoAdvance) composeRule.waitForIdle()
    }

    /** 닫았다가 다시 열고 새 창이 붙은 프레임에서 멈춘다. */
    private fun reopenPaused() {
        visible = false
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            visible = true
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        composeRule.dispatchSheetInsets()
    }

    private fun setSheet() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                PushlogBottomSheet(
                    visible = visible,
                    onDismissRequest = { reasons += it },
                    modifier = Modifier.testTag(DRAGGED_SHEET),
                    title = "제목",
                    showHandle = true,
                    dismissOnDrag = dismissOnDrag,
                    snapPoints = snapPoints,
                ) { Box(Modifier.height(100.dp)) }
            }
        }
        composeRule.dispatchSheetInsets()
    }

    private companion object {
        const val HANDLE = "handle"

        // 너비 400인 창의 가운데.
        const val HANDLE_X = 200f
        const val KEYBOARD = 300
        const val DRAG_MOVES = 7

        // SEED bottom-sheet 정의의 입장 시간 d6(300ms)이 끝나기 전이다.
        const val ALMOST_OPEN_MILLIS = 200L
        const val LOW = 560f
        const val MIDDLE = 320f
        const val HIGH = 80f
        val THREE_SNAPS: List<PushlogSheetSnapPoint> = listOf(0.3f, 0.6f, 0.9f).map { PushlogSheetSnapPoint.Fraction(it) }
        val NONE = emptyList<PushlogDismissReason>()
    }
}
