package com.citytexi.pushlog.core.designsystem.component.slider

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SliderGeometryTest {
    @Test
    fun fractionClamps() {
        assertEquals(0.25f, sliderFraction(25f, 0f..100f), 1e-4f)
        assertEquals(0f, sliderFraction(-5f, 0f..100f), 0f)
        assertEquals(1f, sliderFraction(150f, 0f..100f), 0f)
    }

    @Test
    fun centerStaysInsideTrack() {
        assertEquals(10f, sliderCenterX(0f, 200f, 20f, false), 0f)
        assertEquals(190f, sliderCenterX(1f, 200f, 20f, false), 0f)
    }

    @Test
    fun rtlMirrors() {
        assertEquals(190f, sliderCenterX(0f, 200f, 20f, true), 0f)
        assertEquals(10f, sliderCenterX(1f, 200f, 20f, true), 0f)
    }

    @Test
    fun valueAtInvertsCenter() {
        assertEquals(0.5f, sliderValueAt(100f, 200f, 20f, 0f..1f, false), 1e-4f)
        assertEquals(0f, sliderValueAt(195f, 200f, 20f, 0f..1f, true), 1e-4f)
    }

    @Test
    fun valueAtRoundTripsWithRange() {
        val x = sliderCenterX(sliderFraction(30f, 10f..60f), 300f, 20f, false)
        assertEquals(30f, sliderValueAt(x, 300f, 20f, 10f..60f, false), 1e-3f)
        assertEquals(60f, sliderValueAt(-50f, 300f, 20f, 10f..60f, true), 0f)
    }

    @Test
    fun valueAtWithTrackNoWiderThanThumbIsStart() {
        assertEquals(10f, sliderValueAt(5f, 20f, 20f, 10f..60f, false), 0f)
    }

    @Test
    fun nearestThumbTieGoesFirst() {
        assertEquals(0, nearestThumb(listOf(50f, 150f), 100f))
        assertEquals(1, nearestThumb(listOf(50f, 150f), 101f))
    }

    @Test
    fun thumbHitUsesHalfHit() {
        assertTrue(thumbHit(50f, 70f, 24f))
        assertTrue(thumbHit(50f, 26f, 24f))
        assertFalse(thumbHit(50f, 80f, 24f))
    }
}
