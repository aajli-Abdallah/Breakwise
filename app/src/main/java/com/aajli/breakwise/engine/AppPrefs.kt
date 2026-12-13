package com.aajli.breakwise.engine

import android.content.Context
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Settings and timer state. One instance per process, shared by UI, service and receivers. */
class AppPrefs private constructor(ctx: Context) {
    private val sp = ctx.getSharedPreferences("breakwise", Context.MODE_PRIVATE)

    private val _intervalMin = MutableStateFlow(sp.getInt(K_INTERVAL, DEFAULT_INTERVAL_MIN))
    private val _eyeIntervalMin = MutableStateFlow(sp.getInt(K_EYE_INT, DEFAULT_EYE_INTERVAL_MIN))
    private val _eyeEnabled = MutableStateFlow(sp.getBoolean(K_EYE, true))
    private val _quietEnabled = MutableStateFlow(sp.getBoolean(K_QUIET, false))
    private val _quietStartMin = MutableStateFlow(sp.getInt(K_QSTART, 22 * 60))
    private val _quietEndMin = MutableStateFlow(sp.getInt(K_QEND, 7 * 60))
    private val _themeMode = MutableStateFlow(sp.getInt(K_THEME, 0))
    private val _language = MutableStateFlow(sp.getString(K_LANG, "system") ?: "system")
    private val _nextBreakAt = MutableStateFlow(sp.getLong(K_NEXT, 0L))
    private val _nextMoveAt = MutableStateFlow(sp.getLong(K_NEXT_MOVE, 0L))
    private val _nextEyeAt = MutableStateFlow(sp.getLong(K_NEXT_EYE, 0L))
    private val _sessionStart = MutableStateFlow(sp.getLong(K_START, 0L))
    private val _pausedAt = MutableStateFlow(sp.getLong(K_PAUSED, 0L))
    private val _snoozeCount = MutableStateFlow(sp.getInt(K_SNOOZE, 0))
    private val _escalation = MutableStateFlow(sp.getInt(K_ESC, 0))
    private val _lastShareAt = MutableStateFlow(sp.getLong(K_SHARE, 0L))
    private val _disabledExercises = MutableStateFlow(sp.getStringSet(K_DISABLED, emptySet())?.toSet() ?: emptySet())
    private val _painAreas = MutableStateFlow(parseMap(sp.getStringSet(K_PAIN, emptySet())))
    private val _currentExerciseId = MutableStateFlow(sp.getString(K_CUR_EX, "") ?: "")
    private val _longEnabled = MutableStateFlow(sp.getBoolean(K_LONG, true))
    private val _longIntervalMin = MutableStateFlow(sp.getInt(K_LONG_INT, 120))
    private val _nextLongAt = MutableStateFlow(sp.getLong(K_NEXT_LONG, 0L))
    private val _hydrationEnabled = MutableStateFlow(sp.getBoolean(K_HYDRATION, true))
    private val _water = MutableStateFlow(readWater())
    private val _longDayEnabled = MutableStateFlow(sp.getBoolean(K_LONGDAY, true))
    private val _longDayHours = MutableStateFlow(sp.getInt(K_LONGDAY_H, 10))
    private val _longDayNotified = MutableStateFlow(sp.getBoolean(K_LONGDAY_N, false))

    val intervalMin: StateFlow<Int> = _intervalMin
    val eyeIntervalMin: StateFlow<Int> = _eyeIntervalMin
    val eyeEnabled: StateFlow<Boolean> = _eyeEnabled
    val quietEnabled: StateFlow<Boolean> = _quietEnabled
    val quietStartMin: StateFlow<Int> = _quietStartMin
    val quietEndMin: StateFlow<Int> = _quietEndMin
    /** 0 = system, 1 = light, 2 = dark */
    val themeMode: StateFlow<Int> = _themeMode
    /** "system", "en" or "fr" */
    val language: StateFlow<String> = _language
    /** Time of the soonest alarm (movement or eye, after quiet hours). 0 = none. */
    val nextBreakAt: StateFlow<Long> = _nextBreakAt
    val nextMoveAt: StateFlow<Long> = _nextMoveAt
    val nextEyeAt: StateFlow<Long> = _nextEyeAt
    val sessionStart: StateFlow<Long> = _sessionStart
    /** 0 = not paused */
    val pausedAt: StateFlow<Long> = _pausedAt
    val snoozeCount: StateFlow<Int> = _snoozeCount
    val escalation: StateFlow<Int> = _escalation
    /** Last time a backup was handed to the share sheet. 0 = never. */
    val lastShareAt: StateFlow<Long> = _lastShareAt
    /** Built-in exercise ids switched off by the user. */
    val disabledExercises: StateFlow<Set<String>> = _disabledExercises
    /** Area -> time when the pain flag expires. */
    val painAreas: StateFlow<Map<String, Long>> = _painAreas
    val currentExerciseId: StateFlow<String> = _currentExerciseId
    val longEnabled: StateFlow<Boolean> = _longEnabled
    val longIntervalMin: StateFlow<Int> = _longIntervalMin
    val nextLongAt: StateFlow<Long> = _nextLongAt
    val hydrationEnabled: StateFlow<Boolean> = _hydrationEnabled
    /** Glasses of water today (0 after midnight once refreshed). */
    val waterToday: StateFlow<Int> = _water
    val longDayEnabled: StateFlow<Boolean> = _longDayEnabled
    val longDayHours: StateFlow<Int> = _longDayHours
    /** True once this session's long-day alert was shown. */
    val longDayNotified: StateFlow<Boolean> = _longDayNotified

    fun setIntervalMin(v: Int) {
        val c = v.coerceIn(MIN_INTERVAL_MIN, MAX_INTERVAL_MIN)
        sp.edit().putInt(K_INTERVAL, c).apply(); _intervalMin.value = c
    }
    fun setEyeIntervalMin(v: Int) {
        val c = v.coerceIn(MIN_EYE_INTERVAL_MIN, MAX_EYE_INTERVAL_MIN)
        sp.edit().putInt(K_EYE_INT, c).apply(); _eyeIntervalMin.value = c
    }
    fun setEyeEnabled(v: Boolean) { sp.edit().putBoolean(K_EYE, v).apply(); _eyeEnabled.value = v }
    fun setQuietEnabled(v: Boolean) { sp.edit().putBoolean(K_QUIET, v).apply(); _quietEnabled.value = v }
    fun setQuietStartMin(v: Int) { sp.edit().putInt(K_QSTART, v).apply(); _quietStartMin.value = v }
    fun setQuietEndMin(v: Int) { sp.edit().putInt(K_QEND, v).apply(); _quietEndMin.value = v }
    fun setThemeMode(v: Int) { sp.edit().putInt(K_THEME, v).apply(); _themeMode.value = v }
    fun setLanguage(v: String) { sp.edit().putString(K_LANG, v).apply(); _language.value = v }
    fun setNextBreakAt(v: Long) { sp.edit().putLong(K_NEXT, v).apply(); _nextBreakAt.value = v }
    fun setNextMoveAt(v: Long) { sp.edit().putLong(K_NEXT_MOVE, v).apply(); _nextMoveAt.value = v }
    fun setNextEyeAt(v: Long) { sp.edit().putLong(K_NEXT_EYE, v).apply(); _nextEyeAt.value = v }
    fun setSessionStart(v: Long) { sp.edit().putLong(K_START, v).apply(); _sessionStart.value = v }
    fun setPausedAt(v: Long) { sp.edit().putLong(K_PAUSED, v).apply(); _pausedAt.value = v }
    fun setSnoozeCount(v: Int) { sp.edit().putInt(K_SNOOZE, v).apply(); _snoozeCount.value = v }
    fun setEscalation(v: Int) { sp.edit().putInt(K_ESC, v).apply(); _escalation.value = v }

    fun setLastShareAt(v: Long) { sp.edit().putLong(K_SHARE, v).apply(); _lastShareAt.value = v }
    fun lastAutoBackupDate(): String = sp.getString(K_AUTO_DATE, "") ?: ""
    fun setLastAutoBackupDate(v: String) { sp.edit().putString(K_AUTO_DATE, v).apply() }

    fun setDisabledExercises(v: Set<String>) {
        sp.edit().putStringSet(K_DISABLED, HashSet(v)).apply()
        _disabledExercises.value = v.toSet()
    }
    fun setBuiltInEnabled(id: String, on: Boolean) {
        setDisabledExercises(if (on) _disabledExercises.value - id else _disabledExercises.value + id)
    }
    fun setPain(area: String, on: Boolean, now: Long) {
        val m = _painAreas.value.toMutableMap()
        if (on) m[area] = now + PAIN_DAYS * 86_400_000L else m.remove(area)
        sp.edit().putStringSet(K_PAIN, m.map { "${it.key}=${it.value}" }.toHashSet()).apply()
        _painAreas.value = m
    }
    fun activePainAreas(now: Long): Set<String> = _painAreas.value.filter { it.value > now }.keys
    fun setCurrentExerciseId(v: String) { sp.edit().putString(K_CUR_EX, v).apply(); _currentExerciseId.value = v }
    fun lastShownMap(): Map<String, Long> = parseMap(sp.getStringSet(K_SHOWN, emptySet()))
    fun markShown(id: String, ts: Long) {
        val m = lastShownMap().toMutableMap()
        m[id] = ts
        sp.edit().putStringSet(K_SHOWN, m.map { "${it.key}=${it.value}" }.toHashSet()).apply()
    }

    fun setLongEnabled(v: Boolean) { sp.edit().putBoolean(K_LONG, v).apply(); _longEnabled.value = v }
    fun setLongIntervalMin(v: Int) {
        val c = v.coerceIn(60, 240)
        sp.edit().putInt(K_LONG_INT, c).apply(); _longIntervalMin.value = c
    }
    fun setNextLongAt(v: Long) { sp.edit().putLong(K_NEXT_LONG, v).apply(); _nextLongAt.value = v }
    fun setHydrationEnabled(v: Boolean) { sp.edit().putBoolean(K_HYDRATION, v).apply(); _hydrationEnabled.value = v }
    fun refreshWater() { _water.value = readWater() }
    fun addWater(delta: Int) {
        val c = (readWater() + delta).coerceIn(0, 30)
        sp.edit().putString(K_WATER_DATE, LocalDate.now().toString()).putInt(K_WATER, c).apply()
        _water.value = c
    }
    private fun readWater(): Int =
        if (sp.getString(K_WATER_DATE, "") == LocalDate.now().toString()) sp.getInt(K_WATER, 0) else 0
    fun setLongDayEnabled(v: Boolean) { sp.edit().putBoolean(K_LONGDAY, v).apply(); _longDayEnabled.value = v }
    fun setLongDayHours(v: Int) {
        val c = v.coerceIn(6, 14)
        sp.edit().putInt(K_LONGDAY_H, c).apply(); _longDayHours.value = c
    }
    fun setLongDayNotified(v: Boolean) { sp.edit().putBoolean(K_LONGDAY_N, v).apply(); _longDayNotified.value = v }

    fun applyProfile(name: String) {
        when (name) {
            "gentle" -> { setIntervalMin(60); setEyeIntervalMin(20) }
            "standard" -> { setIntervalMin(40); setEyeIntervalMin(20) }
            "strict" -> { setIntervalMin(30); setEyeIntervalMin(20) }
        }
    }

    companion object {
        const val DEFAULT_INTERVAL_MIN = 40
        const val MIN_INTERVAL_MIN = 15
        const val MAX_INTERVAL_MIN = 90
        const val DEFAULT_EYE_INTERVAL_MIN = 20
        const val MIN_EYE_INTERVAL_MIN = 10
        const val MAX_EYE_INTERVAL_MIN = 40
        private const val K_INTERVAL = "interval_min"
        private const val K_EYE_INT = "eye_interval_min"
        private const val K_EYE = "eye_enabled"
        private const val K_QUIET = "quiet_enabled"
        private const val K_QSTART = "quiet_start_min"
        private const val K_QEND = "quiet_end_min"
        private const val K_THEME = "theme_mode"
        private const val K_LANG = "language"
        private const val K_NEXT = "next_break_at"
        private const val K_NEXT_MOVE = "next_move_at"
        private const val K_NEXT_EYE = "next_eye_at"
        private const val K_START = "session_start"
        private const val K_PAUSED = "paused_at"
        private const val K_SNOOZE = "snooze_count"
        private const val K_ESC = "escalation"
        private const val K_SHARE = "last_share_at"
        private const val K_AUTO_DATE = "last_auto_backup_date"
        private const val K_DISABLED = "disabled_exercises"
        private const val K_PAIN = "pain_areas"
        private const val K_CUR_EX = "current_exercise_id"
        private const val K_SHOWN = "exercise_last_shown"
        const val PAIN_DAYS = 7
        private const val K_LONG = "long_enabled"
        private const val K_LONG_INT = "long_interval_min"
        private const val K_NEXT_LONG = "next_long_at"
        private const val K_HYDRATION = "hydration_enabled"
        private const val K_WATER_DATE = "water_date"
        private const val K_WATER = "water_count"
        private const val K_LONGDAY = "longday_enabled"
        private const val K_LONGDAY_H = "longday_hours"
        private const val K_LONGDAY_N = "longday_notified"

        private fun parseMap(set: Set<String>?): Map<String, Long> =
            set.orEmpty().mapNotNull { e ->
                val i = e.lastIndexOf('=')
                if (i <= 0) null else e.substring(0, i) to (e.substring(i + 1).toLongOrNull() ?: 0L)
            }.toMap()

        fun profileOf(move: Int, eye: Int): String = when {
            eye != 20 -> "custom"
            move == 60 -> "gentle"
            move == 40 -> "standard"
            move == 30 -> "strict"
            else -> "custom"
        }

        @Volatile
        private var instance: AppPrefs? = null

        fun get(ctx: Context): AppPrefs = instance ?: synchronized(this) {
            instance ?: AppPrefs(ctx.applicationContext).also { instance = it }
        }
    }
}
