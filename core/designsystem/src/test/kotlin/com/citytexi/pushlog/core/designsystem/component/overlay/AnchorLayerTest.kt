package com.citytexi.pushlog.core.designsystem.component.overlay

import android.content.pm.ApplicationInfo
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.platform.app.InstrumentationRegistry
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import com.citytexi.pushlog.core.designsystem.theme.shadow.pushlogShadow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. 화면은 400x800이고 안전 영역은 테스트가 보낸 만큼이다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class AnchorLayerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var visible by mutableStateOf(false)
    private var anchor by mutableStateOf(IntRect(IntOffset(180, 300), IntSize(40, 40)))
    private var anchorTransform by mutableStateOf(Transform())
    private val reasons = mutableListOf<PushlogDismissReason>()
    private var anchorClicks = 0
    private lateinit var state: ModalLayerState

    @Test
    fun contentSitsBelowAnchor() {
        openLayer()
        assertEquals(anchor.bottom.dp + GUTTER, pane().top)
        assertEquals(anchor.center.x.dp, (pane().left + pane().right) / 2)
        assertEquals("narrow content is widened to the minimum", 320.dp, pane().width)
    }

    @Test
    fun backAndOutsideAreDistinct() {
        openLayer()
        composeRule.pressBack()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
        reasons.clear()
        composeRule.pressEscape()
        assertEquals(listOf(PushlogDismissReason.BACK), reasons)
        reasons.clear()
        composeRule.tapOutside()
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun outsideTapDoesNotReachPageBehind() {
        setLayer()
        // 대조군: 닫혀 있으면 같은 탭이 앵커 버튼에 닿는다.
        composeRule.tapScreen(anchor.center)
        assertEquals("anchor works while closed", 1, anchorClicks)
        open()
        composeRule.tapScreen(anchor.center)
        assertEquals(1, anchorClicks)
        assertEquals(listOf(PushlogDismissReason.OUTSIDE), reasons)
    }

    @Test
    fun outsideTapDisabledSendsNothing() {
        setLayer(dismissOnOutsideTap = false)
        open()
        composeRule.tapOutside()
        assertEquals(emptyList<PushlogDismissReason>(), reasons)
    }

    @Test
    fun contentFollowsMovingAnchor() {
        openLayer()
        assertEquals(348.dp, pane().top)
        anchor = anchor.translate(0, 100)
        composeRule.waitForIdle()
        assertEquals(448.dp, pane().top)
        // 자리는 그대로 두고 크기만 바꾼다.
        anchor = IntRect(anchor.topLeft, IntSize(60, 70))
        composeRule.waitForIdle()
        assertEquals(478.dp, pane().top)
        assertEquals(anchor.center.x.dp, (pane().left + pane().right) / 2)
    }

    /** 키보드가 창을 통째로 밀면(adjustPan) `onGloballyPositioned`가 오지 않는다. */
    @Test
    fun contentFollowsAnchorWhenHostWindowPans() {
        setLayer()
        openWithFrames()
        assertEquals(348.dp, pane().top)
        panHostWindow(-200f)
        assertEquals(148.dp, pane().top)
        panHostWindow(0f)
        assertEquals("the keyboard hides", 348.dp, pane().top)
    }

    @Test
    fun stillHostWindowDoesNotPlaceAgain() {
        var placements = 0
        setLayer(paneModifier = Modifier.height(200.dp).onGloballyPositioned { placements++ })
        openWithFrames()
        // 대조군: 창이 밀리면 다시 놓인다.
        placements = 0
        panHostWindow(-200f)
        assertTrue("panning places again", placements > 0)
        placements = 0
        repeat(10) {
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.waitForIdle()
        }
        assertEquals(0, placements)
    }

    // 화면에 보이는 부분만 앵커로 보면 가운데가 200이 되어 내용이 40에서 시작한다.
    @Test
    fun clippedAnchorKeepsWholeSize() {
        anchor = IntRect(left = -100, top = 300, right = 460, bottom = 340)
        openLayer()
        assertEquals(20.dp, pane().left)
    }

    // 뒤집거나 돌린 앵커는 왼쪽 위 모서리가 화면에서 왼쪽 위에 있지 않다.
    @Test
    fun transformedAnchorUsesItsBoundsOnScreen() {
        anchor = IntRect(IntOffset(100, 300), IntSize(80, 40))
        setLayer()
        open()
        listOf(
            "mirrored" to Transform(scaleX = -1f),
            "upside down" to Transform(scaleY = -1f),
            "half turn" to Transform(rotation = 180f),
        ).forEach { (name, transform) ->
            anchorTransform = transform
            composeRule.waitForIdle()
            assertEquals(name, anchor.bottom.dp + GUTTER, pane().top)
            assertEquals(name, 16.dp, pane().left)
        }
        // 가운데 (140, 320)을 축으로 돌면 40x80이 되어 아래 끝이 360이다.
        anchorTransform = Transform(rotation = 90f)
        composeRule.waitForIdle()
        assertEquals("quarter turn", 360.dp + GUTTER, pane().top)
        // 45도면 한 변이 (80 + 40) / √2 = 84.85인 정사각형이 감싼다.
        anchorTransform = Transform(rotation = 45f)
        composeRule.waitForIdle()
        assertEquals("eighth turn", 362.dp + GUTTER, pane().top)
    }

    @Test
    fun safeAreaIsAvoided() {
        setLayer(paneModifier = Modifier.height(2000.dp))
        open()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 48)
        assertEquals("below is wider", (800 - 48 - 16).dp, pane().bottom)
        assertEquals(anchor.bottom.dp + GUTTER, pane().top)
        anchor = IntRect(IntOffset(0, 500), IntSize(40, 40))
        composeRule.waitForIdle()
        assertEquals("above is wider", (24 + 16).dp, pane().top)
        assertEquals(anchor.top.dp - GUTTER, pane().bottom)
        assertEquals("pushed in from the side", 16.dp, pane().left)
    }

    // 가로로 든 폰: 왼쪽에 컷아웃, 오른쪽에 내비게이션 바가 있다.
    @Test
    @Config(qualifiers = "w800dp-h400dp-mdpi")
    fun sideSafeAreaIsAvoided() {
        anchor = IntRect(IntOffset(40, 100), IntSize(40, 40))
        setLayer(paneModifier = Modifier.height(50.dp))
        open()
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0, cutoutLeft = 40, navigationBarRight = 48)
        assertEquals("beside the cutout", (40 + 16).dp, pane().left)
        anchor = IntRect(IntOffset(712, 100), IntSize(40, 40))
        composeRule.waitForIdle()
        assertEquals("beside the navigation bar", (800 - 48 - 16).dp, pane().right)
    }

    @Test
    fun keyboardMovesContentAboveIt() {
        openLayer()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 48)
        assertEquals("below the anchor without keyboard", 548.dp, pane().bottom)
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 48, ime = 300)
        assertTrue("${pane()}", pane().bottom <= (800 - 300 - 16).dp)
        assertEquals("keeps its height", 200.dp, pane().height)
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 48)
        assertEquals("returns when the keyboard hides", 548.dp, pane().bottom)
    }

    @Test
    fun keyboardOverAnchorMovesContentAboveIt() {
        anchor = IntRect(IntOffset(180, 600), IntSize(40, 40))
        openLayer()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 48, ime = 300)
        assertTrue("${pane()}", pane().bottom <= (800 - 300 - 16).dp && pane().top >= (24 + 16).dp)
        assertEquals("keeps its height", 200.dp, pane().height)
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 48)
        assertEquals("returns to the anchor when the keyboard hides", anchor.top.dp - GUTTER, pane().bottom)
    }

    @Test
    fun contentDoesNotPadSafeAreaAgain() {
        setLayer(paneModifier = Modifier.safeDrawingPadding()) { Box(Modifier.size(100.dp).testTag(CHILD)) }
        open()
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 48)
        assertEquals(100.dp, pane().height)
        assertEquals(pane().top, bounds(CHILD).top)
    }

    @Test
    fun heightLimitsReachContent() {
        anchor = IntRect(IntOffset(180, 760), IntSize(40, 40))
        setLayer(paneModifier = Modifier.height(2000.dp))
        open()
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        assertEquals("definition maximum", 600.dp, pane().height)
        anchor = IntRect(IntOffset(0, 40), IntSize(400, 720))
        composeRule.waitForIdle()
        assertEquals("minimum when both sides are cramped", 240.dp, pane().height)
        assertTrue("${pane()}", pane().top >= 16.dp && pane().bottom <= (800 - 16).dp)
    }

    @Test
    fun crampedMinimumIsCallersChoice() {
        anchor = IntRect(IntOffset(0, 40), IntSize(400, 720))
        var minHeight by mutableStateOf(100.dp)
        composeRule.setContent { Page(paneModifier = Modifier.height(2000.dp), minHeightWhenCramped = minHeight) }
        open()
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 0)
        assertEquals(100.dp, pane().height)
        minHeight = 300.dp
        composeRule.waitForIdle()
        assertEquals(300.dp, pane().height)
        composeRule.dispatchInsets(statusBar = 0, navigationBar = 500)
        assertEquals("capped by the boundary", (800 - 500 - 16 * 2).dp, pane().height)
    }

    @Test
    fun rtlMirrorsPlacement() {
        // Dialog는 방향을 뷰로 넘긴다. 라이브러리의 테스트 앱에는 supportsRtl이 없어 뷰가 이를 무시한다.
        composeRule.activity.applicationInfo.run { flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL }
        anchor = IntRect(IntOffset(30, 300), IntSize(340, 40))
        var direction by mutableStateOf(LayoutDirection.Rtl)
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) { Page(placement = PushlogPlacement.BOTTOM_START) }
        }
        open()
        assertEquals(anchor.right.dp, pane().right)
        assertEquals(320.dp, pane().width)
        direction = LayoutDirection.Ltr
        composeRule.waitForIdle()
        assertEquals(anchor.left.dp, pane().left)
    }

    @Test
    fun splitWindowOffsetIsConverted() {
        assertEquals(IntRect(100, 100, 200, 140), anchorInLayer(Rect(100f, 900f, 200f, 940f), Offset(0f, 800f)))
    }

    @Test
    fun enterScalesFromAnchorSide() {
        // 화면 가운데에서 멀어야 기준점이 앵커 쪽인지 드러난다.
        anchor = IntRect(IntOffset(180, 100), IntSize(40, 40))
        setLayer()
        openHalfway()
        val below = pane()
        assertScaledWithProgress(below)
        assertEquals(anchor.bottom + 8f, below.top.value, 1f)
        assertEquals("centered on the anchor", anchor.center.x.toFloat(), (below.left + below.right).value / 2, 1f)
        finishMotion()
        assertEquals(320.dp, pane().width)
        assertEquals(anchor.bottom.dp + GUTTER, pane().top)
    }

    @Test
    fun enterScalesFromAnchorSideWhenFlipped() {
        anchor = IntRect(IntOffset(180, 700), IntSize(40, 40))
        setLayer()
        openHalfway()
        val above = pane()
        assertScaledWithProgress(above)
        assertEquals(anchor.top - 8f, above.bottom.value, 1f)
        finishMotion()
        assertEquals(anchor.top.dp - GUTTER, pane().bottom)
    }

    // 앵커가 창의 가운데가 아니어야 가로 기준점이 앵커 쪽인지 드러난다.
    @Test
    fun enterScalesFromAlignedEdge() {
        anchor = IntRect(IntOffset(30, 100), IntSize(40, 40))
        composeRule.setContent { Page(placement = PushlogPlacement.BOTTOM_START) }
        composeRule.waitForIdle()
        openHalfway()
        assertScaledWithProgress(pane())
        assertEquals(anchor.left.toFloat(), pane().left.value, 0.5f)
        finishMotion()
        assertEquals(anchor.left.dp, pane().left)
    }

    @Test
    fun shadowIsNotCutDuringMotion() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                val floating = PushlogTheme.color.bg.layerFloating
                Page(
                    paneModifier =
                        Modifier
                            .height(200.dp)
                            .pushlogShadow(PushlogTheme.shadow.s3, RectangleShape)
                            .background(floating),
                )
            }
        }
        composeRule.waitForIdle()
        openHalfway()
        assertTrue("progress ${state.progress}", state.progress in 0.1f..0.95f)
        assertShadowAroundPane("entering")
        finishMotion()
        assertShadowAroundPane("open")
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun movingAnchorDoesNotRecomposeContent() {
        var text by mutableStateOf("a")
        var contentCompositions = 0
        setLayer {
            Box(Modifier.testTag(text))
            SideEffect { contentCompositions++ }
        }
        open()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 내용이 읽는 값을 바꾸면 둘 다 센다. 0이면 아래 단언이 의미 없이 통과한다.
            contentCompositions = 0
            text = "b"
            composeRule.waitForIdle()
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            assertTrue("content counted $contentCompositions", contentCompositions > 0)
            tracer.compositions = 0
            contentCompositions = 0
            repeat(5) {
                anchor = anchor.translate(3, 20)
                composeRule.waitForIdle()
                assertEquals("move $it reached the content", anchor.bottom.dp + GUTTER, pane().top)
            }
        } finally {
            Composer.setTracer(null)
        }
        assertEquals("designsystem compositions", 0, tracer.compositions)
        assertEquals("content compositions", 0, contentCompositions)
    }

    @Test
    fun contentIsPlacedOnlyAtCurrentAnchor() {
        val tops = mutableListOf<Float>()
        setLayer(paneModifier = Modifier.height(200.dp).onGloballyPositioned { tops += it.positionInRoot().y })
        listOf("first open", "reopened after the anchor moved").forEach { phase ->
            open()
            assertTrue("$phase: content was placed", tops.isNotEmpty())
            // 입장 배율 때문에 최종 위치에서 조금 벗어난다.
            val expected = anchor.bottom + 8f
            assertTrue("$phase: $tops", tops.all { it in expected - 8f..expected + 8f })
            visible = false
            composeRule.waitForIdle()
            anchor = anchor.translate(0, 100)
            composeRule.waitForIdle()
            tops.clear()
        }
    }

    @Test
    fun focusMovesToContentAndReturns() {
        // 터치 모드가 아니면 창이 스스로 첫 요소에 포커스를 줘서 레이어의 요청을 확인할 수 없다.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        setLayer()
        composeRule.onNodeWithTag(ANCHOR).requestFocus()
        composeRule.onNodeWithTag(ANCHOR).assertIsFocused()
        open()
        composeRule.onNodeWithTag(PANE).assertIsFocused()
        visible = false
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(ANCHOR).assertIsFocused()
    }

    /** 부른 창을 [y]만큼 밀고 두 프레임을 보낸다. 시계가 저절로 가면 테스트 규칙이 매 프레임 도는 effect를 취소하므로 [openWithFrames]로 연다. */
    private fun panHostWindow(y: Float) {
        composeRule.runOnUiThread {
            composeRule.activity
                .findViewById<View>(android.R.id.content)
                .translationY = y
        }
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.waitForIdle()
    }

    private fun openLayer() {
        setLayer()
        open()
    }

    private fun setLayer(
        dismissOnOutsideTap: Boolean = true,
        paneModifier: Modifier = Modifier.height(200.dp),
        content: @Composable (ModalLayerState) -> Unit = {},
    ) {
        composeRule.setContent { Page(dismissOnOutsideTap = dismissOnOutsideTap, paneModifier = paneModifier, content = content) }
        composeRule.waitForIdle()
    }

    /** [anchor] 자리에 버튼과 레이어를 담은 `Box`를 둔 화면. 앵커가 움직여도 조합되지 않게 배치에서 읽는다. */
    @Composable
    private fun Page(
        placement: PushlogPlacement = PushlogPlacement.BOTTOM,
        dismissOnOutsideTap: Boolean = true,
        paneModifier: Modifier = Modifier.height(200.dp),
        minHeightWhenCramped: Dp = 240.dp,
        content: @Composable (ModalLayerState) -> Unit = {},
    ) {
        PushlogTheme(darkTheme = false) {
            Box(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
                Box(
                    Modifier.layout { measurable, _ ->
                        val placeable = measurable.measure(Constraints.fixed(anchor.width, anchor.height))
                        // 크기를 0으로 알린다. 화면보다 큰 크기를 알리면 Compose가 가운데로 옮겨 놓는다.
                        layout(0, 0) {
                            // 층 안에서 읽으면 다시 그릴 때에야 위치가 온다. 테스트의 waitForIdle은 배치만 기다린다.
                            val transform = anchorTransform
                            placeable.placeWithLayer(anchor.topLeft) {
                                scaleX = transform.scaleX
                                scaleY = transform.scaleY
                                rotationZ = transform.rotation
                            }
                        }
                    },
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .testTag(ANCHOR)
                            .focusable()
                            .clickable { anchorClicks++ },
                    )
                    TestAnchorLayer(
                        visible = visible,
                        paneTag = PANE,
                        onDismissRequest = { reasons += it },
                        placement = placement,
                        dismissOnOutsideTap = dismissOnOutsideTap,
                        paneModifier = paneModifier,
                        minHeightWhenCramped = minHeightWhenCramped,
                    ) {
                        state = it
                        content(it)
                    }
                }
            }
        }
    }

    private fun open() {
        visible = true
        composeRule.waitForIdle()
    }

    /** 입장 모션 중간에서 시계를 멈춘다. */
    private fun openHalfway() {
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            visible = true
            Snapshot.sendApplyNotifications()
        }
        composeRule.mainClock.advanceTimeByFrame()
        // 새 창의 내용은 창이 붙을 때 조합된다. 메인 루퍼를 돌려 붙인다. 시계는 가지 않는다.
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(HALFWAY_MILLIS)
    }

    /** 시계를 멈춘 채 열고 입장 모션이 끝날 때까지 보낸다. */
    private fun openWithFrames() {
        openHalfway()
        composeRule.mainClock.advanceTimeBy(ENTER_END_MILLIS)
        composeRule.waitForIdle()
        assertEquals(1f, state.progress)
    }

    private fun finishMotion() {
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    private fun assertScaledWithProgress(pane: DpRect) {
        assertTrue("progress ${state.progress}", state.progress in 0.1f..0.95f)
        val scale = ANCHOR_HIDDEN_SCALE + (1f - ANCHOR_HIDDEN_SCALE) * state.progress
        assertEquals(320f * scale, pane.width.value, 0.5f)
        assertEquals(200f * scale, pane.height.value, 0.5f)
    }

    private fun assertShadowAroundPane(phase: String) {
        val pane = pane()
        val pixels = windowPixels()
        val centerX = ((pane.left + pane.right).value / 2).toInt()
        val centerY = ((pane.top + pane.bottom).value / 2).toInt()
        val outside =
            mapOf(
                "left" to pixels[pane.left.value.toInt() - 4, centerY],
                "right" to pixels[pane.right.value.toInt() + 4, centerY],
                "bottom" to pixels[centerX, pane.bottom.value.toInt() + 4],
            )
        outside.forEach { (side, color) -> assertTrue("$phase $side alpha ${color.alpha}", color.alpha > 0f) }
        // 대조군: 그림자가 닿지 않는 곳은 비어 있다.
        assertEquals("$phase corner", 0f, pixels[0, 0].alpha)
    }

    private fun pane(): DpRect = bounds(PANE)

    private fun bounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getBoundsInRoot()

    private fun windowPixels(): PixelMap = composeRule.onNode(isDialog()).captureToImage().toPixelMap()

    private data class Transform(
        val scaleX: Float = 1f,
        val scaleY: Float = 1f,
        val rotation: Float = 0f,
    )

    private companion object {
        const val PANE = "pane"
        const val ANCHOR = "anchor"
        const val CHILD = "child"
        const val HALFWAY_MILLIS = 80L
        const val ENTER_END_MILLIS = 1000L
        val GUTTER = 8.dp
    }
}
