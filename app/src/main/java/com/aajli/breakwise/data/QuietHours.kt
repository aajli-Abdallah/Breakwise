package com.aajli.breakwise.data

import java.time.Instant
import java.time.ZoneId

/** Pure logic: moves an alarm time that falls inside quiet hours to the end of the quiet window. */
object QuietHours {
    fun adjust(at: Long, startMin: Int, endMin: Int, zone: ZoneId): Long {
        if (startMin == endMin) return at
        val z = Instant.ofEpochMilli(at).atZone(zone)
        val m = z.hour * 60 + z.minute
        val inside = if (startMin < endMin) m in startMin until endMin else (m >= startMin || m < endMin)
        if (!inside) return at
        var end = z.toLocalDate().atTime(endMin / 60, endMin % 60).atZone(zone)
        if (!end.isAfter(z)) end = end.plusDays(1)
        return end.toInstant().toEpochMilli()
    }
}
