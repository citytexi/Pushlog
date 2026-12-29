package com.citytexi.pushlog.core.designsystem.component.select

import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.citytexi.pushlog.core.designsystem.component.field.PushlogFieldState
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class SelectTriggerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val trigger get() = composeRule.onNodeWithTag(TRIGGER)
    private val surface get() = composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList))

    private var colors = Colors()
    private var lineHeight = 0f
    private var visible by mutableStateOf(false)
    private var clicks = 0
    private val focusRequester = FocusRequester()
    private lateinit var inputModeManager: InputModeManager

    private data class Colors(
        val transparentPressed: Color = Color.Unspecified,
        val disabled: Color = Color.Unspecified,
        val neutral: Color = Color.Unspecified,
        val neutralMuted: Color = Color.Unspecified,
        val placeholder: Color = Color.Unspecified,
        val fgDisabled: Color = Color.Unspecified,
    )

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            inputModeManager = LocalInputModeManager.current
            PushlogTheme(darkTheme = false) {
                val color = PushlogTheme.color
                colors =
                    Colors(
                        color.bg.transparentPressed,
                        color.bg.disabled,
                        color.fg.neutral,
                        color.fg.neutralMuted,
                        color.fg.placeholder,
                        color.fg.disabled,
                    )
                Box(Modifier.background(Color.White)) { content() }
            }
        }
    }

    @Composable
    private fun Trigger(
        text: String? = TEXT,
        placeholder: String? = PLACEHOLDER,
        icon: Painter? = null,
        size: PushlogSelectSize = PushlogSelectSize.LARGE,
        field: PushlogFieldState = PushlogFieldState.None,
        invalid: Boolean = false,
        enabled: Boolean = true,
        readOnly: Boolean = false,
    ) {
        lineHeight =
            with(LocalDensity.current) {
                size
                    .metrics()
                    .textStyle.lineHeight
                    .toPx()
            }
        SelectTrigger(
            name = NAME,
            text = text,
            placeholder = placeholder,
            icon = icon,
            size = size,
            visible = visible,
            field = field,
            invalid = invalid,
            enabled = enabled,
            readOnly = readOnly,
            interactionSource = remember { MutableInteractionSource() },
            onClick = { clicks++ },
            modifier = Modifier.testTag(TRIGGER).width(WIDTH).focusRequester(focusRequester),
        )
    }

    @Test
    fun nameJoinsLabelAndValue() {
        var text by mutableStateOf<String?>(TEXT)
        show { Trigger(text = text) }
        assertEquals(listOf("$NAME, $TEXT"), surfaceName())
        text = null
        composeRule.waitForIdle()
        assertEquals(listOf("$NAME, $PLACEHOLDER"), surfaceName())
    }

    @Test
    fun nameIsLabelOnlyWithoutValueAndPlaceholder() {
        show { Trigger(text = null, placeholder = null) }
        assertEquals(listOf(NAME), surfaceName())
    }

    @Test
    fun fieldDetailsAreSpoken() {
        val field = PushlogFieldState(required = true, description = "사는 곳", errorMessage = "필수 항목")
        show { Trigger(field = field, invalid = true) }
        val config = surface.fetchSemanticsNode().config
        assertEquals("필수, 사는 곳", config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals("필수 항목", config.getOrNull(SemanticsProperties.Error))
    }

    @Test
    fun roleIsDropdownList() {
        var readOnly by mutableStateOf(false)
        show { Trigger(readOnly = readOnly) }
        surface.assertExists()
        readOnly = true
        composeRule.waitForIdle()
        surface.assertExists()
    }

    @Test
    fun tapCallsOnClick() {
        show { Trigger() }
        surface.performTouchInput { click() }
        assertEquals(1, clicks)
    }

    @Test
    fun readOnlyTakesFocusButIgnoresTap() {
        show { Trigger(readOnly = true) }
        surface.performTouchInput { click() }
        assertEquals(0, clicks)
        requestKeyboardFocus()
        assertEquals(true, surface.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
    }

    @Test
    fun disabledTakesNeitherFocusNorTap() {
        show { Trigger(enabled = false) }
        surface.performTouchInput { click() }
        assertEquals(0, clicks)
        requestKeyboardFocus()
        assertNotEquals(true, surface.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
    }

    @Test
    fun nameStaysOnSurfaceNode() {
        show { Trigger(icon = ColorPainter(Color.Red)) }
        composeRule.waitForIdle()
        val info = requireNotNull(info(surface.fetchSemanticsNode().id))
        assertTrue(info.isClickable)
        assertEquals("$NAME, $TEXT", info.contentDescription?.toString())
        assertEquals(0, info.childCount)
        val spoken =
            composeRule
                .onAllNodes(SemanticsMatcher("any") { true }, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .mapNotNull { info(it.id) }
                .flatMap { listOfNotNull(it.text, it.contentDescription) }
                .map { it.toString() }
        assertEquals(listOf("$NAME, $TEXT"), spoken)
    }

    @Test
    fun minHeights() {
        var size by mutableStateOf(PushlogSelectSize.LARGE)
        show { Trigger(size = size) }
        trigger.assertHeightIsEqualTo(52.dp)
        size = PushlogSelectSize.MEDIUM
        composeRule.waitForIdle()
        trigger.assertHeightIsEqualTo(40.dp)
    }

    @Test
    fun longTextAtDoubleFontIsNotClipped() {
        showScaled(fontScale = 2f) { Trigger(text = SQUARE.repeat(200)) }
        val image = capture()
        val glyphs = image.pixelsOf(colors.neutral)
        val top = glyphs.minOf { it.second }
        val bottom = glyphs.maxOf { it.second }
        assertTrue("glyphs $top..$bottom clipped in ${image.height}", top > 0 && bottom < image.height - 1)
        assertTrue("trigger ${image.height} shorter than line $lineHeight", image.height >= lineHeight)
        assertTrue("more than one line: ${bottom - top} > $lineHeight", bottom - top <= lineHeight)
        // 말줄임표는 글자보다 낮다. 글자가 그냥 잘리면 마지막 열도 글자 높이다.
        val right = glyphs.maxOf { it.first }
        val last = glyphs.filter { it.first >= right - 1 }
        val lastHeight = last.maxOf { it.second } - last.minOf { it.second }
        assertTrue("no ellipsis: last column $lastHeight of ${bottom - top}", lastHeight < (bottom - top) / 2)
        assertTrue("text overlaps chevron: $right", right < image.width - (PADDING + ICON + GAP).px() + 1)
    }

    @Test
    fun heightGrowsWhenTextIsTallerThanMinimum() {
        showScaled(fontScale = 3f) { Trigger() }
        val height = trigger.fetchSemanticsNode().size.height
        assertTrue("height $height line $lineHeight", lineHeight > 52.dp.px() && height >= lineHeight.toInt())
    }

    @Test
    fun iconTakesPlaceOnlyWhenGiven() {
        var icon by mutableStateOf<Painter?>(null)
        show { Trigger(text = SQUARE, icon = icon) }
        val without = capture().pixelsOf(colors.neutral).minOf { it.first }
        icon = ColorPainter(Color.Red)
        composeRule.waitForIdle()
        val with = capture().pixelsOf(colors.neutral).minOf { it.first }
        assertEquals((ICON + GAP).px(), (with - without).toFloat(), 1f)
    }

    @Test
    fun contentColorsFollowState() {
        var text by mutableStateOf<String?>(null)
        var enabled by mutableStateOf(true)
        var readOnly by mutableStateOf(false)
        val icon = ColorPainter(Color.Red)
        show { Trigger(text = text, placeholder = SQUARE, icon = icon, enabled = enabled, readOnly = readOnly) }

        listOf(false, true).forEach {
            readOnly = it
            text = null
            assertContentColors("placeholder, readOnly=$it", colors.placeholder, colors.neutralMuted)
            text = SQUARE
            assertContentColors("value, readOnly=$it", colors.neutral, colors.neutralMuted)
        }
        enabled = false
        listOf(null, SQUARE).forEach {
            text = it
            assertContentColors("disabled, text=$it", colors.fgDisabled, colors.fgDisabled)
        }
    }

    @Test
    fun chevronIsAtStartEdgeInRtl() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PushlogTheme(darkTheme = false) {
                    colors = Colors(neutral = PushlogTheme.color.fg.neutral, neutralMuted = PushlogTheme.color.fg.neutralMuted)
                    Box(Modifier.background(Color.White)) { Trigger(text = SQUARE) }
                }
            }
        }
        val image = capture()
        val chevronEnd = (PADDING + ICON).px()
        val chevron = image.pixelsOf(colors.neutralMuted).filter { it.first <= chevronEnd }
        assertTrue("no chevron at the left", chevron.isNotEmpty())
        val textLeft = image.pixelsOf(colors.neutral).minOf { it.first }
        assertTrue("text $textLeft is not right of the chevron", textLeft > chevronEnd)
    }

    @Test
    fun chevronStartsUpWhenVisible() {
        visible = true
        composeRule.mainClock.autoAdvance = false
        show { Trigger() }
        composeRule.mainClock.advanceTimeBy(FRAME_MILLIS)
        assertTrue("chevron does not point up", chevronPointsUp())
    }

    @Test
    fun hoverShowsPressedBackground() {
        show { Trigger() }
        assertEquals(Color.White.toArgb(), capture().blankSpot().toArgb())
        hover()
        assertEquals(colors.transparentPressed.compositeOver(Color.White).toArgb(), capture().blankSpot().toArgb())
    }

    @Test
    fun hoverKeepsBackgroundWhenDisabled() = assertHoverKeeps({ colors.disabled }) { Trigger(enabled = false) }

    @Test
    fun hoverKeepsBackgroundWhenReadOnly() = assertHoverKeeps({ colors.disabled }) { Trigger(readOnly = true) }

    @Test
    fun hoverKeepsBackgroundWhenVisible() {
        visible = true
        assertHoverKeeps({ Color.White }) { Trigger() }
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun chevronRotationDoesNotRecompose() {
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            show { Trigger() }
            composeRule.waitForIdle()
            assertTrue("chevron does not point down", !chevronPointsUp())
            composeRule.mainClock.autoAdvance = false
            tracer.counts.clear()
            composeRule.runOnUiThread {
                visible = true
                Snapshot.sendApplyNotifications()
            }
            composeRule.mainClock.advanceTimeBy(800)
            assertTrue("trigger did not recompose", tracer.counts.isNotEmpty())
            assertEquals(emptyMap<String, Int>(), tracer.counts.filterValues { it > 1 })
            assertTrue("chevron does not point up", chevronPointsUp())
        } finally {
            Composer.setTracer(null)
        }
    }

    /** SelectTrigger.kt의 조합 블록이 몇 번 실행됐는지 센다. */
    @OptIn(InternalComposeTracingApi::class)
    private class CountingTracer : CompositionTracer {
        val counts = mutableMapOf<String, Int>()

        override fun traceEventStart(
            key: Int,
            dirty1: Int,
            dirty2: Int,
            info: String,
        ) {
            if ("(SelectTrigger.kt:" in info) counts.merge(info, 1, Int::plus)
        }

        override fun traceEventEnd() = Unit

        override fun isTraceInProgress(): Boolean = true
    }

    private fun showScaled(
        fontScale: Float,
        content: @Composable () -> Unit,
    ) {
        show {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale), content = content)
        }
    }

    private fun assertHoverKeeps(
        expected: () -> Color,
        content: @Composable () -> Unit,
    ) {
        show(content)
        val before = capture().blankSpot()
        assertEquals(expected().compositeOver(Color.White).toArgb(), before.toArgb())
        hover()
        assertEquals(before.toArgb(), capture().blankSpot().toArgb())
    }

    private fun hover() {
        trigger.performMouseInput { moveTo(center) }
        composeRule.waitForIdle()
    }

    private fun requestKeyboardFocus() {
        composeRule.runOnIdle {
            inputModeManager.requestInputMode(InputMode.Keyboard)
            focusRequester.requestFocus()
        }
        composeRule.waitForIdle()
    }

    private fun surfaceName(): List<String>? = surface.fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)

    private fun composeView(): View {
        var view: View = composeRule.activity.findViewById<ViewGroup>(android.R.id.content)
        while (view is ViewGroup && view.javaClass.simpleName != "AndroidComposeView") view = view.getChildAt(0)
        return view
    }

    private fun info(id: Int): AccessibilityNodeInfo? = composeView().accessibilityNodeProvider.createAccessibilityNodeInfo(id)

    private fun capture(): PixelMap = trigger.captureToImage().toPixelMap()

    private fun Dp.px(): Float = with(composeRule.density) { toPx() }

    // 왼쪽 여백(x4) 가운데. 테두리와 내용이 닿지 않는 표면 빈 곳이다.
    private fun PixelMap.blankSpot(): Color = this[8.dp.px().toInt(), height / 2]

    private fun PixelMap.pixelsOf(color: Color): List<Pair<Int, Int>> =
        (0 until width).flatMap { x -> (0 until height).filter { y -> this[x, y].near(color.compositeOver(Color.White)) }.map { x to it } }

    private fun assertContentColors(
        state: String,
        text: Color,
        icons: Color,
    ) {
        composeRule.waitForIdle()
        val image = capture()
        val iconStart = PADDING.px().toInt()
        val iconEnd = iconStart + ICON.px().toInt()
        val textStart = iconEnd + GAP.px().toInt()
        assertEquals("$state: icon", icons, image.contentColor(iconStart until iconEnd))
        assertEquals("$state: text", text, image.contentColor(textStart until image.width - textStart))
        assertEquals("$state: chevron", icons, image.contentColor(image.width - iconEnd until image.width - iconStart))
    }

    /** [columns]에서 가장 넓게 칠해진 글자색. 글자의 가장자리에는 다른 색과 비슷한 중간색이 섞여 있다. 위아래 테두리는 빼고 센다. */
    private fun PixelMap.contentColor(columns: IntRange): Color {
        val rows = height / 4 until height * 3 / 4
        val counts =
            listOf(colors.neutral, colors.neutralMuted, colors.placeholder, colors.fgDisabled)
                .associateWith { color -> pixelsOf(color).count { it.first in columns && it.second in rows } }
        val (color, count) = counts.maxBy { it.value }
        assertTrue("no pixel has an expected content color", count > 0)
        return color
    }

    /** 오른쪽 끝의 화살표가 위를 향하는지 본다. 꺾쇠는 두 팔이 벌어진 쪽의 가로 폭이 꼭짓점 쪽보다 넓다. */
    private fun chevronPointsUp(): Boolean {
        val image = capture()
        val chevron = image.pixelsOf(colors.neutralMuted).filter { it.first >= image.width - (PADDING + ICON).px() }
        val middle = (chevron.minOf { it.second } + chevron.maxOf { it.second }) / 2f
        val (upper, lower) = chevron.partition { it.second < middle }
        return lower.width() > upper.width()
    }

    private fun List<Pair<Int, Int>>.width(): Int = maxOf { it.first } - minOf { it.first }

    private fun Color.near(other: Color): Boolean =
        listOf(Color::red, Color::green, Color::blue).all { abs(it(this) - it(other)) <= CHANNEL_TOLERANCE }

    private companion object {
        const val TRIGGER = "trigger"
        const val NAME = "지역"
        const val TEXT = "강남구"
        const val PLACEHOLDER = "선택하세요"
        const val SQUARE = "■■■"
        const val FRAME_MILLIS = 16L
        const val CHANNEL_TOLERANCE = 2f / 255f
        val WIDTH = 280.dp
        val PADDING = 16.dp
        val ICON = 20.dp
        val GAP = 10.dp
    }
}
