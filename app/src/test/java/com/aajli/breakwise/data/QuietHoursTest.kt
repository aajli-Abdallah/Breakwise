package com.aajli.breakwise.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class QuietHoursTest {
    private val zone = ZoneId.of("UTC")
    private fun t(day: Int, h: Int, m: Int = 0): Long =
        LocalDateTime.of(2026, 12, day, h, m).atZone(zone).toInstant().toEpochMilli()

    private val start = 22 * 60
    private val end = 7 * 60

    @Test fun outsideWindowIsUnchanged() = assertEquals(t(7, 12), QuietHours.adjust(t(7, 12), start, end, zone))
    @Test fun lateEveningMovesToNextMorning() = assertEquals(t(8, 7), QuietHours.adjust(t(7, 23, 30), start, end, zone))
    @Test fun earlyMorningMovesToSameMorning() = assertEquals(t(7, 7), QuietHours.adjust(t(7, 3), start, end, zone))
    @Test fun endIsExclusive() = assertEquals(t(7, 7), QuietHours.adjust(t(7, 7), start, end, zone))
    @Test fun startIsInclusive() = assertEquals(t(8, 7), QuietHours.adjust(t(7, 22), start, end, zone))
    @Test fun sameDayWindow() = assertEquals(t(7, 15), QuietHours.adjust(t(7, 14), 13 * 60, 15 * 60, zone))
    @Test fun emptyWindowDoesNothing() = assertEquals(t(7, 23), QuietHours.adjust(t(7, 23), 600, 600, zone))
}
