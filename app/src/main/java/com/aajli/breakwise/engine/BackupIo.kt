package com.aajli.breakwise.engine

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.aajli.breakwise.BuildConfig
import com.aajli.breakwise.R
import com.aajli.breakwise.data.AppDb
import com.aajli.breakwise.data.BackupData
import com.aajli.breakwise.data.BackupPlanner
import com.aajli.breakwise.data.BackupSettings
import com.aajli.breakwise.data.BreakEventEntity
import com.aajli.breakwise.data.CustomExerciseEntity
import com.aajli.breakwise.data.ImportPlan
import com.aajli.breakwise.data.ImportPreview
import com.aajli.breakwise.data.SessionEntity
import com.aajli.breakwise.data.VersionCompare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

sealed class ImportState {
    data class Ready(
        val source: String,
        val plan: ImportPlan,
        val settings: BackupSettings?,
        val activeSession: Boolean
    ) : ImportState()

    data class Failed(val reasonRes: Int) : ImportState()
    data class Done(val preview: ImportPreview, val replace: Boolean) : ImportState()
}

/**
 * Backup upgrades: each step brings files older than its version up to that version's format.
 * Add a step whenever the JSON format changes; old backups must always stay importable.
 */
object BackupUpgrades {
    private val steps: List<Pair<String, (JSONObject) -> Unit>> = emptyList()

    fun upgrade(root: JSONObject, fromVersion: String) {
        for ((version, transform) in steps) {
            if (VersionCompare.compare(fromVersion, version) < 0) transform(root)
        }
    }
}

object BackupIo {
    private const val TAG = "BackupIo"
    private const val APP = "Breakwise"
    private const val FORMAT = 1
    /** Version assumed when a file has no appVersion (1.5.0 is the first version that exports). */
    const val DEFAULT_VERSION = "1.5.0"
    private const val AUTO_PREFIX = "breakwise-auto-"
    private const val KEEP_AUTO = 7

    // ---------- export ----------

    suspend fun buildJson(ctx: Context): String = withContext(Dispatchers.IO) {
        val app = ctx.applicationContext
        val db = AppDb.get(app)
        val p = AppPrefs.get(app)
        val root = JSONObject()
        root.put("app", APP)
        root.put("format", FORMAT)
        root.put("appVersion", BuildConfig.VERSION_NAME)
        root.put("exportedAt", System.currentTimeMillis())
        root.put(
            "settings",
            JSONObject().apply {
                put("intervalMin", p.intervalMin.value)
                put("eyeEnabled", p.eyeEnabled.value)
                put("eyeIntervalMin", p.eyeIntervalMin.value)
                put("quietEnabled", p.quietEnabled.value)
                put("quietStartMin", p.quietStartMin.value)
                put("quietEndMin", p.quietEndMin.value)
                put("themeMode", p.themeMode.value)
                put("language", p.language.value)
                put("disabledExercises", JSONArray(p.disabledExercises.value.toList()))
                put("longEnabled", p.longEnabled.value)
                put("longIntervalMin", p.longIntervalMin.value)
                put("hydrationEnabled", p.hydrationEnabled.value)
                put("longDayEnabled", p.longDayEnabled.value)
                put("longDayHours", p.longDayHours.value)
            }
        )
        val sa = JSONArray()
        for (s in db.sessions().allOnce()) {
            sa.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("startedAt", s.startedAt)
                    put("endedAt", s.endedAt ?: JSONObject.NULL)
                    put("profile", s.profile)
                    put("updatedAt", s.updatedAt)
                }
            )
        }
        val ba = JSONArray()
        for (b in db.breaks().allOnce()) {
            ba.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("sessionId", b.sessionId)
                    put("tier", b.tier)
                    put("plannedAt", b.plannedAt)
                    put("outcome", b.outcome)
                    put("exerciseName", b.exerciseName)
                    put("durationSec", b.durationSec)
                    put("updatedAt", b.updatedAt)
                }
            )
        }
        root.put("sessions", sa)
        root.put("breakEvents", ba)
        val ea = JSONArray()
        for (e in db.exercises().allOnce()) {
            ea.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("name", e.name)
                    put("steps", e.steps)
                    put("area", e.area)
                    put("seconds", e.seconds)
                    put("enabled", e.enabled)
                    put("updatedAt", e.updatedAt)
                }
            )
        }
        root.put("customExercises", ea)
        root.toString(1)
    }

    suspend fun shareIntent(ctx: Context): Intent {
        val app = ctx.applicationContext
        val json = buildJson(app)
        val f = withContext(Dispatchers.IO) {
            val dir = File(app.cacheDir, "backups").apply { mkdirs() }
            File(dir, "breakwise-${LocalDate.now()}.json").also { it.writeText(json) }
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", f)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        AppPrefs.get(app).setLastShareAt(System.currentTimeMillis())
        return Intent.createChooser(send, Locales.localized(app).getString(R.string.backup_share_title))
    }

    // ---------- automatic local backups ----------

    private fun autoDir(app: Context): File =
        File(app.getExternalFilesDir(null) ?: app.filesDir, "backups").apply { mkdirs() }

    fun listAutoBackups(ctx: Context): List<File> =
        autoDir(ctx.applicationContext).listFiles { f -> f.name.startsWith(AUTO_PREFIX) }
            ?.sortedByDescending { it.name } ?: emptyList()

    /** Once a day at app open (force = false), and again at the end of every session (force = true). */
    suspend fun autoBackup(ctx: Context, force: Boolean) {
        withContext(Dispatchers.IO) {
            val app = ctx.applicationContext
            val p = AppPrefs.get(app)
            val today = LocalDate.now().toString()
            if (!force && p.lastAutoBackupDate() == today) return@withContext
            if (AppDb.get(app).sessions().allOnce().isEmpty()) return@withContext
            try {
                val dir = autoDir(app)
                File(dir, "$AUTO_PREFIX$today.json").writeText(buildJson(app))
                p.setLastAutoBackupDate(today)
                dir.listFiles { f -> f.name.startsWith(AUTO_PREFIX) }
                    ?.sortedByDescending { it.name }?.drop(KEEP_AUTO)?.forEach { it.delete() }
            } catch (e: Exception) {
                Log.w(TAG, "Automatic backup failed", e)
            }
        }
    }

    // ---------- import ----------

    private fun decode(text: String): BackupData {
        val root = JSONObject(text)
        require(root.optString("app") == APP) { "not a Breakwise backup" }
        val version = root.optString("appVersion", "").ifBlank { DEFAULT_VERSION }
        BackupUpgrades.upgrade(root, version)
        val settings = root.optJSONObject("settings")?.let { o ->
            BackupSettings(
                intervalMin = o.optInt("intervalMin", AppPrefs.DEFAULT_INTERVAL_MIN),
                eyeEnabled = o.optBoolean("eyeEnabled", true),
                eyeIntervalMin = o.optInt("eyeIntervalMin", AppPrefs.DEFAULT_EYE_INTERVAL_MIN),
                quietEnabled = o.optBoolean("quietEnabled", false),
                quietStartMin = o.optInt("quietStartMin", 22 * 60),
                quietEndMin = o.optInt("quietEndMin", 7 * 60),
                themeMode = o.optInt("themeMode", 0),
                language = o.optString("language", "system"),
                disabledExercises = o.optJSONArray("disabledExercises")?.let { a ->
                    (0 until a.length()).map { a.getString(it) }
                } ?: emptyList(),
                longEnabled = o.optBoolean("longEnabled", true),
                longIntervalMin = o.optInt("longIntervalMin", 120),
                hydrationEnabled = o.optBoolean("hydrationEnabled", true),
                longDayEnabled = o.optBoolean("longDayEnabled", true),
                longDayHours = o.optInt("longDayHours", 10)
            )
        }
        val sessions = ArrayList<SessionEntity>()
        val sa = root.optJSONArray("sessions") ?: JSONArray()
        for (i in 0 until sa.length()) {
            val o = sa.getJSONObject(i)
            sessions.add(
                SessionEntity(
                    id = o.getString("id"),
                    startedAt = o.getLong("startedAt"),
                    endedAt = if (o.isNull("endedAt")) null else o.getLong("endedAt"),
                    profile = o.optString("profile", "standard"),
                    updatedAt = o.getLong("updatedAt")
                )
            )
        }
        val breaks = ArrayList<BreakEventEntity>()
        val ba = root.optJSONArray("breakEvents") ?: JSONArray()
        for (i in 0 until ba.length()) {
            val o = ba.getJSONObject(i)
            breaks.add(
                BreakEventEntity(
                    id = o.getString("id"),
                    sessionId = o.getString("sessionId"),
                    tier = o.optString("tier", "MOVEMENT"),
                    plannedAt = o.getLong("plannedAt"),
                    outcome = o.getString("outcome"),
                    exerciseName = o.optString("exerciseName", ""),
                    durationSec = o.optInt("durationSec", 60),
                    updatedAt = o.getLong("updatedAt")
                )
            )
        }
        val exercises = ArrayList<CustomExerciseEntity>()
        val xa = root.optJSONArray("customExercises") ?: JSONArray()
        for (i in 0 until xa.length()) {
            val o = xa.getJSONObject(i)
            exercises.add(
                CustomExerciseEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    steps = o.optString("steps", ""),
                    area = o.optString("area", "back"),
                    seconds = o.optInt("seconds", 60),
                    enabled = o.optBoolean("enabled", true),
                    updatedAt = o.getLong("updatedAt")
                )
            )
        }
        return BackupData(version, root.optLong("exportedAt", 0L), settings, sessions, breaks, exercises)
    }

    suspend fun loadFromText(ctx: Context, text: String, source: String): ImportState =
        withContext(Dispatchers.IO) {
            val data = try {
                decode(text)
            } catch (e: Exception) {
                return@withContext ImportState.Failed(R.string.import_err_invalid)
            }
            if (VersionCompare.compare(data.appVersion, BuildConfig.VERSION_NAME) > 0) {
                return@withContext ImportState.Failed(R.string.import_err_newer)
            }
            val db = AppDb.get(ctx.applicationContext)
            val plan = BackupPlanner.plan(db.sessions().allOnce(), db.breaks().allOnce(), data, db.exercises().allOnce())
            ImportState.Ready(source, plan, data.settings, db.sessions().activeOnce() != null)
        }

    suspend fun loadFromUri(ctx: Context, uri: Uri): ImportState {
        val text = try {
            withContext(Dispatchers.IO) {
                ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            }
        } catch (e: Exception) {
            null
        } ?: return ImportState.Failed(R.string.import_err_read)
        return loadFromText(ctx, text, uri.lastPathSegment ?: "")
    }

    suspend fun loadFromFile(ctx: Context, f: File): ImportState {
        val text = try {
            withContext(Dispatchers.IO) { f.readText() }
        } catch (e: Exception) {
            return ImportState.Failed(R.string.import_err_read)
        }
        return loadFromText(ctx, text, f.name)
    }

    /** Applies a previewed import. Replace is refused while a session is running. */
    suspend fun apply(ctx: Context, ready: ImportState.Ready, replace: Boolean) {
        val app = ctx.applicationContext
        withContext(Dispatchers.IO) {
            val db = AppDb.get(app)
            if (replace && db.sessions().activeOnce() != null) return@withContext
            val plan = ready.plan
            db.withTransaction {
                if (replace) {
                    db.breaks().deleteAll()
                    db.sessions().deleteAll()
                    db.exercises().deleteAll()
                    db.sessions().upsertAll(plan.replaceSessions)
                    db.breaks().upsertAll(plan.replaceBreaks)
                    db.exercises().upsertAll(plan.replaceExercises)
                } else {
                    db.sessions().upsertAll(plan.mergeSessions)
                    db.breaks().upsertAll(plan.mergeBreaks)
                    db.exercises().upsertAll(plan.mergeExercises)
                }
            }
            if (replace) {
                ready.settings?.let { s ->
                    val p = AppPrefs.get(app)
                    p.setIntervalMin(s.intervalMin)
                    p.setEyeEnabled(s.eyeEnabled)
                    p.setEyeIntervalMin(s.eyeIntervalMin)
                    p.setQuietEnabled(s.quietEnabled)
                    p.setQuietStartMin(s.quietStartMin)
                    p.setQuietEndMin(s.quietEndMin)
                    p.setThemeMode(s.themeMode)
                    p.setLanguage(s.language)
                    p.setDisabledExercises(s.disabledExercises.toSet())
                    p.setLongEnabled(s.longEnabled)
                    p.setLongIntervalMin(s.longIntervalMin)
                    p.setHydrationEnabled(s.hydrationEnabled)
                    p.setLongDayEnabled(s.longDayEnabled)
                    p.setLongDayHours(s.longDayHours)
                }
            }
        }
        BreakEngine.restore(app)
    }
}
