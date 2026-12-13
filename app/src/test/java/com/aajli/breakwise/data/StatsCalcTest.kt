package com.aajli.breakwise.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class StatsCalcTest {
    private val zone = ZoneId.of("UTC")
    private fun t(day: Int, h: Int, m: Int = 0): Long =
        LocalDateTime.of(2026, 12, day, h, m).atZone(zone).toInstant().toEpochMilli()

    private val now = t(7, 12)

    private fun session(id: String, start: Long, end: Long?) = SessionEntity(id, start, end, "standard", start)
    private fun brk(id: String, planned: Long, outcome: String, done: Long = planned) =
        BreakEventEntity(id, "s", "MOVEMENT", planned, outcome, "x", 60, done)

    private fun compute(sessions: List<SessionEntity> = emptyList(), breaks: List<BreakEventEntity> = emptyList()) =
        StatsCalc.compute(sessions, breaks, now, zone)

    @Test fun sessionIsSplitAtMidnight() {
        val r = compute(listOf(session("s", t(6, 22), t(7, 2))))
        assertEquals(14, r.days.size)
        assertEquals(2.0f, r.days[13].hours, 0.001f) // today
        assertEquals(2.0f, r.days[12].hours, 0.001f) // yesterday
        assertEquals(4 * 3_600_000L, r.totalMs30)
    }

    @Test fun runningSessionCountsUntilNow() {
        val r = compute(listOf(session("s", t(7, 9), null)))
        assertEquals(3 * 3_600_000L, r.totalMs30)
    }

    @Test fun longestStretchBetweenCompletedBreaks() {
        val s = session("s", t(7, 8), t(7, 12))
        val breaks = listOf(
            brk("b1", t(7, 9), Outcome.DONE),
            brk("b2", t(7, 10, 30), Outcome.DONE),
            brk("b3", t(7, 11), Outcome.SKIPPED)
        )
        // points: 8:00, 9:00, 10:30, 12:00 -> longest gap is 1.5 h
        assertEquals(5_400_000L, compute(listOf(s), breaks).longestSitMs)
    }

    @Test fun onlyDoneSkippedMissedAreOffered() {
        val breaks = listOf(
            brk("b1", t(7, 9), Outcome.DONE),
            brk("b2", t(7, 10), Outcome.DONE),
            brk("b3", t(7, 11), Outcome.SKIPPED),
            brk("b4", t(7, 11, 5), Outcome.MISSED),
            brk("b5", t(7, 11, 10), Outcome.SNOOZED),
            brk("b6", t(7, 11, 15), Outcome.PENDING)
        )
        val r = compute(emptyList(), breaks)
        assertEquals(2, r.done30)
        assertEquals(4, r.offered30)
        assertEquals(2, r.done7)
        assertEquals(4, r.offered7)
    }

    @Test fun hourBucketsUsePlannedHour() {
        val breaks = listOf(
            brk("b1", t(7, 9, 10), Outcome.DONE),
            brk("b2", t(6, 9, 50), Outcome.SKIPPED),
            brk("b3", t(7, 14), Outcome.DONE)
        )
        val r = compute(emptyList(), breaks)
        assertEquals(2, r.hours[9].offered)
        assertEquals(1, r.hours[9].done)
        assertEquals(1, r.hours[14].done)
    }

    @Test fun streakAndBestStreak() {
        val breaks = listOf(
            brk("a", t(7, 9), Outcome.DONE),
            brk("b", t(6, 9), Outcome.DONE),
            brk("c", t(5, 9), Outcome.SKIPPED),   // bad day
            brk("d", t(3, 9), Outcome.DONE),
            brk("e", t(2, 9), Outcome.DONE),
            brk("f", t(1, 9), Outcome.DONE)
        )
        val r = compute(emptyList(), breaks)
        assertEquals(2, r.streak)
        assertEquals(3, r.bestStreak)
    }

    @Test fun streakCountsFromYesterdayIfTodayHasNoBreaksYet() {
        val breaks = listOf(brk("a", t(6, 9), Outcome.DONE), brk("b", t(5, 9), Outcome.DONE))
        assertEquals(2, compute(emptyList(), breaks).streak)
    }

    @Test fun dayNeedsAtLeastHalfDone() {
        val half = listOf(brk("a", t(7, 9), Outcome.DONE), brk("b", t(7, 10), Outcome.SKIPPED))
        assertEquals(1, compute(emptyList(), half).streak)
        val low = listOf(brk("a", t(7, 9), Outcome.DONE), brk("b", t(7, 10), Outcome.SKIPPED), brk("c", t(7, 11), Outcome.SKIPPED))
        assertEquals(0, compute(emptyList(), low).streak)
    }

    @Test fun emptyDataIsAllZero() {
        val r = compute()
        assertEquals(0, r.sessionCount)
        assertEquals(0, r.streak)
        assertEquals(0L, r.longestSitMs)
    }
}
