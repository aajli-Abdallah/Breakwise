package com.aajli.breakwise.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class DayHours(val date: LocalDate, val hours: Float)
data class HourBucket(val offered: Int, val done: Int)

data class StatsResult(
    val days: List<DayHours>,      // last 14 days, oldest first
    val sessionCount: Int,         // sessions started in the last 30 days
    val totalMs30: Long,           // time at the desk, last 30 days
    val done30: Int,
    val offered30: Int,
    val done7: Int,
    val offered7: Int,
    val longestSitMs: Long,         // longest stretch without a completed break, last 30 days
    val hours: List<HourBucket>,   // 24 buckets, by planned hour, last 30 days
    val streak: Int,               // consecutive "good" days
    val bestStreak: Int = 0        // longest run of good days ever
)

/**
 * Pure statistics logic (no Android), easy to unit test.
 * "Offered" = breaks with outcome DONE, SKIPPED or MISSED (snoozed and pending are not counted).
 * A day is "good" if it has at least one DONE break and at least half of its offered breaks were DONE.
 * The streak counts good days up to today; if today is not good yet, it counts from yesterday.
 */
object StatsCalc {
    private val OFFERED = setOf(Outcome.DONE, Outcome.SKIPPED, Outcome.MISSED)

    fun compute(sessions: List<SessionEntity>, breaks: List<BreakEventEntity>, now: Long, zone: ZoneId): StatsResult {
        val today = dateOf(now, zone)
        val from30 = today.minusDays(29)
        val from30Ms = from30.atStartOfDay(zone).toInstant().toEpochMilli()
        val from7Ms = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()

        // time at the desk per day (sessions are split at midnight)
        val dayMs = LongArray(30)
        for (s in sessions) {
            var cur = s.startedAt
            val end = s.endedAt ?: now
            while (cur < end) {
                val d = dateOf(cur, zone)
                val next = d.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val seg = minOf(end, next)
                val idx = ChronoUnit.DAYS.between(from30, d).toInt()
                if (idx in 0..29) dayMs[idx] += seg - cur
                cur = seg
            }
        }
        val days = (16..29).map { DayHours(from30.plusDays(it.toLong()), dayMs[it] / 3_600_000f) }

        // completion and hour-of-day
        val recent = breaks.filter { it.plannedAt >= from30Ms && it.outcome in OFFERED }
        val offered = IntArray(24)
        val done = IntArray(24)
        for (b in recent) {
            val h = Instant.ofEpochMilli(b.plannedAt).atZone(zone).hour
            offered[h]++
            if (b.outcome == Outcome.DONE) done[h]++
        }
        val last7 = recent.filter { it.plannedAt >= from7Ms }

        // longest stretch without a completed break
        val doneBySession = breaks.filter { it.outcome == Outcome.DONE }.groupBy { it.sessionId }
        var longest = 0L
        for (s in sessions) {
            if (s.startedAt < from30Ms) continue
            val pts = ArrayList<Long>()
            pts.add(s.startedAt)
            doneBySession[s.id]?.map { it.updatedAt }?.sorted()?.let { pts.addAll(it) }
            pts.add(s.endedAt ?: now)
            for (i in 1 until pts.size) longest = maxOf(longest, pts[i] - pts[i - 1])
        }

        // streak
        val perDay = HashMap<LocalDate, IntArray>()
        for (b in breaks) {
            if (b.outcome !in OFFERED) continue
            val a = perDay.getOrPut(dateOf(b.plannedAt, zone)) { IntArray(2) }
            a[1]++
            if (b.outcome == Outcome.DONE) a[0]++
        }
        fun good(d: LocalDate): Boolean {
            val a = perDay[d] ?: return false
            return a[0] >= 1 && a[0] * 2 >= a[1]
        }
        var d = today
        if (!good(d)) d = d.minusDays(1)
        var streak = 0
        while (streak < 3650 && good(d)) {
            streak++
            d = d.minusDays(1)
        }

        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (day in perDay.keys.sorted()) {
            if (good(day)) {
                run = if (prev != null && prev.plusDays(1) == day) run + 1 else 1
                best = maxOf(best, run)
                prev = day
            } else {
                run = 0
                prev = null
            }
        }

        return StatsResult(
            days = days,
            sessionCount = sessions.count { it.startedAt >= from30Ms },
            totalMs30 = dayMs.sum(),
            done30 = done.sum(),
            offered30 = offered.sum(),
            done7 = last7.count { it.outcome == Outcome.DONE },
            offered7 = last7.size,
            longestSitMs = longest,
            hours = (0..23).map { HourBucket(offered[it], done[it]) },
            streak = streak,
            bestStreak = best
        )
    }

    private fun dateOf(ms: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
}
