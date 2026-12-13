package com.aajli.breakwise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aajli.breakwise.R
import com.aajli.breakwise.data.StatsResult

@Composable
fun StatsScreen(vm: MainViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val st by vm.stats.collectAsState()
    val s = st
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.stats_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                }
            }
            if (s == null || s.sessionCount == 0) {
                item { Text(stringResource(R.string.stats_empty)) }
            } else {
                item { SummaryCard(s) }
                item {
                    ChartCard(
                        title = stringResource(R.string.stats_chart_days),
                        values = s.days.map { it.hours },
                        background = null,
                        labels = s.days.map { it.date.dayOfMonth.toString() }
                    )
                }
                item {
                    ChartCard(
                        title = stringResource(R.string.stats_chart_hours),
                        values = s.hours.map { it.done.toFloat() },
                        background = s.hours.map { it.offered.toFloat() },
                        labels = (0..23).map { if (it % 6 == 0) it.toString() else "" }
                    )
                }
            }
        }
    }
}

@Composable
private fun ratio(done: Int, offered: Int): String =
    if (offered == 0) "-" else stringResource(R.string.stats_ratio, done * 100 / offered, done, offered)

@Composable
private fun hm(ms: Long): String {
    val m = ms / 60_000
    return stringResource(R.string.stats_hm, (m / 60).toInt(), (m % 60).toInt())
}

@Composable
private fun SummaryCard(s: StatsResult) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StatRow(stringResource(R.string.stats_streak), stringResource(R.string.stats_streak_value, s.streak))
            StatRow(stringResource(R.string.stats_best_streak), stringResource(R.string.stats_streak_value, s.bestStreak))
            StatRow(stringResource(R.string.stats_rate7), ratio(s.done7, s.offered7))
            StatRow(stringResource(R.string.stats_rate30), ratio(s.done30, s.offered30))
            StatRow(stringResource(R.string.stats_sessions30), s.sessionCount.toString())
            StatRow(stringResource(R.string.stats_time30), hm(s.totalMs30))
            StatRow(stringResource(R.string.stats_longest), hm(s.longestSitMs))
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ChartCard(title: String, values: List<Float>, background: List<Float>?, labels: List<String>) {
    val barColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                val n = values.size
                val maxV = maxOf(values.maxOrNull() ?: 0f, background?.maxOrNull() ?: 0f, 0.1f)
                val slot = size.width / n
                val barW = slot * 0.7f
                for (i in 0 until n) {
                    val x = i * slot + (slot - barW) / 2f
                    val bgV = background?.get(i) ?: 0f
                    if (bgV > 0f) {
                        val h = bgV / maxV * size.height
                        drawRect(bgColor, Offset(x, size.height - h), Size(barW, h))
                    }
                    val v = values[i]
                    if (v > 0f) {
                        val h = v / maxV * size.height
                        drawRect(barColor, Offset(x, size.height - h), Size(barW, h))
                    }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                labels.forEach {
                    Text(
                        it,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
