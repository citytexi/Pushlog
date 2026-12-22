package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.citytexi.pushlog.core.designsystem.theme.PushlogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 너비를 앵커에 맞춘 앵커 레이어. 밀도가 1이라 dp와 px가 같다. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class AnchorLayerWidthTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var triggerWidth by mutableIntStateOf(200)
    private var triggerScale by mutableStateOf(1f)
    private var placement by mutableStateOf(PushlogPlacement.BOTTOM_START)
    private var contentModifier by mutableStateOf<Modifier>(Modifier.size(10.dp))
    private var contentCompositions = 0

    @Test
    fun contentIsAsWideAsAnchor() {
        show()
        assertPane(left = 20, width = 200)
        contentModifier = Modifier.fillMaxWidth().height(10.dp)
        composeRule.waitForIdle()
        assertPane(left = 20, width = 200)
        contentModifier = Modifier.size(300.dp, 10.dp)
        composeRule.waitForIdle()
        assertPane(left = 20, width = 200)
    }

    @Test
    fun boundaryWinsOverAnchorWidth() {
        triggerWidth = 390
        show()
        assertEquals((400 - 16 * 2).dp, pane().width)
    }

    @Test
    fun sidePlacementAlsoMatchesAnchor() {
        placement = PushlogPlacement.END
        triggerWidth = 100
        show()
        assertPane(left = 20 + 100 + 8, width = 100)
    }

    @Test
    fun scaledAnchorCountsAsSeen() {
        triggerScale = 0.5f
        show()
        assertPane(left = 20 + 50, width = 100)
    }

    @Test
    fun mirroredAnchorHasPositiveWidth() {
        triggerScale = -1f
        show()
        assertPane(left = 20, width = 200)
    }

    @OptIn(InternalComposeTracingApi::class)
    @Test
    fun triggerResizeIsFollowedWithoutRecomposition() {
        show()
        val tracer = CountingTracer()
        Composer.setTracer(tracer)
        try {
            // 대조군: 내용을 바꾸면 둘 다 센다. 0이면 아래 단언이 의미 없이 통과한다.
            contentCompositions = 0
            placement = PushlogPlacement.BOTTOM
            contentModifier = Modifier.size(20.dp)
            composeRule.waitForIdle()
            assertTrue("tracer counted ${tracer.compositions}", tracer.compositions > 0)
            assertTrue("content counted $contentCompositions", contentCompositions > 0)
            tracer.compositions = 0
            contentCompositions = 0
            listOf(240, 120, 300).forEach {
                triggerWidth = it
                composeRule.waitForIdle()
                assertPane(left = 20, width = it)
            }
        } finally {
            Composer.setTracer(null)
        }
        assertEquals("designsystem compositions", 0, tracer.compositions)
        assertEquals("content compositions", 0, contentCompositions)
    }

    @Test
    fun visibleFromFirstCompositionStartsAtAnchorWidth() {
        composeRule.mainClock.autoAdvance = false
        show()
        repeat(FRAMES) {
            assertPane(left = 20, width = 200)
            composeRule.mainClock.advanceTimeByFrame()
        }
    }

    /** 레이어를 담은 `Box`는 안의 트리거 크기를 따른다. 크기는 배치에서 읽어 바뀌어도 조합되지 않는다. */
    private fun show() {
        composeRule.setContent {
            PushlogTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier.offset(20.dp, 300.dp).graphicsLayer {
                            scaleX = triggerScale
                            scaleY = triggerScale
                        },
                    ) {
                        Box(
                            Modifier.layout { measurable, _ ->
                                val placeable = measurable.measure(Constraints.fixed(triggerWidth, 40))
                                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                            },
                        )
                        TestAnchorLayer(
                            visible = true,
                            paneTag = PANE,
                            onDismissRequest = {},
                            placement = placement,
                            paneModifier = Modifier,
                            width = AnchorWidth.MatchAnchor,
                        ) {
                            SideEffect { contentCompositions++ }
                            Box(contentModifier)
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun assertPane(
        left: Int,
        width: Int,
    ) {
        val pane = pane()
        assertEquals("$pane", left.dp to width.dp, pane.left to pane.width)
    }

    private fun pane(): DpRect = composeRule.onNodeWithTag(PANE).getUnclippedBoundsInRoot()

    private companion object {
        const val PANE = "pane"
        const val FRAMES = 12
    }
}
