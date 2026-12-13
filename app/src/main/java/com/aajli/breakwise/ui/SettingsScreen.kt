package com.aajli.breakwise.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aajli.breakwise.R
import com.aajli.breakwise.engine.AppPrefs

@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit, onOpenExercises: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val prefs = vm.prefs
    val move by prefs.intervalMin.collectAsState()
    val eyeOn by prefs.eyeEnabled.collectAsState()
    val eyeMin by prefs.eyeIntervalMin.collectAsState()
    val quietOn by prefs.quietEnabled.collectAsState()
    val qStart by prefs.quietStartMin.collectAsState()
    val qEnd by prefs.quietEndMin.collectAsState()
    val longOn by prefs.longEnabled.collectAsState()
    val longMin by prefs.longIntervalMin.collectAsState()
    val hydrationOn by prefs.hydrationEnabled.collectAsState()
    val longDayOn by prefs.longDayEnabled.collectAsState()
    val ldHours by prefs.longDayHours.collectAsState()
    val theme by prefs.themeMode.collectAsState()
    val lang by prefs.language.collectAsState()
    val profile = AppPrefs.profileOf(move, eyeMin)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                }
            }
            item {
                SectionCard(stringResource(R.string.set_profile)) {
                    val names = listOf("gentle", "standard", "strict")
                    Choices(
                        listOf(
                            stringResource(R.string.profile_gentle) to (profile == "gentle"),
                            stringResource(R.string.profile_standard) to (profile == "standard"),
                            stringResource(R.string.profile_strict) to (profile == "strict")
                        )
                    ) { prefs.applyProfile(names[it]) }
                    if (profile == "custom") Text(stringResource(R.string.profile_custom))
                }
            }
            item {
                OutlinedButton(onClick = onOpenExercises, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text(stringResource(R.string.settings_exercises))
                }
            }
            item {
                SectionCard(stringResource(R.string.set_breaks)) {
                    Stepper(
                        stringResource(R.string.set_move_interval),
                        stringResource(R.string.interval_minutes, move),
                        { prefs.setIntervalMin(move - 5) },
                        { prefs.setIntervalMin(move + 5) }
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.eye_toggle), modifier = Modifier.weight(1f))
                        Switch(checked = eyeOn, onCheckedChange = { vm.setEyeEnabled(it) })
                    }
                    if (eyeOn) {
                        Stepper(
                            stringResource(R.string.set_eye_interval),
                            stringResource(R.string.interval_minutes, eyeMin),
                            { prefs.setEyeIntervalMin(eyeMin - 5) },
                            { prefs.setEyeIntervalMin(eyeMin + 5) }
                        )
                    }
                    Text(stringResource(R.string.interval_note), style = MaterialTheme.typography.bodySmall)
                }
            }
            item {
                SectionCard(stringResource(R.string.set_wellbeing)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.long_toggle), modifier = Modifier.weight(1f))
                        Switch(checked = longOn, onCheckedChange = { vm.setLongEnabled(it) })
                    }
                    if (longOn) {
                        Stepper(
                            stringResource(R.string.set_long_interval),
                            stringResource(R.string.interval_minutes, longMin),
                            { prefs.setLongIntervalMin(longMin - 30) },
                            { prefs.setLongIntervalMin(longMin + 30) }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.hydration_toggle), modifier = Modifier.weight(1f))
                        Switch(checked = hydrationOn, onCheckedChange = { prefs.setHydrationEnabled(it) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.longday_toggle), modifier = Modifier.weight(1f))
                        Switch(checked = longDayOn, onCheckedChange = { prefs.setLongDayEnabled(it); vm.selfCheck() })
                    }
                    if (longDayOn) {
                        Stepper(
                            stringResource(R.string.set_longday_hours),
                            stringResource(R.string.long_day_hours, ldHours),
                            { prefs.setLongDayHours(ldHours - 1); vm.selfCheck() },
                            { prefs.setLongDayHours(ldHours + 1); vm.selfCheck() }
                        )
                    }
                }
            }
            item {
                SectionCard(stringResource(R.string.set_quiet)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.quiet_toggle), modifier = Modifier.weight(1f))
                        Switch(checked = quietOn, onCheckedChange = { prefs.setQuietEnabled(it); vm.selfCheck() })
                    }
                    if (quietOn) {
                        Stepper(
                            stringResource(R.string.quiet_from),
                            stringResource(R.string.time_hour, qStart / 60),
                            { prefs.setQuietStartMin(((qStart / 60 + 23) % 24) * 60); vm.selfCheck() },
                            { prefs.setQuietStartMin(((qStart / 60 + 1) % 24) * 60); vm.selfCheck() }
                        )
                        Stepper(
                            stringResource(R.string.quiet_to),
                            stringResource(R.string.time_hour, qEnd / 60),
                            { prefs.setQuietEndMin(((qEnd / 60 + 23) % 24) * 60); vm.selfCheck() },
                            { prefs.setQuietEndMin(((qEnd / 60 + 1) % 24) * 60); vm.selfCheck() }
                        )
                    }
                }
            }
            item {
                SectionCard(stringResource(R.string.set_appearance)) {
                    Choices(
                        listOf(
                            stringResource(R.string.theme_system) to (theme == 0),
                            stringResource(R.string.theme_light) to (theme == 1),
                            stringResource(R.string.theme_dark) to (theme == 2)
                        )
                    ) { prefs.setThemeMode(it) }
                    Text(stringResource(R.string.set_language), fontWeight = FontWeight.Bold)
                    val tags = listOf("system", "en", "fr")
                    Choices(
                        listOf(
                            stringResource(R.string.lang_system) to (lang == "system"),
                            stringResource(R.string.lang_en) to (lang == "en"),
                            stringResource(R.string.lang_fr) to (lang == "fr")
                        )
                    ) {
                        prefs.setLanguage(tags[it])
                        (ctx as? Activity)?.recreate()
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun Choices(options: List<Pair<String, Boolean>>, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, opt ->
            if (opt.second) {
                Button(onClick = { onPick(i) }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text(opt.first, maxLines = 1)
                }
            } else {
                OutlinedButton(onClick = { onPick(i) }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text(opt.first, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, modifier = Modifier.weight(1f))
        OutlinedButton(
            onClick = onMinus,
            modifier = Modifier.size(48.dp),
            contentPadding = PaddingValues(0.dp)
        ) { Text("-", fontSize = 22.sp) }
        Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = onPlus,
            modifier = Modifier.size(48.dp),
            contentPadding = PaddingValues(0.dp)
        ) { Text("+", fontSize = 22.sp) }
    }
}
