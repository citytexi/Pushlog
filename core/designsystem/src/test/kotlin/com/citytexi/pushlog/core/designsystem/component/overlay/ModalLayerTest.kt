package com.citytexi.pushlog.core.designsystem.component.overlay

import android.app.Dialog
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.descendants
import androidx.test.platform.app.InstrumentationRegistry
import com.citytexi.pushlog.core.designsystem.component.wheelpicker.setAnimatorScale
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
class ModalLayerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(false)
    private val reasons = mutableListOf<PushlogDismissReason>()
    private var exits = 0
    private lateinit var state: ModalLayerState

    @After
    fun resetAnimatorScale() = composeRule.setAnimatorScale(1f)

    @Test
    fun hiddenFromStartCreatesNoWindow() {
        setLayer()
        composeRule.onNodeWithTag(PANE).assertDoesNotExist()
        assertNull(ShadowDialog.getLatestDialog())
        assertEquals(0, exits)
    }

    @Test
    fun backSendsBackOnce() {
        openLayer()
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
    }

    @Test
    fun escapeSendsBackOnce() {
        openLayer()
        composeRule.pressEscape()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
    }

    @Test
    fun outsideTapSendsOutsideOnce() {
        openLayer()
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun outsideTapDisabledSendsNothing() {
        openLayer(dismissOnOutsideTap = false)
        composeRule.tapOutside()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun hiddenScrimDrawsNothingButTakesOutsideTap() {
        var showScrim by mutableStateOf(true)
        composeRule.setContent {
            PushlogTheme(darkTheme = false) { TestModalLayer(visible, PANE, { reasons += it }, showScrim = showScrim) }
        }
        open()
        // 대조군: scrim이 있으면 같은 픽셀에 색이 있다.
        assertTrue("scrim alpha ${windowCornerAlpha()}", windowCornerAlpha() > 0f)

        showScrim = false
        composeRule.waitForIdle()
        assertEquals(0f, windowCornerAlpha())
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun hostContentLivesWithWindow() {
        var composed = false
        var hostView: View? = null
        lateinit var outerView: View
        composeRule.setContent {
            outerView = LocalView.current
            PushlogTheme(darkTheme = false) {
                TestModalLayer(
                    visible = visible,
                    paneTag = PANE,
                    onDismissRequest = {},
                    hostContent = {
                        hostView = LocalView.current
                        DisposableEffect(Unit) {
                            composed = true
                            onDispose { composed = false }
                        }
                    },
                )
            }
        }
        composeRule.waitForIdle()
        assertFalse("closed", composed)
        open()
        assertTrue("open", composed)
        assertSame("composed in the host window", outerView, hostView)
        commitWithPausedClock(false)
        advance(EXIT_MILLIS - 1)
        assertTrue(latestDialog().isShowing)
        assertTrue("exiting", composed)
        advance(FRAME_SLACK_MILLIS)
        assertFalse(latestDialog().isShowing)
        assertFalse("window gone", composed)
    }

    @Test
    fun accessibilityDismissSendsCloseButton() {
        openLayer()
        composeRule.onNodeWithTag(PANE).performSemanticsAction(SemanticsActions.Dismiss)
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.CLOSE_BUTTON), reasons)
    }

    @Test
    fun rejectedRequestKeepsLayerOpen() {
        openLayer()
        composeRule.pressBack()
        composeRule.tapOutside()
        composeRule.onNodeWithTag(PANE).assertExists()
        assertEquals(listOf(PushlogDismissReason.BACK, PushlogDismissReason.OUTSIDE), reasons)
        assertEquals(1f, state.progress)
        assertEquals(0, exits)
    }

    @Test
    fun exitRemovesWindowThenCallsOnExitedOnce() {
        var dialog: Dialog? = null
        var showingInCallback: Boolean? = null
        var contentComposed = false
        setLayer(onExited = { showingInCallback = dialog?.isShowing }) {
            DisposableEffect(Unit) {
                contentComposed = true
                onDispose { contentComposed = false }
            }
        }
        open()
        val opened = latestDialog()
        dialog = opened
        commitWithPausedClock(false)
        advance(EXIT_MILLIS - 1)
        assertTrue(opened.isShowing)
        assertTrue(contentComposed)
        assertEquals(0, exits)
        advance(FRAME_SLACK_MILLIS)
        assertFalse(contentComposed)
        assertFalse(opened.isShowing)
        assertEquals(1, exits)
        assertEquals(false, showingInCallback)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(1, exits)
    }

    @Test
    fun reopenDuringExitKeepsWindow() {
        var created = 0
        var remembered = 0
        setLayer { remembered = remember { ++created } }
        open()
        val dialog = latestDialog()
        commitWithPausedClock(false)
        advance(100)
        val atReopen = state.progress
        assertTrue("exit is under way: $atReopen", atReopen in 0.05f..0.95f)
        setVisibleNow(true)
        var last = atReopen
        repeat(30) { frame ->
            composeRule.mainClock.advanceTimeByFrame()
            // 다시 여는 상태가 반영되기 전 한 프레임은 퇴장이 더 진행될 수 있다.
            if (frame == 0) {
                assertTrue("no jump: $atReopen to ${state.progress}", atReopen - state.progress in -0.3f..0.3f)
            } else {
                assertTrue("frame $frame goes up: $last to ${state.progress}", state.progress >= last)
            }
            last = state.progress
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(1f, state.progress)
        assertEquals(1, remembered)
        assertEquals(1, created)
        assertSame(dialog, latestDialog())
        assertEquals(0, exits)
        assertTrue(state.acceptsInput)
    }

    @Test
    fun inputDuringExitIsIgnored() {
        var clicks = 0
        setLayer { Box(Modifier.size(80.dp).testTag(BUTTON).clickable { clicks++ }) }
        open()
        val button = composeRule.onNodeWithTag(BUTTON)
        button.requestFocus()
        // 퇴장 중에는 버튼이 의미 정보 트리에 없어 창 좌표로 누른다. 열려 있을 때도 같은 방법으로 눌러 눌리는 자리인지 먼저 본다.
        val buttonCenter = button.fetchSemanticsNode().boundsInRoot.center
        val window = composeRule.onNode(isDialog())
        window.performTouchInput { click(buttonCenter) }
        window.performKeyInput { pressKey(Key.Enter) }
        composeRule.waitForIdle()
        assertEquals("button works while open", 2, clicks)
        commitWithPausedClock(false)
        advance(50)
        assertFalse(state.acceptsInput)
        window.performTouchInput { click(buttonCenter) }
        window.performKeyInput { pressKey(Key.Enter) }
        composeRule.tapOutside()
        composeRule.pressBack()
        composeRule.pressEscape()
        assertTrue(state.isShown)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(2, clicks)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        assertEquals(1, exits)
    }

    @Test
    fun accessibilityServiceCannotActDuringExit() {
        var clicks = 0
        setLayer { Box(Modifier.size(80.dp).testTag(BUTTON).clickable { clicks++ }) }
        open()
        val buttonId = composeRule.onNodeWithTag(BUTTON).fetchSemanticsNode().id
        val paneId = composeRule.onNodeWithTag(PANE).fetchSemanticsNode().id
        assertTrue(performAccessibilityAction(buttonId, AccessibilityNodeInfo.ACTION_CLICK))
        assertEquals("service can click while open", 1, clicks)
        commitWithPausedClock(false)
        advance(50)
        // 서비스는 열려 있을 때 받아 둔 노드 id로 동작을 보낼 수 있다. 트리에서 숨는 것만으로는 부족하다.
        assertFalse(performAccessibilityAction(buttonId, AccessibilityNodeInfo.ACTION_CLICK))
        assertFalse(performAccessibilityAction(paneId, AccessibilityNodeInfo.ACTION_DISMISS))
        assertEquals(1, clicks)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
        setVisibleNow(true)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertTrue(performAccessibilityAction(buttonId, AccessibilityNodeInfo.ACTION_CLICK))
        assertEquals("service can click after reopening", 2, clicks)
    }

    @Test
    fun requestsAreIgnoredUntilWindowIsGone() {
        setLayer()
        open()
        val dialog = latestDialog()
        commitWithPausedClock(false)
        var frames = 0
        while (dialog.isShowing && frames < MAX_EXIT_FRAMES) {
            composeRule.pressBack()
            composeRule.mainClock.advanceTimeByFrame()
            frames++
        }
        assertFalse(dialog.isShowing)
        assertEquals(1, exits)
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun softKeyboardTextDuringExitIsIgnored() {
        val text = TextFieldState("a")
        setLayer { BasicTextField(text, Modifier.size(80.dp).testTag(BUTTON)) }
        open()
        composeRule.onNodeWithTag(BUTTON).requestFocus()
        val connection = checkNotNull(createInputConnection())
        commitText(connection, "b")
        assertEquals("keyboard types while open", "ab", text.text.toString())
        commitWithPausedClock(false)
        advance(80)
        assertTrue(state.isShown)
        commitText(connection, "c")
        createInputConnection()?.let { commitText(it, "d") }
        assertEquals("ab", text.text.toString())
        setVisibleNow(true)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(BUTTON).requestFocus()
        commitText(checkNotNull(createInputConnection()), "e")
        assertEquals("keyboard types after reopening", "abe", text.text.toString())
    }

    @Test
    fun requestsBeforeNextFrameAreSentOnce() {
        openLayer()
        val paneId = composeRule.onNodeWithTag(PANE).fetchSemanticsNode().id
        composeRule.runOnUiThread {
            sendBack()
            sendBack()
            assertFalse(accessibilityNodeProvider().performAction(paneId, AccessibilityNodeInfo.ACTION_DISMISS, null))
        }
        composeRule.waitForIdle()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
        // 거부된 요청이 다음 요청을 막으면 안 된다.
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK, PushlogDismissReason.BACK), reasons)
    }

    @Test
    fun closeRightAfterOpenLeavesNoWindow() {
        setLayer()
        composeRule.mainClock.autoAdvance = false
        // 창의 내용이 조합되기 전에 닫는다. 내용이 붙자마자 창이 사라진다.
        setVisibleNow(true)
        composeRule.mainClock.advanceTimeByFrame()
        setVisibleNow(false)
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertFalse(latestDialog().isShowing)
        assertEquals(1, exits)
    }

    @Test
    fun rapidTogglesLeaveNoWindow() {
        setLayer()
        repeat(RAPID_TOGGLES) { i ->
            composeRule.mainClock.autoAdvance = false
            setVisibleNow(i % 2 == 0)
            // 간격과 창이 붙는 시점을 바꿔 뜨는 도중, 사라지는 도중, 내용이 조합되기 전에 모두 뒤집히게 한다.
            repeat(1 + i % 4) { composeRule.mainClock.advanceTimeByFrame() }
            if (i % 3 == 0) composeRule.waitForIdle()
            assertTrue("toggle $i", ShadowDialog.getShownDialogs().count { it.isShowing } <= 1)
        }
        setVisibleNow(false)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val windows = ShadowDialog.getShownDialogs()
        assertTrue(windows.none { it.isShowing })
        assertEquals("one onExited per window", windows.size, exits)
    }

    @Test
    fun newestOnExitedRunsWhenItChangesWithRemoval() {
        val calls = mutableListOf<String>()
        composeRule.setContent {
            val removed = visible.not() && ::state.isInitialized && !state.isShown
            TestModalLayer(visible, PANE, {}, onExited = { calls += if (removed) "new" else "old" }) { state = it }
        }
        open()
        close()
        assertEquals(listOf("new"), calls)
    }

    @Test
    fun openOnFirstCompositionHasNoMotion() {
        composeRule.mainClock.autoAdvance = false
        visible = true
        var first: Pair<Float, Float>? = null
        setLayer { if (first == null) first = it.progress to it.scrimProgress }
        assertEquals(1f to 1f, first)
        repeat(5) {
            composeRule.mainClock.advanceTimeByFrame()
            assertEquals(1f to 1f, state.progress to state.scrimProgress)
        }
    }

    @Test
    fun enterAndExitUseSeedDurations() {
        setLayer()
        commitWithPausedClock(true)
        advance(ENTER_MILLIS - 1)
        assertTrue("content ${state.progress}", state.progress < 1f)
        assertTrue("scrim ${state.scrimProgress}", state.scrimProgress < 1f)
        advance(FRAME_SLACK_MILLIS)
        assertEquals(1f to 1f, state.progress to state.scrimProgress)
        commitWithPausedClock(false)
        advance(EXIT_MILLIS - 1)
        assertTrue("content ${state.progress}", state.progress > 0f)
        assertTrue("scrim ${state.scrimProgress}", state.scrimProgress > 0f)
        advance(FRAME_SLACK_MILLIS)
        assertEquals(0f to 0f, state.progress to state.scrimProgress)
        assertFalse(latestDialog().isShowing)
    }

    @Test
    fun reduceMotionEndsImmediately() {
        composeRule.setAnimatorScale(0f)
        setLayer()
        commitWithPausedClock(true)
        advance(FRAME_SLACK_MILLIS)
        assertEquals(1f to 1f, state.progress to state.scrimProgress)
        commitWithPausedClock(false)
        advance(FRAME_SLACK_MILLIS)
        assertFalse(latestDialog().isShowing)
        assertEquals(1, exits)
    }

    @Test
    fun focusMovesToPaneAndReturns() {
        // 터치 모드가 아니면 창이 스스로 첫 요소에 포커스를 줘서 레이어의 요청을 확인할 수 없다.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        setLayer()
        composeRule.onNodeWithTag(OPENER).requestFocus()
        composeRule.onNodeWithTag(OPENER).assertIsFocused()
        open()
        composeRule.onNodeWithTag(PANE).assertIsFocused()
        close()
        composeRule.onNodeWithTag(OPENER).assertIsFocused()
    }

    @Test
    fun contentAutofocusIsKept() {
        setLayer {
            val requester = remember { FocusRequester() }
            Box(
                Modifier
                    .size(40.dp)
                    .testTag(BUTTON)
                    .focusRequester(requester)
                    .focusable(),
            )
            LaunchedEffect(Unit) { requester.requestFocus() }
        }
        open()
        composeRule.onNodeWithTag(BUTTON).assertIsFocused()
    }

    @Test
    fun paneHasTitle() {
        openLayer()
        composeRule.onNodeWithTag(PANE).assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, PANE_TITLE))
    }

    @Test
    fun scrimIsNotInSemanticsTree() {
        openLayer()
        val children = composeRule.onNode(isDialog(), useUnmergedTree = true).fetchSemanticsNode().children
        assertEquals(listOf(PANE), children.map { it.config.getOrElse(SemanticsProperties.TestTag) { "untagged" } })
    }

    @Test
    fun densityOverrideReachesContent() {
        var fontScale = 0f
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                Layer { fontScale = LocalDensity.current.fontScale }
            }
        }
        open()
        assertEquals(2f, fontScale)
    }

    @Test
    fun platformDimAndAnimationAreOff() {
        openLayer()
        val attributes = checkNotNull(latestDialog().window).attributes
        assertEquals(0f, attributes.dimAmount)
        assertEquals(0, attributes.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        assertEquals(0, attributes.windowAnimations)
    }

    @Test
    fun systemBarAppearanceFollowsHostWindow() {
        setLayer()
        val host = composeRule.activity.window
        listOf(true, false).forEach { light ->
            composeRule.runOnUiThread {
                WindowCompat.getInsetsController(host, host.decorView).run {
                    isAppearanceLightStatusBars = light
                    isAppearanceLightNavigationBars = light
                }
                host.isNavigationBarContrastEnforced = light
            }
            open()
            val window = checkNotNull(latestDialog().window)
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            assertEquals(light, bars.isAppearanceLightStatusBars)
            assertEquals(light, bars.isAppearanceLightNavigationBars)
            assertEquals(light, window.isNavigationBarContrastEnforced)
            close()
        }
    }

    @Test
    fun systemBarAppearanceFollowsThemeWhileOpen() {
        var dark by mutableStateOf(false)
        setThemedLayer(isDark = { dark })
        open()
        listOf(true, false).forEach {
            dark = it
            composeRule.waitForIdle()
            assertBarsAreLight(!it)
        }
    }

    @Test
    fun systemBarAppearanceFollowsThemeReadInsideLayer() {
        var dark by mutableStateOf(false)
        setThemedLayer(isDark = { dark }) { Box(Modifier.size(if (dark) 10.dp else 20.dp)) }
        open()
        listOf(true, false).forEach {
            dark = it
            composeRule.waitForIdle()
            assertBarsAreLight(!it)
        }
    }

    @Test
    fun systemBarAppearanceIsCopiedWheneverLayerRecomposes() {
        var light by mutableStateOf(true)
        setThemedLayer(isDark = { false }, isLight = { light })
        open()
        listOf(false, true).forEach {
            light = it
            composeRule.waitForIdle()
            assertBarsAreLight(it)
        }
    }

    @Test
    fun openingNeverComposesContentAsExiting() {
        val accepts = mutableListOf<Boolean>()
        setLayer { accepts += it.acceptsInput }
        repeat(2) {
            // 창은 연 프레임이 끝난 뒤에 붙고 그때 내용이 처음 조합된다. 시계를 멈춰 그 조합을 본다.
            commitWithPausedClock(true)
            assertEquals("open $it", listOf(true), accepts)
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            assertEquals("open $it", listOf(true), accepts)
            close()
            accepts.clear()
        }
    }

    @Test
    fun leavingCompositionSkipsOnExited() {
        var present by mutableStateOf(true)
        visible = true
        composeRule.setContent { if (present) Layer {} }
        val dialog = latestDialog()
        assertTrue(dialog.isShowing)
        present = false
        composeRule.waitForIdle()
        assertFalse(dialog.isShowing)
        assertEquals(0, exits)
    }

    private fun openLayer(dismissOnOutsideTap: Boolean = true) {
        setLayer(dismissOnOutsideTap = dismissOnOutsideTap)
        open()
    }

    private fun setLayer(
        dismissOnOutsideTap: Boolean = true,
        onExited: () -> Unit = {},
        content: @Composable BoxScope.(ModalLayerState) -> Unit = {},
    ) {
        composeRule.setContent { Layer(dismissOnOutsideTap, onExited, content) }
    }

    @Composable
    private fun Layer(
        dismissOnOutsideTap: Boolean = true,
        onExited: () -> Unit = {},
        content: @Composable BoxScope.(ModalLayerState) -> Unit,
    ) {
        PushlogTheme(darkTheme = false) {
            Box(Modifier.size(40.dp).testTag(OPENER).focusable())
            TestModalLayer(
                visible = visible,
                paneTag = PANE,
                onDismissRequest = { reasons += it },
                dismissOnOutsideTap = dismissOnOutsideTap,
                onExited = {
                    exits++
                    onExited()
                },
            ) {
                state = it
                content(it)
            }
        }
    }

    /** 앱처럼 테마와 함께 원래 창의 시스템 바 모습을 바꾼다. */
    private fun setThemedLayer(
        isDark: () -> Boolean,
        isLight: @Composable () -> Boolean = { !isDark() },
        content: @Composable () -> Unit = {},
    ) {
        val host = composeRule.activity.window
        composeRule.setContent {
            val light = isLight()
            DisposableEffect(light) {
                WindowCompat.getInsetsController(host, host.decorView).run {
                    isAppearanceLightStatusBars = light
                    isAppearanceLightNavigationBars = light
                }
                onDispose {}
            }
            // 테마가 그대로여도 light가 바뀌면 레이어를 다시 조합하게 인자로 넘긴다.
            PushlogTheme(darkTheme = isDark()) { TestModalLayer(visible, PANE, {}, dismissOnOutsideTap = light) { content() } }
        }
    }

    private fun assertBarsAreLight(light: Boolean) {
        val window = checkNotNull(latestDialog().window)
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        assertEquals("status bar", light, bars.isAppearanceLightStatusBars)
        assertEquals("navigation bar", light, bars.isAppearanceLightNavigationBars)
    }

    private fun open() {
        visible = true
        composeRule.waitForIdle()
    }

    private fun close() {
        visible = false
        composeRule.waitForIdle()
    }

    // 상태를 바꾸고 그 조합이 끝난 프레임에서 멈춘다. 모션은 다음 프레임에 시작한다.
    private fun commitWithPausedClock(target: Boolean) {
        composeRule.mainClock.autoAdvance = false
        setVisibleNow(target)
        composeRule.mainClock.advanceTimeByFrame()
        // 새 창의 내용은 창이 붙을 때 조합된다. 메인 루퍼를 돌려 붙인다. 시계는 가지 않는다.
        composeRule.waitForIdle()
    }

    // 시계를 멈추면 쓰기 알림이 다음 프레임까지 밀릴 수 있어 바로 보낸다.
    private fun setVisibleNow(target: Boolean) =
        composeRule.runOnUiThread {
            visible = target
            Snapshot.sendApplyNotifications()
        }

    private fun performAccessibilityAction(
        nodeId: Int,
        action: Int,
    ): Boolean = composeRule.runOnIdle { accessibilityNodeProvider().performAction(nodeId, action, null) }

    private fun accessibilityNodeProvider(): AccessibilityNodeProvider = windowViews().firstNotNullOf { it.accessibilityNodeProvider }

    private fun createInputConnection(): InputConnection? =
        composeRule.runOnIdle { windowViews().firstNotNullOfOrNull { it.onCreateInputConnection(EditorInfo()) } }

    private fun commitText(
        connection: InputConnection,
        text: String,
    ) {
        composeRule.runOnIdle { connection.commitText(text, 1) }
        composeRule.waitForIdle()
    }

    private fun windowCornerAlpha(): Float =
        composeRule
            .onNode(isDialog())
            .captureToImage()
            .toPixelMap()[0, 0]
            .alpha

    private fun windowViews(): Sequence<View> = (checkNotNull(latestDialog().window).decorView as ViewGroup).descendants

    private fun advance(millis: Long) = composeRule.mainClock.advanceTimeBy(millis, ignoreFrameDuration = true)

    private companion object {
        const val PANE = "pane"
        const val BUTTON = "button"
        const val OPENER = "opener"
        const val MAX_EXIT_FRAMES = 60
        const val RAPID_TOGGLES = 60
    }
}
