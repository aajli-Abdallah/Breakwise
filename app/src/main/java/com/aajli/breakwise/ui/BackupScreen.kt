package com.aajli.breakwise.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.aajli.breakwise.R
import com.aajli.breakwise.engine.ImportState
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
fun BackupScreen(vm: MainViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val imp by vm.importState.collectAsState()
    val autos by vm.autoBackups.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.loadImport(uri)
    }
    LaunchedEffect(Unit) { vm.refreshAutoBackups() }
    val leave = { vm.clearImport(); onBack() }
    BackHandler(onBack = leave)
    val st = imp

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        LazyColumn(
            modifier = Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.backup_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = leave) { Text(stringResource(R.string.back)) }
                }
            }
            when (st) {
                is ImportState.Ready -> item {
                    ReadyCard(
                        r = st,
                        onMerge = { vm.confirmImport(false) },
                        onReplace = { vm.confirmImport(true) },
                        onCancel = { vm.clearImport() }
                    )
                }
                is ImportState.Failed -> item {
                    MessageCard(stringResource(st.reasonRes)) { vm.clearImport() }
                }
                is ImportState.Done -> item {
                    val c = st.preview
                    MessageCard(
                        stringResource(R.string.import_done) + "\n" +
                            stringResource(
                                R.string.import_sessions,
                                c.sessions.added, c.sessions.updated, c.sessions.unchanged
                            ) + "\n" +
                            stringResource(
                                R.string.import_breaks,
                                c.breaks.added, c.breaks.updated, c.breaks.unchanged
                            )
                    ) { vm.clearImport() }
                }
                null -> {}
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.backup_share_heading),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(stringResource(R.string.backup_share_hint))
                        Button(
                            onClick = { vm.shareBackup { ctx.startActivity(it) } },
                            modifier = Modifier.fillMaxWidth().height(64.dp)
                        ) { Text(stringResource(R.string.backup_share_button)) }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.backup_import_heading),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(stringResource(R.string.backup_import_hint))
                        OutlinedButton(
                            onClick = { picker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) { Text(stringResource(R.string.backup_import_button)) }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.backup_auto_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(stringResource(R.string.backup_auto_hint), style = MaterialTheme.typography.bodySmall)
            }
            if (autos.isEmpty()) {
                item { Text(stringResource(R.string.backup_auto_empty)) }
            } else {
                items(autos, key = { it.name }) { f ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                f.name.removePrefix("breakwise-auto-").removeSuffix(".json"),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { vm.loadImportFile(f) }) {
                                Text(stringResource(R.string.backup_preview_button))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageCard(text: String, onOk: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text)
            TextButton(onClick = onOk) { Text(stringResource(R.string.import_ok)) }
        }
    }
}

@Composable
private fun ReadyCard(r: ImportState.Ready, onMerge: () -> Unit, onReplace: () -> Unit, onCancel: () -> Unit) {
    val pv = r.plan.preview
    val df = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    var confirm by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.import_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(stringResource(R.string.import_from, pv.appVersion, df.format(Date(pv.exportedAt))))
            Text(stringResource(R.string.import_sessions, pv.sessions.added, pv.sessions.updated, pv.sessions.unchanged))
            Text(stringResource(R.string.import_breaks, pv.breaks.added, pv.breaks.updated, pv.breaks.unchanged))
            if (pv.exercises.added + pv.exercises.updated + pv.exercises.unchanged > 0) {
                Text(stringResource(R.string.import_exercises, pv.exercises.added, pv.exercises.updated, pv.exercises.unchanged))
            }
            if (pv.breaks.skipped > 0) Text(stringResource(R.string.import_skipped, pv.breaks.skipped))
            Button(onClick = onMerge, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.import_merge))
            }
            Text(stringResource(R.string.import_merge_hint), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = { confirm = true },
                enabled = !r.activeSession,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text(stringResource(R.string.import_replace)) }
            Text(
                if (r.activeSession) stringResource(R.string.import_replace_blocked)
                else stringResource(
                    R.string.import_replace_hint,
                    pv.currentSessions, pv.currentBreaks, pv.incomingSessions, pv.incomingBreaks
                ),
                style = MaterialTheme.typography.bodySmall
            )
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.import_replace_confirm_title)) },
            text = { Text(stringResource(R.string.import_replace_confirm_text)) },
            confirmButton = {
                TextButton(onClick = { confirm = false; onReplace() }) {
                    Text(stringResource(R.string.import_replace))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
