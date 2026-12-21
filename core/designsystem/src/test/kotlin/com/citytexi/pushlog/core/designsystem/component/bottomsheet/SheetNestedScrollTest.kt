package com.citytexi.pushlog.core.designsystem.component.bottomsheet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollSource.Companion.SideEffect
import androidx.compose.ui.input.nestedscroll.NestedScrollSource.Companion.UserInput
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SheetNestedScrollTest {
    private val drag = SheetDragState().apply { onMeasured(height = 1000f, visibleHeight = 1000f) }
    private val settled = mutableListOf<Float>()
    private var enabled = true
    private val connection = SheetNestedScroll(drag, enabled = { enabled }, settle = { settled += it })

    @Test
    fun downwardLeftoverMovesSheet() {
        assertEquals(Offset(0f, 30f), post(consumed = 0f, available = 30f))
        assertEquals(30f, drag.offset)
    }

    @Test
    fun upwardDragRaisesSheetBeforeBody() {
        drag.dragBy(30f)

        assertEquals(Offset(0f, -20f), pre(-20f))
        assertEquals("only what the sheet used", Offset(0f, -10f), pre(-50f))
        assertEquals(0f, drag.offset)
        assertEquals(Offset.Zero, pre(-50f))
    }

    @Test
    fun downwardDragGoesToBodyFirst() {
        drag.dragBy(30f)

        assertEquals(Offset.Zero, pre(20f))
        assertEquals(30f, drag.offset)
    }

    @Test
    fun upwardLeftoverDoesNotMoveSheet() {
        drag.dragBy(30f)

        assertEquals(Offset.Zero, post(consumed = 0f, available = -20f))
        assertEquals(30f, drag.offset)
    }

    @Test
    fun gestureThatScrolledBodyNeverMovesSheet() =
        runTest {
            assertEquals("same event reaches the top", Offset.Zero, post(consumed = 10f, available = 20f))
            assertEquals(Offset.Zero, post(consumed = 0f, available = 20f))
            assertEquals(0f, drag.offset)

            assertEquals("sheet at rest leaves the fling", Velocity.Zero, connection.onPreFling(Velocity(0f, 900f)))
            assertEquals(emptyList<Float>(), settled)

            assertEquals(Offset(0f, 20f), post(consumed = 0f, available = 20f))
        }

    @Test
    fun flingNeitherMovesSheetNorBlocksNextGesture() {
        assertEquals(Offset.Zero, post(consumed = 10f, available = 20f, source = SideEffect))
        assertEquals(0f, drag.offset)
        assertEquals(Offset(0f, 20f), post(consumed = 0f, available = 20f))

        assertEquals(Offset.Zero, pre(-10f, source = SideEffect))
        assertEquals(20f, drag.offset)
    }

    @Test
    fun releaseOfMovedSheetSettlesAndTakesWholeVelocity() =
        runTest {
            drag.dragBy(30f)

            assertEquals(Velocity(5f, 900f), connection.onPreFling(Velocity(5f, 900f)))
            assertEquals(listOf(900f), settled)
        }

    @Test
    fun disabledConnectionLeavesSheetAlone() {
        enabled = false
        assertEquals(Offset.Zero, post(consumed = 0f, available = 30f))
        assertEquals(0f, drag.offset)

        drag.dragBy(30f)
        assertEquals(Offset.Zero, pre(-20f))
        assertEquals(30f, drag.offset)
    }

    // 끄는 도중 꺼져도 시트가 중간에 멈춰 있으면 안 된다.
    @Test
    fun sheetMovedBeforeDisablingStillSettles() =
        runTest {
            post(consumed = 0f, available = 30f)
            enabled = false

            connection.onPreFling(Velocity.Zero)

            assertEquals(listOf(0f), settled)
        }

    private fun pre(
        y: Float,
        source: NestedScrollSource = UserInput,
    ) = connection.onPreScroll(Offset(0f, y), source)

    private fun post(
        consumed: Float,
        available: Float,
        source: NestedScrollSource = UserInput,
    ) = connection.onPostScroll(Offset(0f, consumed), Offset(0f, available), source)
}
