package com.aajli.breakwise.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.aajli.breakwise.data.Outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private fun runAsync(receiver: BroadcastReceiver, block: suspend () -> Unit) {
    val pending = receiver.goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            block()
        } catch (e: Exception) {
            Log.e("Breakwise", "Receiver work failed", e)
        } finally {
            pending.finish()
        }
    }
}

class BreakAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync(this) {
            when (intent.action) {
                BreakEngine.ACTION_ESCALATE -> BreakEngine.onEscalate(context)
                BreakEngine.ACTION_LONGDAY -> BreakEngine.onLongDay(context)
                else -> BreakEngine.onAlarm(context)
            }
        }
    }
}

class BreakActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Notifier.ACTION_DONE -> runAsync(this) { BreakEngine.resolve(context, Outcome.DONE) }
            Notifier.ACTION_SNOOZE -> runAsync(this) { BreakEngine.resolve(context, Outcome.SNOOZED) }
            Notifier.ACTION_SKIP -> runAsync(this) { BreakEngine.resolve(context, Outcome.SKIPPED) }
            Notifier.ACTION_START -> runAsync(this) { BreakEngine.startSession(context) }
            Notifier.ACTION_PAUSE -> runAsync(this) { BreakEngine.pause(context) }
            Notifier.ACTION_RESUME -> runAsync(this) { BreakEngine.resume(context) }
            else -> {}
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync(this) { BreakEngine.restore(context) }
    }
}
