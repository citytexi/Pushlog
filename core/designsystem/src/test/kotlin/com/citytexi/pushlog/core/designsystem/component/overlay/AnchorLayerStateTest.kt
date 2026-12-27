package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnchorLayerStateTest {
    private val state = AnchorLayerState()
    private val anchor = FakeCoordinates()

    @Test
    fun forgetWaitsForNewLayerPosition() {
        positionBothThenForget()
        state.onAnchorPositioned(anchor)
        assertNull(state.anchor)
    }

    @Test
    fun forgetWaitsForNewAnchorPosition() {
        positionBothThenForget()
        state.onLayerPositioned(LAYER)
        assertNull(state.anchor)
    }

    @Test
    fun remeasureFollowsMovedAnchor() {
        positionBoth()
        anchor.onScreen = MOVED
        state.remeasureAnchor()
        assertEquals(IntRect(0, 110, 100, 150), state.anchor)
    }

    @Test
    fun detachedAnchorKeepsLastPlace() {
        positionBoth()
        anchor.onScreen = MOVED
        anchor.isAttached = false
        state.remeasureAnchor()
        assertEquals(PLACE, state.anchor)
    }

    @Test
    fun remeasureAfterForgetDoesNothing() {
        positionBothThenForget()
        state.onLayerPositioned(LAYER)
        state.remeasureAnchor()
        assertNull(state.anchor)
    }

    private fun positionBothThenForget() {
        positionBoth()
        state.forget()
    }

    private fun positionBoth() {
        state.onAnchorPositioned(anchor)
        state.onLayerPositioned(LAYER)
        assertEquals(PLACE, state.anchor)
    }

    /** 화면에서 [onScreen]에 왼쪽 위가 있는 100x40 노드. 화면 좌표 말고는 묻지 않는다. */
    private class FakeCoordinates : LayoutCoordinates {
        var onScreen = Offset(0f, 30f)
        override var isAttached = true
        override val size = IntSize(100, 40)
        override val providedAlignmentLines = emptySet<AlignmentLine>()
        override val parentLayoutCoordinates: LayoutCoordinates? = null
        override val parentCoordinates: LayoutCoordinates? = null

        override fun localToScreen(relativeToLocal: Offset) = relativeToLocal + onScreen

        override fun windowToLocal(relativeToWindow: Offset) = error("not used")

        override fun localToWindow(relativeToLocal: Offset) = error("not used")

        override fun localToRoot(relativeToLocal: Offset) = error("not used")

        override fun localPositionOf(
            sourceCoordinates: LayoutCoordinates,
            relativeToSource: Offset,
        ) = error("not used")

        override fun localBoundingBoxOf(
            sourceCoordinates: LayoutCoordinates,
            clipBounds: Boolean,
        ) = error("not used")

        override fun get(alignmentLine: AlignmentLine) = AlignmentLine.Unspecified
    }

    private companion object {
        val MOVED = Offset(0f, 130f)
        val PLACE = IntRect(0, 10, 100, 50)
        val LAYER = Offset(0f, 20f)
    }
}
