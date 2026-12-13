package com.aajli.breakwise.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aajli.breakwise.data.AppDb
import com.aajli.breakwise.data.BreakEventEntity
import com.aajli.breakwise.data.CustomExerciseEntity
import com.aajli.breakwise.data.Exercise
import com.aajli.breakwise.data.Exercises
import com.aajli.breakwise.data.toExercise
import com.aajli.breakwise.data.Outcome
import com.aajli.breakwise.data.SessionEntity
import com.aajli.breakwise.data.SessionSummary
import com.aajli.breakwise.data.StatsCalc
import com.aajli.breakwise.data.StatsResult
import com.aajli.breakwise.engine.AppPrefs
import com.aajli.breakwise.engine.BackupIo
import com.aajli.breakwise.engine.BreakEngine
import com.aajli.breakwise.engine.ImportState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.ZoneId

class MainViewModel(private val app: Application) : AndroidViewModel(app) {
    private val db = AppDb.get(app)
    val prefs = AppPrefs.get(app)

    val activeSession: StateFlow<SessionEntity?> =
        db.sessions().activeFlow().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val pendingBreak: StateFlow<BreakEventEntity?> =
        db.breaks().pendingFlow().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val history: StateFlow<List<SessionSummary>> =
        db.sessions().summaries().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val stats: StateFlow<StatsResult?> =
        combine(db.sessions().allFlow(), db.breaks().allFlow()) { s, b ->
            StatsCalc.compute(s, b, System.currentTimeMillis(), ZoneId.systemDefault())
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val intervalMin: StateFlow<Int> = prefs.intervalMin
    val nextBreakAt: StateFlow<Long> = prefs.nextBreakAt
    val snoozeCount: StateFlow<Int> = prefs.snoozeCount
    val eyeEnabled: StateFlow<Boolean> = prefs.eyeEnabled
    val pausedAt: StateFlow<Long> = prefs.pausedAt

    val customExercises: StateFlow<List<CustomExerciseEntity>> =
        db.exercises().allFlow().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val currentExercise: StateFlow<Exercise?> =
        combine(prefs.currentExerciseId, customExercises) { id, list ->
            Exercises.find(id) ?: list.firstOrNull { it.id == id }?.toExercise()
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun saveCustom(e: CustomExerciseEntity) { viewModelScope.launch { db.exercises().upsert(e) } }
    fun deleteCustom(e: CustomExerciseEntity) { viewModelScope.launch { db.exercises().delete(e) } }
    fun setBuiltInEnabled(id: String, on: Boolean) = prefs.setBuiltInEnabled(id, on)
    fun addWater(delta: Int) = prefs.addWater(delta)
    fun setLongEnabled(on: Boolean) { viewModelScope.launch { BreakEngine.setLongEnabled(app, on) } }
    fun flagPain(area: String) = prefs.setPain(area, true, System.currentTimeMillis())

    private val _import = MutableStateFlow<ImportState?>(null)
    val importState: StateFlow<ImportState?> = _import
    val autoBackups = MutableStateFlow<List<File>>(emptyList())

    fun refreshAutoBackups() { autoBackups.value = BackupIo.listAutoBackups(app) }
    fun shareBackup(onIntent: (Intent) -> Unit) { viewModelScope.launch { onIntent(BackupIo.shareIntent(app)) } }
    fun loadImport(uri: Uri) { viewModelScope.launch { _import.value = BackupIo.loadFromUri(app, uri) } }
    fun loadImportFile(f: File) { viewModelScope.launch { _import.value = BackupIo.loadFromFile(app, f) } }
    fun confirmImport(replace: Boolean) {
        val r = _import.value as? ImportState.Ready ?: return
        viewModelScope.launch {
            BackupIo.apply(app, r, replace)
            _import.value = ImportState.Done(r.plan.preview, replace)
            refreshAutoBackups()
        }
    }
    fun clearImport() { _import.value = null }

    fun startSession() { viewModelScope.launch { BreakEngine.startSession(app) } }
    fun stopSession() { viewModelScope.launch { BreakEngine.stopSession(app) } }
    fun breakDone() { viewModelScope.launch { BreakEngine.resolve(app, Outcome.DONE) } }
    fun breakSnooze() { viewModelScope.launch { BreakEngine.resolve(app, Outcome.SNOOZED) } }
    fun breakSkip() { viewModelScope.launch { BreakEngine.resolve(app, Outcome.SKIPPED) } }
    fun setInterval(minutes: Int) = prefs.setIntervalMin(minutes)
    fun setEyeEnabled(on: Boolean) { viewModelScope.launch { BreakEngine.setEyeEnabled(app, on) } }
    fun pause() { viewModelScope.launch { BreakEngine.pause(app) } }
    fun resume() { viewModelScope.launch { BreakEngine.resume(app) } }
    fun selfCheck() {
        prefs.refreshWater()
        viewModelScope.launch { BreakEngine.restore(app) }
        viewModelScope.launch { BackupIo.autoBackup(app, force = false) }
    }
}
