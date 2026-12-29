package com.citytexi.pushlog.core.designsystem.component.pressable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PushlogMouseMoveAreaTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val moves = mutableListOf<Offset>()
    private var childEvents = 0
    private var enters = 0
    private var childConsumes = false
    private var areaTop by mutableIntStateOf(0)
    private var areaScale by mutableFloatStateOf(1f)

    @Test
    fun firstPositionIsOnlyRemembered() {
        setArea()
        area().performMouseInput { moveTo(FIRST) }
        assertTrue("mouse reached the area", childEvents > 0)
        assertEquals(emptyList<Offset>(), moves)

        area().performMouseInput { moveTo(SECOND) }
        assertEquals(listOf(SECOND), moves)
    }

    @Test
    fun samePositionIsIgnored() {
        setArea()
        area().performMouseInput {
            moveTo(FIRST)
            moveTo(SECOND)
        }
        reenterAt(SECOND)
        assertEquals(listOf(SECOND), moves)
    }

    @Test
    fun touchIsIgnored() {
        setArea()
        area().performTouchInput {
            down(FIRST)
            moveTo(SECOND)
            moveTo(THIRD)
            up()
        }
        assertTrue("touch reached the area", childEvents > 0)
        assertEquals(emptyList<Offset>(), moves)
    }

    @Test
    fun consumedMoveIsOnlyRemembered() {
        setArea()
        area().performMouseInput { moveTo(FIRST) }
        childConsumes = true
        area().performMouseInput { moveTo(SECOND) }
        assertEquals(emptyList<Offset>(), moves)

        childConsumes = false
        reenterAt(SECOND)
        assertEquals("consumed position is remembered", emptyList<Offset>(), moves)
        area().performMouseInput { moveTo(THIRD) }
        assertEquals(listOf(THIRD), moves)
    }

    @Test
    fun movingAreaUnderStillMouseIsIgnored() {
        setArea()
        area().performMouseInput {
            moveTo(FIRST)
            moveTo(SECOND)
        }
        val before = childEvents
        // 배율과 자리가 함께 바뀌어도 마우스는 멈춰 있다. Compose가 배치 뒤에 이벤트를 다시 보낸다.
        areaScale = 0.937f
        areaTop = 10
        composeRule.waitForIdle()
        assertTrue("event was sent again", childEvents > before)
        assertEquals(listOf(SECOND), moves)

        area().performMouseInput { moveTo(THIRD) }
        assertEquals("real move", 2, moves.size)
    }

    private fun area() = composeRule.onNodeWithTag(TAG)

    /** 같은 자리의 이동은 Compose가 전달하지 않아, 나갔다가 같은 자리로 다시 들어온 이벤트를 보낸다. */
    private fun reenterAt(position: Offset) {
        val before = enters
        area().performMouseInput {
            exit(position)
            enter(position)
        }
        assertEquals("enter reached the area", before + 1, enters)
    }

    private fun setArea() {
        composeRule.setContent {
            Box(
                Modifier
                    .offset { IntOffset(0, areaTop) }
                    .graphicsLayer {
                        scaleX = areaScale
                        scaleY = areaScale
                    }.size(200.dp)
                    .testTag(TAG)
                    .pushlogMouseMoveArea { moves += it },
            ) {
                Box(
                    Modifier.fillMaxSize().pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                childEvents++
                                if (event.type == PointerEventType.Enter) enters++
                                if (childConsumes) event.changes.forEach { it.consume() }
                            }
                        }
                    },
                )
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val TAG = "area"
        val FIRST = Offset(20f, 20f)
        val SECOND = Offset(40f, 60f)
        val THIRD = Offset(50f, 90f)
    }
}
