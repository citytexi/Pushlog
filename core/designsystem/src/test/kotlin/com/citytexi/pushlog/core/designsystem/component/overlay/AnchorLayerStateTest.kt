package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnchorLayerStateTest {
    private val state = AnchorLayerState()

    @Test
    fun forgetWaitsForNewLayerPosition() {
        positionBothThenForget()
        state.onAnchorPositioned(ANCHOR)
        assertNull(state.anchor)
    }

    @Test
    fun forgetWaitsForNewAnchorPosition() {
        positionBothThenForget()
        state.onLayerPositioned(LAYER)
        assertNull(state.anchor)
    }

    private fun positionBothThenForget() {
        state.onAnchorPositioned(ANCHOR)
        state.onLayerPositioned(LAYER)
        assertEquals(IntRect(0, 10, 100, 50), state.anchor)
        state.forget()
    }

    private companion object {
        val ANCHOR = Rect(0f, 30f, 100f, 70f)
        val LAYER = Offset(0f, 20f)
    }
}
