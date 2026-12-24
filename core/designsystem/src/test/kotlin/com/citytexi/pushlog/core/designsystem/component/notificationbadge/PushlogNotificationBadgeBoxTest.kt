package com.citytexi.pushlog.core.designsystem.component.notificationbadge

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.citytexi.pushlog.core.designsystem.component.notificationbadge.PushlogNotificationBadgeAttach.ICON
import com.citytexi.pushlog.core.designsystem.component.notificationbadge.PushlogNotificationBadgeAttach.TEXT
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val DENSITY = 2f
private const val BADGE_TAG = "badge"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PushlogNotificationBadgeBoxTest {
    @get:Rule
    val composeRule = createComposeRule()

    /** 루트 기준 자리(px). */
    private val anchors = mutableMapOf<String, Rect>()
    private val badges = mutableMapOf<String, Rect>()

    @Test
    fun placesByAttachAndKind() {
        setThemedContent {
            Attached("icon count", ICON) { PushlogNotificationBadge(count = 3, it) }
            Attached("icon dot", ICON) { PushlogNotificationBadge(it) }
            Attached("text count", TEXT) { PushlogNotificationBadge(count = 3, it) }
            Attached("text dot", TEXT) { PushlogNotificationBadge(it) }
        }
        composeRule.waitForIdle()
        assertBadgeAt("icon count", x = 16f, y = -4f)
        assertBadgeAt("icon dot", x = 17f, y = 1f)
        assertBadgeAt("text count", x = 26f, y = 0f)
        assertBadgeAt("text dot", x = 26f, y = 0f)
    }

    @Test
    fun mirrorsInRtl() {
        setThemedContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Attached("icon", ICON) { PushlogNotificationBadge(count = 3, it) }
                Attached("text", TEXT) { PushlogNotificationBadge(count = 3, it) }
            }
        }
        composeRule.waitForIdle()
        assertEquals(8f * DENSITY, badges.getValue("icon").right - anchors.getValue("icon").left, 1f)
        assertEquals(-2f * DENSITY, badges.getValue("text").right - anchors.getValue("text").left, 1f)
    }

    @Test
    fun wrappedDotKeepsDotPosition() {
        setThemedContent {
            Attached("wrapped", ICON) { AnimatedVisibility(visible = true) { PushlogNotificationBadge(it) } }
        }
        composeRule.waitForIdle()
        assertBadgeAt("wrapped", x = 17f, y = 1f)
    }

    @Test
    fun reportsAnchorSizeOnly() {
        val sizes = mutableMapOf<String, IntSize>()
        setThemedContent {
            PushlogNotificationBadgeBox(
                badge = { PushlogNotificationBadge(count = 100) },
                modifier = Modifier.onSizeChanged { sizes["overflow"] = it },
            ) { Box(Modifier.size(24.dp)) }
            PushlogNotificationBadgeBox(badge = {}, modifier = Modifier.onSizeChanged { sizes["empty"] = it }) {
                Box(Modifier.size(24.dp))
            }
        }
        composeRule.waitForIdle()
        val anchorSize = IntSize((24 * DENSITY).toInt(), (24 * DENSITY).toInt())
        assertEquals(mapOf("overflow" to anchorSize, "empty" to anchorSize), sizes)
    }

    @Test
    fun badgeIsNotLimitedByAnchorWidth() {
        var standalone = IntSize.Zero
        setThemedContent {
            Attached("narrow", ICON, anchorSize = 8.dp) { PushlogNotificationBadge(count = 100, it) }
            PushlogNotificationBadge(count = 100, Modifier.onSizeChanged { standalone = it })
        }
        composeRule.waitForIdle()
        assertTrue(standalone.width > 0)
        assertEquals(standalone.width.toFloat(), badges.getValue("narrow").width, 0f)
    }

    @Test
    fun countThroughZeroKeepsAnchor() {
        var count by mutableIntStateOf(3)
        val remembered = mutableSetOf<Any>()
        setThemedContent {
            PushlogNotificationBadgeBox(
                badge = { PushlogNotificationBadge(count = count, Modifier.testTag(BADGE_TAG).record(badges, "count")) },
            ) {
                remembered += remember { Any() }
                Box(Modifier.size(24.dp).record(anchors, "count"))
            }
        }
        composeRule.waitForIdle()
        assertBadgeAt("count", x = 16f, y = -4f)

        count = 0
        composeRule.onNodeWithTag(BADGE_TAG).assertDoesNotExist()
        badges.clear()

        count = 3
        composeRule.onNodeWithTag(BADGE_TAG).assertExists()
        assertBadgeAt("count", x = 16f, y = -4f)
        assertEquals(1, remembered.size)
    }

    @Test
    fun switchingKindMovesBadge() {
        var showCount by mutableStateOf(true)
        setThemedContent {
            Attached("switch", ICON) { if (showCount) PushlogNotificationBadge(count = 3, it) else PushlogNotificationBadge(it) }
        }
        composeRule.waitForIdle()
        assertBadgeAt("switch", x = 16f, y = -4f)
        showCount = false
        composeRule.waitForIdle()
        assertBadgeAt("switch", x = 17f, y = 1f)
        showCount = true
        composeRule.waitForIdle()
        assertBadgeAt("switch", x = 16f, y = -4f)
    }

    @Test
    fun switchingKindInsideWrapperMovesBadge() {
        var showCount by mutableStateOf(false)
        val badge: @Composable (Modifier) -> Unit = {
            if (showCount) PushlogNotificationBadge(count = 3, it) else PushlogNotificationBadge(it)
        }
        setThemedContent {
            Attached("box", ICON) { Box { badge(it) } }
            Attached("animated", ICON) { AnimatedVisibility(visible = true) { badge(it) } }
        }
        listOf(false, true, false).forEach {
            showCount = it
            composeRule.waitForIdle()
            listOf("box", "animated").forEach { id ->
                if (it) assertBadgeAt(id, x = 16f, y = -4f) else assertBadgeAt(id, x = 17f, y = 1f)
            }
        }
    }

    @Test
    fun appearingWithDefaultTransitionKeepsPosition() {
        var visible by mutableStateOf(false)
        setThemedContent {
            Attached("count", ICON) { AnimatedVisibility(visible) { PushlogNotificationBadge(count = 3, it) } }
            Attached("dot", ICON) { AnimatedVisibility(visible) { PushlogNotificationBadge(it) } }
        }
        repeat(2) {
            visible = true
            composeRule.waitForIdle()
            assertBadgeAt("count", x = 16f, y = -4f)
            assertBadgeAt("dot", x = 17f, y = 1f)
            visible = false
            composeRule.waitForIdle()
            badges.clear()
        }
    }

    @Test
    fun fadingBetweenKindsMovesBadge() {
        var showCount by mutableStateOf(false)
        setThemedContent {
            PushlogNotificationBadgeBox(
                badge = {
                    AnimatedVisibility(visible = !showCount, enter = fadeIn(), exit = fadeOut()) {
                        PushlogNotificationBadge(Modifier.record(badges, "dot"))
                    }
                    AnimatedVisibility(visible = showCount, enter = fadeIn(), exit = fadeOut()) {
                        PushlogNotificationBadge(count = 3, Modifier.record(badges, "count"))
                    }
                },
            ) { Box(Modifier.size(24.dp).record(anchors, "dot").record(anchors, "count")) }
        }
        composeRule.waitForIdle()
        assertBadgeAt("dot", x = 17f, y = 1f)
        listOf(true, false).forEach {
            badges.clear()
            showCount = it
            composeRule.waitForIdle()
            if (it) assertBadgeAt("count", x = 16f, y = -4f) else assertBadgeAt("dot", x = 17f, y = 1f)
        }
    }

    @Test
    fun sizeFollowsContent() {
        val sizes = mutableMapOf<String, IntSize>()
        setThemedContent {
            PushlogNotificationBadgeBox(
                badge = { PushlogNotificationBadge(count = 3) },
                modifier = Modifier.sizeIn(minWidth = 10.dp, minHeight = 12.dp).onSizeChanged { sizes["empty"] = it },
            ) {}
            PushlogNotificationBadgeBox(
                badge = { PushlogNotificationBadge(count = 3) },
                modifier = Modifier.onSizeChanged { sizes["two"] = it },
            ) {
                Box(Modifier.size(width = 24.dp, height = 8.dp))
                Box(Modifier.size(width = 8.dp, height = 30.dp))
            }
        }
        composeRule.waitForIdle()
        assertEquals(mapOf("empty" to IntSize(20, 24), "two" to IntSize(48, 60)), sizes)
    }

    @Test
    fun textAnchorFollowsFontScale() {
        setThemedContent {
            listOf(1f, 2f).forEach { scale ->
                CompositionLocalProvider(LocalDensity provides Density(DENSITY, scale)) {
                    PushlogNotificationBadgeBox(
                        badge = { PushlogNotificationBadge(count = 3, Modifier.record(badges, "$scale")) },
                        attach = TEXT,
                    ) { Text("알림", Modifier.record(anchors, "$scale"), style = PushlogTheme.typography.t5Bold) }
                }
            }
        }
        composeRule.waitForIdle()
        assertTrue(anchors.getValue("2.0").width > anchors.getValue("1.0").width)
        listOf("1.0", "2.0").forEach {
            assertEquals(2f * DENSITY, badges.getValue(it).left - anchors.getValue(it).right, 1f)
        }
    }

    @Test
    fun baselineUnchangedByBadge() {
        val rows = mutableMapOf<String, Rect>()
        val neighbors = mutableMapOf<String, Rect>()
        val baselines = mutableMapOf<String, Int>()
        val anchorKinds: Map<String, @Composable (Modifier) -> Unit> =
            mapOf(
                "text" to { Text("알림", it, style = PushlogTheme.typography.t5Bold) },
                "box" to { Box(it.size(24.dp)) },
            )
        val badgeKinds: Map<String, @Composable () -> Unit> =
            mapOf(
                "none" to {},
                "count" to { PushlogNotificationBadge(count = 3) },
                "dot" to { PushlogNotificationBadge() },
            )
        setThemedContent {
            // 세로로 쌓으면 화면 높이를 넘은 줄이 눌려 기준선이 달라지므로 겹쳐 놓는다.
            Box {
                anchorKinds.forEach { (anchorKind, anchor) ->
                    badgeKinds.forEach { (badgeKind, badge) ->
                        val id = "$anchorKind $badgeKind"
                        Row(Modifier.recordBaseline(baselines, "row $id").record(rows, id)) {
                            Text("이웃", Modifier.alignByBaseline().record(neighbors, id), style = PushlogTheme.typography.t10Bold)
                            PushlogNotificationBadgeBox(
                                badge = badge,
                                modifier = Modifier.alignByBaseline().recordBaseline(baselines, "box $id"),
                            ) { anchor(Modifier.record(anchors, id)) }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        anchorKinds.keys.forEach { kind ->
            val expected = "$kind none"
            listOf("$kind count", "$kind dot").forEach { id ->
                assertEquals(id, neighbors.topIn(rows, expected), neighbors.topIn(rows, id), 0f)
                assertEquals(id, anchors.topIn(rows, expected), anchors.topIn(rows, id), 0f)
                assertEquals(id, baselines.getValue("row $expected"), baselines.getValue("row $id"))
                assertEquals(id, baselines.getValue("box $expected"), baselines.getValue("box $id"))
            }
        }
    }

    @Test
    fun keepsAnchorSemantics() {
        setThemedContent {
            PushlogNotificationBadgeBox(badge = { PushlogNotificationBadge(count = 3) }) {
                Box(Modifier.size(24.dp).semantics { contentDescription = "알림함, 새 알림 3개" })
            }
        }
        composeRule.onNodeWithContentDescription("알림함, 새 알림 3개").assertExists()
    }

    @Composable
    private fun Attached(
        id: String,
        attach: PushlogNotificationBadgeAttach,
        anchorSize: Dp = 24.dp,
        badge: @Composable (Modifier) -> Unit,
    ) {
        PushlogNotificationBadgeBox(badge = { badge(Modifier.record(badges, id)) }, attach = attach) {
            Box(Modifier.size(anchorSize).record(anchors, id))
        }
    }

    private fun assertBadgeAt(
        id: String,
        x: Float,
        y: Float,
    ) {
        val anchor = anchors.getValue(id)
        val badge = badges.getValue(id)
        assertEquals("$id x", x * DENSITY, badge.left - anchor.left, 1f)
        assertEquals("$id y", y * DENSITY, badge.top - anchor.top, 1f)
    }

    private fun Map<String, Rect>.topIn(
        rows: Map<String, Rect>,
        id: String,
    ): Float = getValue(id).top - rows.getValue(id).top

    // boundsInRoot는 조상이 자른 만큼 줄어들므로 위치와 크기로 만든다.
    private fun Modifier.record(
        target: MutableMap<String, Rect>,
        id: String,
    ): Modifier = onGloballyPositioned { target[id] = Rect(it.positionInRoot(), it.size.toSize()) }

    private fun Modifier.recordBaseline(
        target: MutableMap<String, Int>,
        id: String,
    ): Modifier =
        layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            target[id] = placeable[FirstBaseline]
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }

    private fun setThemedContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(DENSITY, fontScale = 1f)) {
                PushlogTheme(darkTheme = false) { Column(Modifier.padding(40.dp)) { content() } }
            }
        }
    }
}
