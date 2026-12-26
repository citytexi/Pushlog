package com.citytexi.pushlog.core.designsystem.component.overlay

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 밀도가 1이라 dp와 px가 같다. 화면은 400x800이고 좌표는 모두 화면 기준이다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PopupLayerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val host = PopupLayerHost()

    @Test
    fun sitsAboveAnchorWithGutter() {
        composeRule.setContent { host.Page() }
        composeRule.show(host)
        val body = composeRule.popupBody()
        assertEquals("gutter 4 and arrow 8", host.anchor.top - 12f, body.bottom)
        assertEquals(
            host.anchor.center.x
                .toFloat(),
            body.center.x,
        )
        assertEquals("body and strip", IntRect(150, 308, 250, 376), composeRule.popupWindow())
    }

    @Test
    fun openFromStartHasSize() {
        host.visible = true
        composeRule.setContent { host.Page() }
        composeRule.waitForIdle()
        assertEquals(IntSize(100, 68), composeRule.popupWindow().size)
        assertEquals(host.anchor.top - 12f, composeRule.popupBody().bottom)
        assertEquals(1f, host.state.progress)
    }

    @Test
    fun rtlPutsStartAtRight() {
        // Popup은 방향을 뷰로 넘긴다. 라이브러리의 테스트 앱에는 supportsRtl이 없어 뷰가 이를 무시한다.
        composeRule.activity.applicationInfo.run { flags = flags or ApplicationInfo.FLAG_SUPPORTS_RTL }
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { host.Page(placement = PushlogPlacement.START) }
        }
        composeRule.show(host)
        assertEquals(host.anchor.right + 12f, composeRule.popupBody().left)
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun followsAnchorWithoutRecomposition() {
        var text by mutableStateOf("a")
        composeRule.setContent { host.Page { Box(Modifier.testTag(text)) } }
        composeRule.show(host)
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 조합이 일어나면 센다. 0이면 아래 단언이 의미 없이 통과한다.
            text = "b"
            composeRule.waitForIdle()
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            tracer.compositions = 0
            host.bodyCompositions = 0
            repeat(5) {
                host.anchor = host.anchor.translate(3, 20)
                composeRule.waitForIdle()
                assertEquals("move $it", host.anchor.top - 12f, composeRule.popupBody().bottom)
                assertEquals(
                    "move $it",
                    host.anchor.center.x
                        .toFloat(),
                    composeRule.popupBody().center.x,
                )
            }
            // 위에 자리가 없어 뒤집힌다. 화살표 방향이 바뀌어도 조합하지 않는다.
            host.anchor = IntRect(180, 40, 220, 80)
            composeRule.waitForIdle()
            assertEquals(host.anchor.bottom + 12f, composeRule.popupBody().top)
        } finally {
            Composer.setTracer(null)
        }
        assertEquals("designsystem compositions", 0, tracer.compositions)
        assertEquals("body compositions", 0, host.bodyCompositions)
    }

    @Test
    fun arrowPointsAtAnchorAfterFlip() {
        composeRule.setContent { host.Page() }
        composeRule.show(host)
        assertEquals("above the anchor", setOf(ArrowDirection.DOWN), drawnArrows())
        host.arrows.clear()
        host.anchor = IntRect(180, 40, 220, 80)
        composeRule.waitForIdle()
        assertEquals("flipped below the anchor", setOf(ArrowDirection.UP), drawnArrows())
    }

    // 키보드가 앵커를 높이의 절반보다 많이 밀어 올리면 화살표 옆에 앵커가 없다.
    @Test
    fun arrowIsNotDrawnWhenAnchorIsNotBesideIt() {
        composeRule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(composeRule.activity.window, false) }
        host.anchor = IntRect(180, 600, 220, 640)
        composeRule.setContent { host.Page(placement = PushlogPlacement.END) }
        composeRule.show(host)
        assertEquals("without keyboard", setOf(ArrowDirection.LEFT), drawnArrows())
        assertEquals("arrow at the strip", Color.RED, pixels().getPixel(4, 30))
        host.arrows.clear()
        dispatchKeyboard(300)
        assertEquals("hidden", emptySet<ArrowDirection>(), drawnArrows())
        assertEquals("strip is empty", Color.TRANSPARENT, pixels().getPixel(4, 30))
        dispatchKeyboard(0)
        assertEquals("returns", setOf(ArrowDirection.LEFT), drawnArrows())
    }

    @Test
    fun followsWindowResize() {
        host.anchor = IntRect(IntOffset(260, 380), IntSize(40, 40))
        composeRule.setContent { host.Page() }
        composeRule.show(host)
        assertEquals("fits before the resize", 330f, composeRule.popupBody().right)
        resizeHostWindow()
        assertEquals(320 - 16f, composeRule.popupBody().right)
    }

    @Test
    fun reopenDoesNotUseOldAnchor() {
        val maxWidths = mutableListOf<Int>()
        val recorder =
            Modifier.layout { measurable, constraints ->
                maxWidths += constraints.maxWidth
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
        host.anchor = IntRect(IntOffset(300, 380), IntSize(40, 40))
        composeRule.setContent { host.Page(placement = PushlogPlacement.START, bodyModifier = recorder) }
        composeRule.show(host)
        assertEquals("space left of the anchor", setOf(300 - 12 - 16), maxWidths.toSet())
        host.visible = false
        composeRule.waitForIdle()
        maxWidths.clear()
        host.anchor = IntRect(IntOffset(230, 380), IntSize(40, 40))
        composeRule.waitForIdle()
        composeRule.show(host)
        assertEquals(setOf(230 - 12 - 16), maxWidths.toSet())
    }

    @Test
    fun hostProbeForgetsWhenRemoved() {
        val state = PopupLayerState()
        var present by mutableStateOf(true)
        composeRule.setContent { if (present) HostProbe(state) }
        composeRule.waitForIdle()
        assertEquals(IntSize(400, 800), state.hostSize)
        assertNotNull(state.anchor)
        present = false
        composeRule.waitForIdle()
        assertNull(state.anchor)
        resizeHostWindow()
        assertNull("the resize listener is removed", state.hostSize)
    }

    /**
     * 키보드가 창을 통째로 밀면(adjustPan) `onGloballyPositioned`는 오지 않고, `Popup`이 매 프레임 자리를 살피다가 `calculatePosition`을 부른다.
     * 테스트 규칙이 그 반복을 멈추므로 직접 부른다.
     */
    @Test
    fun repositionReadsAnchorAgainAfterWindowPans() {
        val state = PopupLayerState()
        composeRule.setContent { Box(Modifier.offset(180.dp, 380.dp).size(40.dp)) { HostProbe(state) } }
        composeRule.waitForIdle()
        assertEquals("before the pan", IntRect(180, 380, 220, 420), state.anchor)
        composeRule.runOnUiThread {
            composeRule.activity
                .findViewById<View>(android.R.id.content)
                .translationY = -200f
        }
        composeRule.waitForIdle()
        assertEquals("no callback for the pan", IntRect(180, 380, 220, 420), state.anchor)
        val offset = composeRule.runOnUiThread { popupGeometry(state).reposition(IntSize(100, 68)) }
        assertEquals(IntOffset(150, 108), offset)
        assertEquals("flip and arrow read this", IntRect(180, 180, 220, 220), state.anchor)
    }

    @Test
    fun avoidsKeyboard() {
        composeRule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(composeRule.activity.window, false) }
        host.anchor = IntRect(IntOffset(180, 400), IntSize(40, 40))
        composeRule.setContent { host.Page(placement = PushlogPlacement.BOTTOM) }
        composeRule.show(host)
        assertEquals("below the anchor without keyboard", 452f, composeRule.popupBody().top)
        dispatchKeyboard(300)
        assertTrue("${composeRule.popupBody()}", composeRule.popupBody().bottom <= 800 - 300 - 16)
        assertEquals("keeps its height", 60f, composeRule.popupBody().height)
        dispatchKeyboard(0)
        assertEquals("returns when the keyboard hides", 452f, composeRule.popupBody().top)
    }

    @Test
    fun keepsOverriddenDensity() {
        var fontScale = 0f
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                host.Page { fontScale = LocalDensity.current.fontScale }
            }
        }
        composeRule.show(host)
        assertEquals(2f, fontScale)
    }

    @Test
    fun windowIsNotFocusable() {
        composeRule.setContent { host.Page() }
        composeRule.show(host)
        val params = composeRule.popupRoot()?.layoutParams as WindowManager.LayoutParams
        assertNotEquals(0, params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
    }

    // 앵커가 가장자리에 있어 화살표가 창의 가운데가 아니다. 가운데면 기준점이 화살표 끝인지 드러나지 않는다.
    @Test
    fun scalesFromArrowTip() {
        host.anchor = IntRect(16, 380, 40, 420)
        composeRule.setContent { host.Page() }
        composeRule.waitForIdle()
        composeRule.changePaused(host, visible = true, millis = HALFWAY_MILLIS)
        val scale = composeRule.popupBody().width / 100f
        assertTrue("scale $scale", scale > POPUP_HIDDEN_SCALE && scale < 1f)
        val entering = arrowTip()
        composeRule.finishMotion()
        assertEquals("open", 100f, composeRule.popupBody().width)
        val open = arrowTip()
        assertEquals(Offset(36f, 376f), open)
        assertEquals(open.x, entering.x, 1f)
        assertEquals(open.y, entering.y, 1f)
    }

    @Test
    fun exitKeepsScale() {
        composeRule.setContent { host.Page() }
        composeRule.show(host)
        assertEquals("open", 1f, bodyAlpha())
        composeRule.changePaused(host, visible = false, millis = HALFWAY_MILLIS)
        val window = composeRule.popupWindow()
        assertTrue("alpha ${bodyAlpha()}", bodyAlpha() > 0f && bodyAlpha() < 1f)
        // 배율이 1이면 화살표 끝의 줄과 몸통의 첫 줄까지 칠해진다.
        assertTrue("first row", pixels().getPixel(0, 0) ushr 24 > 0)
        assertTrue("last column", pixels().getPixel(window.width - 1, 0) ushr 24 > 0)
    }

    /** 부른 창의 너비를 320으로 줄인다. 앵커의 자리는 그대로다. */
    private fun resizeHostWindow() {
        composeRule.runOnUiThread {
            composeRule.activity.window.decorView
                .layout(0, 0, 320, 800)
        }
        composeRule.waitForIdle()
    }

    private fun dispatchKeyboard(height: Int) =
        composeRule.dispatchInsets(statusBar = 24, navigationBar = 48, ime = height, window = composeRule.activity.window)

    /** [scalesFromArrowTip]의 화살표 끝. 몸통의 왼쪽 위에서 (20, 68) 떨어져 있다. */
    private fun arrowTip(): Offset {
        val body = composeRule.popupBody()
        val scale = body.width / 100f
        return Offset(body.left + 20f * scale, body.top + 68f * scale)
    }

    /** 바뀐 화면을 그리게 한 뒤, [PopupLayerHost.arrows]를 마지막으로 비운 다음부터 그린 방향. */
    private fun drawnArrows(): Set<ArrowDirection> {
        pixels()
        return host.arrows.toSet()
    }

    private fun bodyAlpha(): Float = (pixels().getPixel(50, 30) ushr 24) / 255f

    private fun pixels(): Bitmap = composeRule.popupPixels()

    private companion object {
        const val HALFWAY_MILLIS = 80L
    }
}
