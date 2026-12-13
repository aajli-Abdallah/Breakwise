package com.aajli.breakwise.engine

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import com.aajli.breakwise.R
import java.util.Date

/** Home-screen widget: status, countdown to the next break, and one safe button (Start / Pause / Resume). */
class BreakWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.update(context)
    }
}

object WidgetUpdater {
    fun update(ctx: Context) {
        val app = ctx.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val ids = mgr.getAppWidgetIds(ComponentName(app, BreakWidget::class.java))
        if (ids.isEmpty()) return
        mgr.updateAppWidget(ids, build(app))
    }

    private fun build(app: Context): RemoteViews {
        val p = AppPrefs.get(app)
        val s = Locales.localized(app)
        val rv = RemoteViews(app.packageName, R.layout.widget_break)
        val active = p.sessionStart.value > 0L
        val paused = p.pausedAt.value > 0L
        val now = System.currentTimeMillis()
        val next = p.nextBreakAt.value
        val action: String
        if (!active) {
            rv.setTextViewText(R.id.w_title, s.getString(R.string.widget_status_idle))
            rv.setViewVisibility(R.id.w_chrono, View.GONE)
            rv.setTextViewText(R.id.w_sub, s.getString(R.string.widget_hint_idle))
            rv.setTextViewText(R.id.w_button, s.getString(R.string.widget_start))
            action = Notifier.ACTION_START
        } else if (paused) {
            rv.setTextViewText(R.id.w_title, s.getString(R.string.widget_status_paused))
            rv.setViewVisibility(R.id.w_chrono, View.GONE)
            rv.setTextViewText(R.id.w_sub, s.getString(R.string.widget_hint_paused))
            rv.setTextViewText(R.id.w_button, s.getString(R.string.resume_session))
            action = Notifier.ACTION_RESUME
        } else {
            rv.setTextViewText(R.id.w_title, s.getString(R.string.widget_status_next))
            if (next > now) {
                rv.setViewVisibility(R.id.w_chrono, View.VISIBLE)
                rv.setChronometerCountDown(R.id.w_chrono, true)
                rv.setChronometer(R.id.w_chrono, SystemClock.elapsedRealtime() + (next - now), null, true)
            } else {
                rv.setViewVisibility(R.id.w_chrono, View.GONE)
            }
            rv.setTextViewText(
                R.id.w_sub,
                s.getString(R.string.notif_started, DateFormat.getTimeFormat(app).format(Date(p.sessionStart.value)))
            )
            rv.setTextViewText(R.id.w_button, s.getString(R.string.pause_session))
            action = Notifier.ACTION_PAUSE
        }
        rv.setOnClickPendingIntent(R.id.w_button, Notifier.actionIntent(app, action, 20))
        rv.setOnClickPendingIntent(R.id.w_root, Notifier.openApp(app))
        return rv
    }
}
