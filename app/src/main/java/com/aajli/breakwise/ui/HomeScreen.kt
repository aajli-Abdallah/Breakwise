package com.aajli.breakwise.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aajli.breakwise.BuildConfig
import com.aajli.breakwise.R
import com.aajli.breakwise.engine.BreakEngine
import com.aajli.breakwise.data.Exercises
import com.aajli.breakwise.data.SessionSummary
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

private const val DAY_MS = 24 * 60 * 60 * 1000L
private const val WATER_GOAL = 8

private class SetupState(val notif: Boolean, val exact: Boolean, val fullScreen: Boolean, val battery: Boolean) {
    val allOk: Boolean get() = notif && exact && fullScreen && battery
}

private fun readSetup(ctx: Context): SetupState {
    val notif = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val exact = Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    val full = Build.VERSION.SDK_INT < 34 || ctx.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    val battery = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    return SetupState(notif, exact, full, battery)
}

private fun openSettings(ctx: Context, action: String, withPackage: Boolean) {
    try {
        val i = Intent(action)
        if (withPackage) i.data = Uri.parse("package:${ctx.packageName}")
        ctx.startActivity(i)
    } catch (e: Exception) {
        try {
            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
        } catch (e2: Exception) {
            // nothing more to try
        }
    }
}

private fun openNotificationSettings(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        )
    } catch (e: Exception) {
        // ignore
    }
}

internal fun fmtDuration(ms: Long): String {
    val t = ms.coerceAtLeast(0L) / 1000
    val h = t / 3600
    val m = (t % 3600) / 60
    val s = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
internal fun rememberNow(): State<Long> = produceState(initialValue = System.currentTimeMillis()) {
    while (true) {
        value = System.currentTimeMillis()
        delay(1000)
    }
}

@Composable
fun HomeScreen(vm: MainViewModel, resumeTick: Int) {
    val ctx = LocalContext.current
    val session by vm.activeSession.collectAsState()
    val pending by vm.pendingBreak.collectAsState()
    val history by vm.history.collectAsState()
    val interval by vm.intervalMin.collectAsState()
    val nextAt by vm.nextBreakAt.collectAsState()
    val curEx by vm.currentExercise.collectAsState()
    val stats by vm.stats.collectAsState()
    val hydrationOn by vm.prefs.hydrationEnabled.collectAsState()
    val water by vm.prefs.waterToday.collectAsState()
    val snoozes by vm.snoozeCount.collectAsState()
    val pausedAt by vm.pausedAt.collectAsState()
    val shareAt by vm.prefs.lastShareAt.collectAsState()
    val impState by vm.importState.collectAsState()
    val now by rememberNow()
    var confirmStop by remember { mutableStateOf(false) }
    var showStats by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showBackup by rememberSaveable { mutableStateOf(false) }
    var showExercises by rememberSaveable { mutableStateOf(false) }
    val setup = remember(resumeTick) { readSetup(ctx) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) openNotificationSettings(ctx)
    }

    val pend = pending
    if (pend != null) {
        val ex = if (pend.tier == BreakEngine.TIER_EYE) Exercises.eyeBreak else (curEx ?: Exercises.at(0))
        BreakScreen(
            eventId = pend.id,
            exercise = ex,
            onHurts = { vm.flagPain(ex.area); vm.breakSkip() },
            canSnooze = snoozes < BreakEngine.MAX_SNOOZES,
            onDone = { vm.breakDone() },
            onSnooze = { vm.breakSnooze() },
            onSkip = { vm.breakSkip() }
        )
        return
    }

    if (showBackup || impState != null) {
        BackupScreen(vm = vm, onBack = { showBackup = false })
        return
    }

    if (showExercises) {
        ExercisesScreen(vm = vm, onBack = { showExercises = false })
        return
    }

    if (showSettings) {
        SettingsScreen(vm = vm, onBack = { showSettings = false }, onOpenExercises = { showExercises = true })
        return
    }

    if (showStats) {
        StatsScreen(vm = vm, onBack = { showStats = false })
        return
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showStats = true }) { Text(stringResource(R.string.stats_open)) }
                    TextButton(onClick = { showSettings = true }) { Text(stringResource(R.string.settings_open)) }
                    TextButton(onClick = { showBackup = true }) { Text(stringResource(R.string.backup_open)) }
                }
            }

            val streakNow = stats?.streak ?: 0
            if (streakNow > 0) {
                item {
                    Text(
                        "🔥 " + stringResource(R.string.stats_streak_value, streakNow),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!setup.allOk) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                stringResource(R.string.setup_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (!setup.notif) SetupRow(stringResource(R.string.setup_notifications)) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (!setup.exact) SetupRow(stringResource(R.string.setup_exact)) {
                                openSettings(ctx, Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, true)
                            }
                            if (!setup.fullScreen) SetupRow(stringResource(R.string.setup_fullscreen)) {
                                openSettings(ctx, Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, true)
                            }
                            if (!setup.battery) SetupRow(stringResource(R.string.setup_battery)) {
                                openSettings(ctx, Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, true)
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val s = session
                        if (s == null) {
                            Text(
                                stringResource(R.string.session_idle_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(stringResource(R.string.session_idle_hint, interval))
                            Button(
                                onClick = { vm.startSession() },
                                modifier = Modifier.fillMaxWidth().height(72.dp)
                            ) { Text(stringResource(R.string.start_session), fontSize = 22.sp) }
                        } else {
                            Text(
                                stringResource(R.string.session_running),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                fmtDuration(now - s.startedAt),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                stringResource(
                                    R.string.session_started_at,
                                    android.text.format.DateFormat.getTimeFormat(ctx).format(Date(s.startedAt))
                                )
                            )
                            Text(
                                if (pausedAt > 0L) stringResource(R.string.session_paused)
                                else if (nextAt > now) stringResource(R.string.next_break_in, fmtDuration(nextAt - now))
                                else stringResource(R.string.break_due),
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (pausedAt > 0L) {
                                Button(
                                    onClick = { vm.resume() },
                                    modifier = Modifier.fillMaxWidth().height(64.dp)
                                ) { Text(stringResource(R.string.resume_session), fontSize = 18.sp) }
                            } else {
                                OutlinedButton(
                                    onClick = { vm.pause() },
                                    modifier = Modifier.fillMaxWidth().height(56.dp)
                                ) { Text(stringResource(R.string.pause_session)) }
                            }
                            OutlinedButton(
                                onClick = { confirmStop = true },
                                modifier = Modifier.fillMaxWidth().height(64.dp)
                            ) { Text(stringResource(R.string.stop_session), fontSize = 18.sp) }
                        }
                    }
                }
            }

            if (hydrationOn) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "💧 " + stringResource(R.string.water_today, water, WATER_GOAL),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { vm.addWater(-1) },
                                enabled = water > 0,
                                modifier = Modifier.size(48.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) { Text("-", fontSize = 22.sp) }
                            Button(onClick = { vm.addWater(1) }, modifier = Modifier.height(48.dp)) {
                                Text(stringResource(R.string.water_add))
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty() &&
                (if (shareAt == 0L) now - history.last().startedAt > 3 * DAY_MS else now - shareAt > 7 * DAY_MS)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (shareAt == 0L) stringResource(R.string.backup_reminder_never)
                                else stringResource(R.string.backup_reminder_days, ((now - shareAt) / DAY_MS).toInt())
                            )
                            TextButton(onClick = { showBackup = true }) {
                                Text(stringResource(R.string.backup_reminder_button))
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (history.isEmpty()) {
                item { Text(stringResource(R.string.history_empty)) }
            } else {
                items(history, key = { it.id }) { HistoryRow(it) }
            }

            item {
                Text(
                    stringResource(R.string.footer_copyright) + "\n" + stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)
                )
            }
        }
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text(stringResource(R.string.stop_confirm_title)) },
            text = { Text(stringResource(R.string.stop_confirm_text)) },
            confirmButton = {
                TextButton(onClick = { confirmStop = false; vm.stopSession() }) {
                    Text(stringResource(R.string.stop_confirm_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun SetupRow(label: String, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        TextButton(onClick = onFix) { Text(stringResource(R.string.setup_fix)) }
    }
}

@Composable
private fun HistoryRow(s: SessionSummary) {
    val df = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    val end = s.endedAt
    val dur = if (end != null) fmtDuration(end - s.startedAt) else stringResource(R.string.history_running)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(df.format(Date(s.startedAt)), fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.history_line, dur, s.done, s.total))
        }
    }
}

