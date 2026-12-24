package com.citytexi.pushlog.core.designsystem.component.notificationbadge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationBadgeTextTest {
    @Test
    fun showsCountUpTo99() {
        assertEquals("1", notificationBadgeText(1))
        assertEquals("99", notificationBadgeText(99))
    }

    @Test
    fun capsFrom100() {
        assertEquals("99+", notificationBadgeText(100))
        assertEquals("99+", notificationBadgeText(Int.MAX_VALUE))
    }

    @Test
    fun hasNoTextForZeroOrNegative() {
        assertNull(notificationBadgeText(0))
        assertNull(notificationBadgeText(-1))
        assertNull(notificationBadgeText(Int.MIN_VALUE))
    }
}
