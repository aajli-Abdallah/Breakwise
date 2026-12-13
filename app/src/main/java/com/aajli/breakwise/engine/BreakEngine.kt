package com.aajli.breakwise.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.aajli.breakwise.data.AppDb
import com.aajli.breakwise.data.BreakEventEntity
import com.aajli.breakwise.data.Exercises
import com.aajli.breakwise.data.Outcome
import com.aajli.breakwise.data.QuietHours
import com.aajli.breakwise.data.SessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.util.UUID

/**
 * All session and break logic. Used by UI, notification actions, alarms and boot recovery.
 * Two tiers: MOVEMENT (every N min, 60 s) and EYE (every 20 min, 20 s).
 * A movement break also resets the eye timer. If the other tier is due within MERGE_MS, they merge into one movement break.
 * One alarm is always armed for the soonest of the two times stored in AppPrefs.
 */
object BreakEngine {
    private const val TAG = "BreakEngine"
    private const val ALARM_CODE = 100
    private const val ESC_CODE = 101
    const val ACTION_ESCALATE = "com.aajli.breakwise.ACTION_ESCALATE"
    const val TIER_MOVE = "MOVEMENT"
    const val TIER_EYE = "EYE"
    const val TIER_LONG = "LONG"
    const val ACTION_LONGDAY = "com.aajli.breakwise.ACTION_LONGDAY"
    private const val LONGDAY_CODE = 102
    const val MAX_SNOOZES = 2
    private const val MAX_ESCALATIONS = 2
    private const val SNOOZE_MS = 5 * 60_000L
    private const val MERGE_MS = 5 * 60_000L
    private const val ESC_MS = 2 * 60_000L

    suspend fun startSession(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val db = AppDb.get(app)
            val p = AppPrefs.get(app)
            if (db.sessions().activeOnce() != null) return@withContext
            val now = System.currentTimeMillis()
            db.sessions().insert(SessionEntity(UUID.randomUUID().toString(), now, null, AppPrefs.profileOf(p.intervalMin.value, p.eyeIntervalMin.value), now))
            p.setSessionStart(now)
            p.setSnoozeCount(0)
            p.setEscalation(0)
            p.setPausedAt(0L)
            p.setNextMoveAt(now + moveMs(app))
            p.setNextEyeAt(if (p.eyeEnabled.value) now + eyeMs(app) else 0L)
            p.setNextLongAt(if (p.longEnabled.value) now + longMs(app) else 0L)
            p.setLongDayNotified(false)
            startService(app)
            arm(app)
            armLongDay(app)
        }
    }

    suspend fun stopSession(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val db = AppDb.get(app)
            val p = AppPrefs.get(app)
            val s = db.sessions().activeOnce()
            val now = System.currentTimeMillis()
            if (s != null) {
                db.breaks().markPendingMissed(s.id, now)
                db.sessions().update(s.copy(endedAt = now, updatedAt = now))
            }
            cancelAlarm(app)
            cancelEscalation(app)
            p.setNextMoveAt(0L)
            p.setNextEyeAt(0L)
            p.setNextLongAt(0L)
            cancelLongDay(app)
            p.setNextBreakAt(0L)
            p.setSessionStart(0L)
            p.setSnoozeCount(0)
            p.setEscalation(0)
            p.setPausedAt(0L)
            app.stopService(Intent(app, SessionService::class.java))
            Notifier.cancelAll(app)
            WidgetUpdater.update(app)
            BackupIo.autoBackup(app, force = true)
        }
    }

    suspend fun setEyeEnabled(ctx: Context, enabled: Boolean) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val p = AppPrefs.get(app)
            p.setEyeEnabled(enabled)
            if (AppDb.get(app).sessions().activeOnce() != null) {
                p.setNextEyeAt(if (enabled) System.currentTimeMillis() + eyeMs(app) else 0L)
                arm(app)
            }
        }
    }

    /** Pause: stops the timers (not allowed while a break is pending). */
    suspend fun pause(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val db = AppDb.get(app)
            val p = AppPrefs.get(app)
            if (db.sessions().activeOnce() == null || p.pausedAt.value > 0L) return@withContext
            if (db.breaks().pendingOnce() != null) return@withContext
            p.setPausedAt(System.currentTimeMillis())
            cancelEscalation(app)
            arm(app)
        }
    }

    /** Resume: the remaining time to each break is kept. */
    suspend fun resume(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val p = AppPrefs.get(app)
            val paused = p.pausedAt.value
            if (paused <= 0L) return@withContext
            val shift = System.currentTimeMillis() - paused
            if (p.nextMoveAt.value > 0L) p.setNextMoveAt(p.nextMoveAt.value + shift)
            if (p.nextEyeAt.value > 0L) p.setNextEyeAt(p.nextEyeAt.value + shift)
            if (p.nextLongAt.value > 0L) p.setNextLongAt(p.nextLongAt.value + shift)
            p.setPausedAt(0L)
            arm(app)
        }
    }

    suspend fun setLongEnabled(ctx: Context, enabled: Boolean) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val p = AppPrefs.get(app)
            p.setLongEnabled(enabled)
            if (AppDb.get(app).sessions().activeOnce() != null) {
                p.setNextLongAt(if (enabled) System.currentTimeMillis() + longMs(app) else 0L)
                arm(app)
            }
        }
    }

    /** Long-day alert: one notification per session, and a long break about 2 s later. */
    suspend fun onLongDay(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val db = AppDb.get(app)
            val p = AppPrefs.get(app)
            if (db.sessions().activeOnce() == null || p.longDayNotified.value) return@withContext
            p.setLongDayNotified(true)
            Notifier.showLongDay(app, p.longDayHours.value)
            if (p.pausedAt.value == 0L && db.breaks().pendingOnce() == null) {
                p.setNextLongAt(System.currentTimeMillis() + 2_000L)
                arm(app)
            }
        }
    }

    /** Called by the main alarm: opens a break alert (movement, eye, or merged). */
    suspend fun onAlarm(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val db = AppDb.get(app)
            val p = AppPrefs.get(app)
            val s = db.sessions().activeOnce() ?: return@withContext
            if (p.pausedAt.value > 0L) return@withContext
            val now = System.currentTimeMillis()
            if (db.breaks().pendingOnce() != null) {
                db.breaks().markPendingMissed(s.id, now)
                p.setSnoozeCount(0)
            }
            val mv = p.nextMoveAt.value
            val ey = p.nextEyeAt.value
            val moveDue = mv > 0L && mv <= now + MERGE_MS
            val eyeDue = p.eyeEnabled.value && ey > 0L && ey <= now + MERGE_MS
            val nl = p.nextLongAt.value
            val longDue = nl > 0L && nl <= now + MERGE_MS
            if (!moveDue && !eyeDue && !longDue) {
                arm(app)
                return@withContext
            }
            val tier: String
            val name: String
            val seconds: Int
            if (longDue) {
                val ex = Exercises.longBreak
                p.setCurrentExerciseId(ex.id)
                tier = TIER_LONG
                name = ex.displayName(app)
                seconds = ex.seconds
                p.setNextLongAt(if (p.longEnabled.value) now + longMs(app) else 0L)
                p.setNextMoveAt(now + moveMs(app))
                p.setNextEyeAt(if (p.eyeEnabled.value) now + eyeMs(app) else 0L)
            } else if (moveDue) {
                val ex = ExerciseLibrary.pick(app)
                p.setCurrentExerciseId(ex.id)
                tier = TIER_MOVE
                name = ex.displayName(app)
                seconds = ex.seconds
                p.setNextMoveAt(now + moveMs(app))
                p.setNextEyeAt(if (p.eyeEnabled.value) now + eyeMs(app) else 0L)
            } else {
                val ex = Exercises.eyeBreak
                p.setCurrentExerciseId(ex.id)
                tier = TIER_EYE
                name = ex.displayName(app)
                seconds = ex.seconds
                p.setNextEyeAt(now + eyeMs(app))
            }
            db.breaks().insert(
                BreakEventEntity(UUID.randomUUID().toString(), s.id, tier, now, Outcome.PENDING, name, seconds, now)
            )
            p.setEscalation(0)
            Notifier.showBreak(app, name, urgent = false, canSnooze = p.snoozeCount.value < MAX_SNOOZES)
            setAlarm(app, now + ESC_MS, escalationIntent(app))
            arm(app)
        }
    }

    /** Called 2 min after an unanswered alert: stronger alert, at most MAX_ESCALATIONS times. */
    suspend fun onEscalate(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val db = AppDb.get(app)
            val p = AppPrefs.get(app)
            val e = db.breaks().pendingOnce() ?: return@withContext
            if (db.sessions().activeOnce() == null) return@withContext
            val level = p.escalation.value + 1
            if (level > MAX_ESCALATIONS) return@withContext
            p.setEscalation(level)
            Notifier.showBreak(app, e.exerciseName, urgent = true, canSnooze = p.snoozeCount.value < MAX_SNOOZES)
            if (level < MAX_ESCALATIONS) setAlarm(app, System.currentTimeMillis() + ESC_MS, escalationIntent(app))
        }
    }

    /** Done, Snooze or Skip, from the notification or from the app. */
    suspend fun resolve(ctx: Context, outcome: String) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val db = AppDb.get(app)
            val p = AppPrefs.get(app)
            if (outcome == Outcome.SNOOZED && p.snoozeCount.value >= MAX_SNOOZES) return@withContext
            val e = db.breaks().pendingOnce()
            val now = System.currentTimeMillis()
            if (e != null) db.breaks().update(e.copy(outcome = outcome, updatedAt = now))
            Notifier.cancelBreak(app)
            cancelEscalation(app)
            p.setEscalation(0)
            if (e != null && db.sessions().activeOnce() != null) {
                val tier = e.tier
                if (outcome == Outcome.SNOOZED) {
                    p.setSnoozeCount(p.snoozeCount.value + 1)
                    when (tier) {
                        TIER_LONG -> p.setNextLongAt(now + SNOOZE_MS)
                        TIER_MOVE -> p.setNextMoveAt(now + SNOOZE_MS)
                        else -> p.setNextEyeAt(now + SNOOZE_MS)
                    }
                } else {
                    p.setSnoozeCount(0)
                    if (tier == TIER_LONG) {
                        p.setNextLongAt(if (p.longEnabled.value) now + longMs(app) else 0L)
                        p.setNextMoveAt(now + moveMs(app))
                    }
                    if (tier == TIER_MOVE) p.setNextMoveAt(now + moveMs(app))
                    if (p.eyeEnabled.value) p.setNextEyeAt(now + eyeMs(app))
                }
                arm(app)
            }
        }
    }

    /** Self-check and recovery: after reboot, app update, or whenever the app opens. */
    suspend fun restore(ctx: Context) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val db = AppDb.get(app)
            val p = AppPrefs.get(app)
            val s = db.sessions().activeOnce()
            if (s == null) {
                cancelAlarm(app)
                cancelEscalation(app)
                p.setNextMoveAt(0L)
                p.setNextEyeAt(0L)
                p.setNextLongAt(0L)
                cancelLongDay(app)
                p.setNextBreakAt(0L)
                p.setSessionStart(0L)
                return@withContext
            }
            p.setSessionStart(s.startedAt)
            startService(app)
            if (p.pausedAt.value > 0L) {
                arm(app)
                armLongDay(app)
                return@withContext
            }
            val now = System.currentTimeMillis()
            val hasPending = db.breaks().pendingOnce() != null
            p.setNextMoveAt(fixNext(p.nextMoveAt.value, moveMs(app), hasPending, now))
            if (p.eyeEnabled.value) p.setNextEyeAt(fixNext(p.nextEyeAt.value, eyeMs(app), hasPending, now))
            if (p.longEnabled.value) p.setNextLongAt(fixNext(p.nextLongAt.value, longMs(app), hasPending, now))
            arm(app)
            armLongDay(app)
        }
    }

    private fun longMs(app: Context): Long = AppPrefs.get(app).longIntervalMin.value * 60_000L

    private fun longDayIntent(app: Context): PendingIntent {
        val i = Intent(app, BreakAlarmReceiver::class.java).setAction(ACTION_LONGDAY)
        return PendingIntent.getBroadcast(app, LONGDAY_CODE, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun cancelLongDay(app: Context) {
        app.getSystemService(AlarmManager::class.java).cancel(longDayIntent(app))
    }

    /** Arms the long-day alarm (session start + N hours); nothing if disabled or already shown. */
    private fun armLongDay(app: Context) {
        val p = AppPrefs.get(app)
        if (!p.longDayEnabled.value || p.longDayNotified.value || p.sessionStart.value <= 0L) {
            cancelLongDay(app)
            return
        }
        val now = System.currentTimeMillis()
        val at = p.sessionStart.value + p.longDayHours.value * 3_600_000L
        setAlarm(app, if (at <= now) now + 2_000L else at, longDayIntent(app))
    }

    private fun fixNext(v: Long, intervalMs: Long, hasPending: Boolean, now: Long): Long = when {
        v <= 0L -> now + intervalMs
        v <= now -> if (hasPending) now + intervalMs else now + 2_000L
        else -> v
    }

    private fun moveMs(app: Context): Long = AppPrefs.get(app).intervalMin.value * 60_000L
    private fun eyeMs(app: Context): Long = AppPrefs.get(app).eyeIntervalMin.value * 60_000L

    /** Arms one alarm for the soonest of the movement and eye times. */
    private fun arm(app: Context) {
        val p = AppPrefs.get(app)
        if (p.pausedAt.value > 0L) {
            cancelAlarm(app)
            p.setNextBreakAt(0L)
            Notifier.updateOngoing(app)
            WidgetUpdater.update(app)
            return
        }
        var at = listOf(p.nextMoveAt.value, if (p.eyeEnabled.value) p.nextEyeAt.value else 0L, p.nextLongAt.value)
            .filter { it > 0L }
            .minOrNull() ?: 0L
        if (at > 0L && p.quietEnabled.value) {
            at = QuietHours.adjust(at, p.quietStartMin.value, p.quietEndMin.value, ZoneId.systemDefault())
        }
        p.setNextBreakAt(at)
        if (at > 0L) setAlarm(app, at, alarmIntent(app)) else cancelAlarm(app)
        Notifier.updateOngoing(app)
        WidgetUpdater.update(app)
    }

    private fun setAlarm(app: Context, at: Long, pi: PendingIntent) {
        val am = app.getSystemService(AlarmManager::class.java)
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm refused, using inexact", e)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun cancelAlarm(app: Context) {
        app.getSystemService(AlarmManager::class.java).cancel(alarmIntent(app))
    }

    private fun cancelEscalation(app: Context) {
        app.getSystemService(AlarmManager::class.java).cancel(escalationIntent(app))
    }

    private fun alarmIntent(app: Context): PendingIntent {
        val i = Intent(app, BreakAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(app, ALARM_CODE, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun escalationIntent(app: Context): PendingIntent {
        val i = Intent(app, BreakAlarmReceiver::class.java).setAction(ACTION_ESCALATE)
        return PendingIntent.getBroadcast(app, ESC_CODE, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun startService(app: Context) {
        try {
            ContextCompat.startForegroundService(app, Intent(app, SessionService::class.java))
        } catch (e: Exception) {
            Log.w(TAG, "Could not start foreground service", e)
        }
    }
}
