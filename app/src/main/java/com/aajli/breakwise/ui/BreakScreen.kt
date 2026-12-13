package com.aajli.breakwise.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aajli.breakwise.R
import com.aajli.breakwise.data.Exercise

private fun vibrateOnce(ctx: Context) {
    try {
        ctx.getSystemService(Vibrator::class.java)
            ?.vibrate(VibrationEffect.createOneShot(700, VibrationEffect.DEFAULT_AMPLITUDE))
    } catch (e: Exception) {
        // no vibrator or permission: ignore
    }
}

@Composable
fun BreakScreen(
    eventId: String,
    exercise: Exercise,
    canSnooze: Boolean,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onSkip: () -> Unit,
    onHurts: () -> Unit
) {
    val ctx = LocalContext.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var startedAt by rememberSaveable(eventId) { mutableStateOf(0L) }
    val now by rememberNow()
    val totalMs = exercise.seconds * 1000L
    val running = startedAt > 0L
    val remaining = if (running) (totalMs - (now - startedAt)).coerceIn(0L, totalMs) else totalMs
    val finished = running && remaining == 0L
    LaunchedEffect(finished) { if (finished) vibrateOnce(ctx) }
    val secs = ((remaining + 999) / 1000).toInt()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        Column(
            modifier = Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                stringResource(R.string.break_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(exercise.emoji, fontSize = 72.sp)
            Text(
                exercise.customName ?: stringResource(exercise.nameRes),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                exercise.customSteps ?: stringResource(exercise.stepsRes),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Text(
                "%d:%02d".format(secs / 60, secs % 60),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            LinearProgressIndicator(
                progress = { if (running) 1f - remaining / totalMs.toFloat() else 0f },
                modifier = Modifier.fillMaxWidth().height(10.dp)
            )
            if (finished) {
                Text(stringResource(R.string.break_finished), style = MaterialTheme.typography.titleMedium)
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(80.dp)) {
                    Text(stringResource(R.string.break_done), fontSize = 24.sp)
                }
            } else if (running) {
                OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text(stringResource(R.string.break_skip))
                }
            } else {
                Button(
                    onClick = { startedAt = System.currentTimeMillis() },
                    modifier = Modifier.fillMaxWidth().height(80.dp)
                ) { Text(stringResource(R.string.break_start), fontSize = 24.sp) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canSnooze) {
                        OutlinedButton(onClick = onSnooze, modifier = Modifier.weight(1f).height(56.dp)) {
                            Text(stringResource(R.string.break_snooze))
                        }
                    }
                    OutlinedButton(onClick = onSkip, modifier = Modifier.weight(1f).height(56.dp)) {
                        Text(stringResource(R.string.break_skip))
                    }
                }
            }
            Text(
                stringResource(R.string.break_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
            TextButton(onClick = onHurts) { Text(stringResource(R.string.break_hurts)) }
        }
    }
}
