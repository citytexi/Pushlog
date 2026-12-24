package com.citytexi.pushlog.core.designsystem.component.overlay

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PopupGeometryTest {
    private val state = PopupLayerState()
    private val geometry =
        PopupGeometry(
            state = state,
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            safeArea = WindowInsets(0, 0, 0, 0),
            safeAreaWithoutKeyboard = WindowInsets(0, 0, 0, 0),
            placement = PushlogPlacement.TOP,
            arrow = ArrowMetrics(width = 12.dp, height = 8.dp, cornerPadding = 14.dp, gutter = 4.dp),
            overflowPadding = 16.dp,
            maxWidth = 280.dp,
            minWidthWhenCramped = 140.dp,
        )

    @Test
    fun unknownAnchorOrWindowStaysAtOrigin() {
        assertUnknown("nothing known")
        state.anchor = ANCHOR
        assertUnknown("window unknown")
        state.onHostResized(IntSize.Zero)
        assertUnknown("window not laid out yet")
        state.onHostResized(WINDOW)
        assertEquals(IntOffset(150, 308), offset(CONTENT))
        state.forget()
        assertUnknown("forgotten")
    }

    @Test
    fun emptyContentStaysAtOrigin() {
        state.anchor = ANCHOR
        state.onHostResized(WINDOW)
        assertEquals(IntOffset.Zero, offset(IntSize.Zero))
    }

    private fun assertUnknown(phase: String) {
        assertEquals(phase, IntOffset.Zero, offset(CONTENT))
        assertNull(phase, geometry.bodyConstraints(Constraints()))
    }

    private fun offset(content: IntSize): IntOffset = geometry.calculatePosition(ANCHOR, WINDOW, LayoutDirection.Ltr, content)

    private companion object {
        val ANCHOR = IntRect(180, 380, 220, 420)
        val WINDOW = IntSize(400, 800)
        val CONTENT = IntSize(100, 68)
    }
}
