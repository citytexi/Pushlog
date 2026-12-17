package com.citytexi.pushlog.core.designsystem.component.timepicker

import com.citytexi.pushlog.core.designsystem.component.timepicker.PushlogMinuteStep.FIFTEEN
import com.citytexi.pushlog.core.designsystem.component.timepicker.PushlogMinuteStep.FIVE
import com.citytexi.pushlog.core.designsystem.component.timepicker.PushlogMinuteStep.TEN
import com.citytexi.pushlog.core.designsystem.component.timepicker.PushlogMinuteStep.THIRTY
import com.citytexi.pushlog.core.designsystem.component.timepicker.TimePeriod.PM
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class TimePickerRulesTest {
    @Test
    fun normalizeRoundsOverWholeDay() {
        assertEquals(LocalTime.of(9, 15), normalizeTime(LocalTime.of(9, 13), FIVE))
        assertEquals(LocalTime.of(0, 0), normalizeTime(LocalTime.of(23, 59), FIVE))
        assertEquals(LocalTime.of(10, 10), normalizeTime(LocalTime.of(10, 5), TEN))
        assertEquals(LocalTime.of(11, 0), normalizeTime(LocalTime.of(10, 45), THIRTY))
        assertEquals(LocalTime.of(9, 15), normalizeTime(LocalTime.of(9, 15, 42), FIVE))
    }

    @Test
    fun twelveHourDisplay() {
        assertEquals(12, displayHour(LocalTime.MIDNIGHT))
        assertEquals(12, displayHour(LocalTime.NOON))
        assertEquals(1, displayHour(LocalTime.of(13, 0)))
    }

    @Test
    fun hourDialCrossesPeriods() {
        assertEquals(LocalTime.of(12, 0), applyHourDelta(LocalTime.of(11, 0), 1))
        assertEquals(LocalTime.of(23, 0), applyHourDelta(LocalTime.of(0, 0), -1))
        assertEquals(LocalTime.of(9, 0), applyHourDelta(LocalTime.of(9, 0), 12 * 2))
    }

    @Test
    fun periodTogglesTwelve() {
        assertEquals(LocalTime.of(21, 30), applyPeriod(LocalTime.of(9, 30), PM))
        assertEquals(LocalTime.of(21, 30), applyPeriod(LocalTime.of(21, 30), PM))
        assertEquals(LocalTime.of(9, 30), applyPeriod(LocalTime.of(21, 30), TimePeriod.AM))
        assertEquals(TimePeriod.AM, timePeriod(LocalTime.of(11, 59)))
        assertEquals(PM, timePeriod(LocalTime.NOON))
    }

    @Test
    fun minuteNeverChangesHour() {
        assertEquals(LocalTime.of(10, 0), applyMinute(LocalTime.of(10, 55), 0))
    }

    @Test
    fun minuteItemsPerStep() {
        assertEquals(listOf(0, 15, 30, 45), minuteItems(FIFTEEN))
    }
}
