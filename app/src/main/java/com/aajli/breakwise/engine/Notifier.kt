package com.aajli.breakwise.engine

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aajli.breakwise.MainActivity
import com.aajli.breakwise.R
import java.util.Date

object Notifier {
    private const val CH_SESSION = "session"
    private const val CH_BREAK = "break"
    private const val CH_URGENT = "urgent"
    const val ID_ONGOING = 1
    const val ID_BREAK = 2
    const val ID_LONGDAY = 3
    const val ACTION_DONE = "com.aajli.breakwise.ACTION_DONE"
    const val ACTION_SNOOZE = "com.aajli.breakwise.ACTION_SNOOZE"
    const val ACTION_SKIP = "com.aajli.breakwise.ACTION_SKIP"
    const val ACTION_START = "com.aajli.breakwise.ACTION_START"
    const val ACTION_PAUSE = "com.aajli.breakwise.ACTION_PAUSE"
    const val ACTION_RESUME = "com.aajli.breakwise.ACTION_RESUME"

    private fun str(ctx: Context, id: Int, vararg args: Any): String =
        Locales.localized(ctx).getString(id, *args)

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val session = NotificationChannel(
            CH_SESSION, str(ctx, R.string.channel_session), NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = str(ctx, R.string.channel_session_desc)
            setShowBadge(false)
        }
        val brk = NotificationChannel(
            CH_BREAK, str(ctx, R.string.channel_break), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = str(ctx, R.string.channel_break_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 800)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(session)
        nm.createNotificationChannel(brk)
        val urgent = NotificationChannel(
            CH_URGENT, str(ctx, R.string.channel_urgent), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = str(ctx, R.string.channel_urgent_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 800, 300, 800, 300, 1200)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }
        nm.createNotificationChannel(urgent)
    }

    fun ongoing(ctx: Context): Notification {
        val p = AppPrefs.get(ctx)
        val next = p.nextBreakAt.value
        val text = if (p.pausedAt.value > 0L) {
            str(ctx, R.string.notif_paused)
        } else if (next > 0L) {
            str(ctx, R.string.notif_next_break, DateFormat.getTimeFormat(ctx).format(Date(next)))
        } else {
            str(ctx, R.string.notif_session_running)
        }
        val start = p.sessionStart.value
        val paused = p.pausedAt.value > 0L
        val b = NotificationCompat.Builder(ctx, CH_SESSION)
            .setSmallIcon(R.drawable.ic_stat_break)
            .setContentTitle(str(ctx, R.string.notif_session_title))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openApp(ctx))
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        if (start > 0L) {
            b.setSubText(str(ctx, R.string.notif_started, DateFormat.getTimeFormat(ctx).format(Date(start))))
        }
        if (!paused && next > 0L) {
            b.setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true).setWhen(next)
        } else {
            b.setShowWhen(false)
        }
        if (paused) {
            b.addAction(0, str(ctx, R.string.resume_session), actionIntent(ctx, ACTION_RESUME, 21))
        } else {
            b.addAction(0, str(ctx, R.string.pause_session), actionIntent(ctx, ACTION_PAUSE, 22))
        }
        return b.build()
    }

    fun updateOngoing(ctx: Context) = notifySafe(ctx, ID_ONGOING, ongoing(ctx))

    fun showBreak(ctx: Context, exercise: String, urgent: Boolean, canSnooze: Boolean) {
        ensureChannels(ctx)
        val b = NotificationCompat.Builder(ctx, if (urgent) CH_URGENT else CH_BREAK)
            .setSmallIcon(R.drawable.ic_stat_break)
            .setContentTitle(str(ctx, R.string.notif_break_title))
            .setContentText(str(ctx, R.string.notif_break_text, exercise))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openApp(ctx))
            .setFullScreenIntent(openApp(ctx), true)
            .addAction(0, str(ctx, R.string.break_done), actionIntent(ctx, ACTION_DONE, 11))
            .addAction(0, str(ctx, R.string.break_skip), actionIntent(ctx, ACTION_SKIP, 13))
        if (canSnooze) {
            b.addAction(0, str(ctx, R.string.break_snooze), actionIntent(ctx, ACTION_SNOOZE, 12))
        }
        notifySafe(ctx, ID_BREAK, b.build())
    }

    fun showLongDay(ctx: Context, hours: Int) {
        ensureChannels(ctx)
        val text = str(ctx, R.string.notif_longday_text, hours)
        val n = NotificationCompat.Builder(ctx, CH_BREAK)
            .setSmallIcon(R.drawable.ic_stat_break)
            .setContentTitle(str(ctx, R.string.notif_longday_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp(ctx))
            .build()
        notifySafe(ctx, ID_LONGDAY, n)
    }

    fun cancelBreak(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(ID_BREAK)
    }

    fun cancelAll(ctx: Context) {
        NotificationManagerCompat.from(ctx).cancel(ID_BREAK)
        NotificationManagerCompat.from(ctx).cancel(ID_LONGDAY)
        NotificationManagerCompat.from(ctx).cancel(ID_ONGOING)
    }

    @SuppressLint("MissingPermission")
    private fun notifySafe(ctx: Context, id: Int, n: Notification) {
        try {
            val nm = NotificationManagerCompat.from(ctx)
            if (nm.areNotificationsEnabled()) nm.notify(id, n)
        } catch (e: SecurityException) {
            // POST_NOTIFICATIONS not granted: the setup card on Home explains this.
        }
    }

    internal fun openApp(ctx: Context): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(ctx, 1, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal fun actionIntent(ctx: Context, action: String, code: Int): PendingIntent {
        val i = Intent(ctx, BreakActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
