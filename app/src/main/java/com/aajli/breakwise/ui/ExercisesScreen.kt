package com.aajli.breakwise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aajli.breakwise.R
import com.aajli.breakwise.data.CustomExerciseEntity
import com.aajli.breakwise.data.Exercises
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.UUID

private val AREAS = listOf("eyes", "neck", "shoulders", "back", "wrists", "knees", "legs")

@Composable
private fun areaLabel(area: String): String = stringResource(
    when (area) {
        "eyes" -> R.string.area_eyes
        "neck" -> R.string.area_neck
        "shoulders" -> R.string.area_shoulders
        "wrists" -> R.string.area_wrists
        "knees" -> R.string.area_knees
        "legs" -> R.string.area_legs
        else -> R.string.area_back
    }
)

@Composable
fun ExercisesScreen(vm: MainViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val prefs = vm.prefs
    val pain by prefs.painAreas.collectAsState()
    val disabled by prefs.disabledExercises.collectAsState()
    val customs by vm.customExercises.collectAsState()
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<CustomExerciseEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val df = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val deletedMsg = stringResource(R.string.ex_deleted)
    val undoLabel = stringResource(R.string.undo)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.ex_screen_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(R.string.ex_avoid_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(stringResource(R.string.ex_avoid_hint), style = MaterialTheme.typography.bodySmall)
                        AREAS.forEach { area ->
                            val until = pain[area] ?: 0L
                            val active = until > now
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(areaLabel(area))
                                    if (active) {
                                        Text(
                                            stringResource(R.string.ex_avoid_until, df.format(Date(until))),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                Switch(
                                    checked = active,
                                    onCheckedChange = { prefs.setPain(area, it, System.currentTimeMillis()) }
                                )
                            }
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(R.string.ex_builtin_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Exercises.all.forEach { ex ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(ex.emoji, fontSize = 22.sp, modifier = Modifier.padding(end = 10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(ex.nameRes))
                                    Text(areaLabel(ex.area), style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(
                                    checked = ex.id !in disabled,
                                    onCheckedChange = { vm.setBuiltInEnabled(ex.id, it) }
                                )
                            }
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(R.string.ex_custom_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (customs.isEmpty()) Text(stringResource(R.string.ex_custom_empty))
                        customs.forEach { c ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable { editing = c }) {
                                    Text(c.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        areaLabel(c.area) + " · " + stringResource(R.string.ex_seconds, c.seconds),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Switch(
                                    checked = c.enabled,
                                    onCheckedChange = { vm.saveCustom(c.copy(enabled = it, updatedAt = System.currentTimeMillis())) }
                                )
                                TextButton(onClick = {
                                    vm.deleteCustom(c)
                                    scope.launch {
                                        val r = snack.showSnackbar(
                                            message = deletedMsg,
                                            actionLabel = undoLabel,
                                            duration = SnackbarDuration.Short
                                        )
                                        if (r == SnackbarResult.ActionPerformed) vm.saveCustom(c)
                                    }
                                }) { Text(stringResource(R.string.delete)) }
                            }
                        }
                        Button(
                            onClick = { adding = true },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) { Text(stringResource(R.string.ex_add)) }
                    }
                }
            }
        }
    }

    if (adding || editing != null) {
        ExerciseDialog(
            initial = editing,
            onDismiss = { adding = false; editing = null },
            onSave = { vm.saveCustom(it); adding = false; editing = null }
        )
    }
}

@Composable
private fun ExerciseDialog(initial: CustomExerciseEntity?, onDismiss: () -> Unit, onSave: (CustomExerciseEntity) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var steps by remember { mutableStateOf(initial?.steps ?: "") }
    var area by remember { mutableStateOf(initial?.area ?: "back") }
    var seconds by remember { mutableStateOf(initial?.seconds ?: 60) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.ex_add_title else R.string.ex_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.ex_field_name)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = steps,
                    onValueChange = { steps = it },
                    label = { Text(stringResource(R.string.ex_field_steps)) },
                    minLines = 2
                )
                OutlinedButton(onClick = { area = AREAS[(AREAS.indexOf(area) + 1) % AREAS.size] }) {
                    Text(stringResource(R.string.ex_field_area, areaLabel(area)))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { seconds = (seconds - 15).coerceAtLeast(30) },
                        modifier = Modifier.size(48.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text("-", fontSize = 22.sp) }
                    Text(stringResource(R.string.ex_seconds, seconds), fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { seconds = (seconds + 15).coerceAtMost(120) },
                        modifier = Modifier.size(48.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text("+", fontSize = 22.sp) }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && steps.isNotBlank(),
                onClick = {
                    onSave(
                        CustomExerciseEntity(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            steps = steps.trim(),
                            area = area,
                            seconds = seconds,
                            enabled = initial?.enabled ?: true,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
