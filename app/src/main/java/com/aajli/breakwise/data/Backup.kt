package com.aajli.breakwise.data

/** Pure backup logic (no Android, no JSON): version compare and merge planning. */

data class BackupSettings(
    val intervalMin: Int,
    val eyeEnabled: Boolean,
    val eyeIntervalMin: Int,
    val quietEnabled: Boolean,
    val quietStartMin: Int,
    val quietEndMin: Int,
    val themeMode: Int,
    val language: String,
    val disabledExercises: List<String> = emptyList(),
    val longEnabled: Boolean = true,
    val longIntervalMin: Int = 120,
    val hydrationEnabled: Boolean = true,
    val longDayEnabled: Boolean = true,
    val longDayHours: Int = 10
)

data class BackupData(
    val appVersion: String,
    val exportedAt: Long,
    val settings: BackupSettings?,
    val sessions: List<SessionEntity>,
    val breaks: List<BreakEventEntity>,
    val exercises: List<CustomExerciseEntity> = emptyList()
)

data class Counts(val added: Int = 0, val updated: Int = 0, val unchanged: Int = 0, val skipped: Int = 0)

data class ImportPreview(
    val appVersion: String,
    val exportedAt: Long,
    val sessions: Counts,
    val breaks: Counts,
    val currentSessions: Int,
    val currentBreaks: Int,
    val incomingSessions: Int,
    val incomingBreaks: Int,
    val exercises: Counts = Counts()
)

data class ImportPlan(
    val mergeSessions: List<SessionEntity>,
    val mergeBreaks: List<BreakEventEntity>,
    val replaceSessions: List<SessionEntity>,
    val replaceBreaks: List<BreakEventEntity>,
    val preview: ImportPreview,
    val mergeExercises: List<CustomExerciseEntity> = emptyList(),
    val replaceExercises: List<CustomExerciseEntity> = emptyList()
)

object VersionCompare {
    /** "1.4.01" is read as 1.4.1. Returns <0, 0 or >0. */
    fun compare(a: String, b: String): Int {
        val pa = parts(a)
        val pb = parts(b)
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun parts(v: String): List<Int> =
        v.trim().split('.').map { p -> p.filter { it.isDigit() }.toIntOrNull() ?: 0 }
}

/**
 * Merge rules (decided before writing import code):
 * - Sessions and breaks match by id. The row with the newer updatedAt wins; a tie keeps the current row.
 * - A break whose session is neither in the backup nor on the phone is skipped.
 * - A running session in a backup is closed at the export time. A pending break becomes MISSED.
 * - Settings are applied only by Replace.
 */
object BackupPlanner {
    fun plan(
        existingS: List<SessionEntity>,
        existingB: List<BreakEventEntity>,
        data: BackupData,
        existingE: List<CustomExerciseEntity> = emptyList()
    ): ImportPlan {
        val inS = data.sessions.map { s ->
            if (s.endedAt == null) s.copy(endedAt = maxOf(data.exportedAt, s.startedAt)) else s
        }
        val inB = data.breaks.map { b ->
            if (b.outcome == Outcome.PENDING) b.copy(outcome = Outcome.MISSED) else b
        }
        val inSIds = inS.map { it.id }.toSet()
        val exS = existingS.associateBy { it.id }
        val exB = existingB.associateBy { it.id }
        val validIds = inSIds + exS.keys

        val mergeS = ArrayList<SessionEntity>()
        var sAdded = 0
        var sUpdated = 0
        var sSame = 0
        for (s in inS) {
            val cur = exS[s.id]
            if (cur == null) { mergeS.add(s); sAdded++ }
            else if (s.updatedAt > cur.updatedAt) { mergeS.add(s); sUpdated++ }
            else sSame++
        }

        val mergeB = ArrayList<BreakEventEntity>()
        var bAdded = 0
        var bUpdated = 0
        var bSame = 0
        var bSkipped = 0
        for (b in inB) {
            if (b.sessionId !in validIds) { bSkipped++; continue }
            val cur = exB[b.id]
            if (cur == null) { mergeB.add(b); bAdded++ }
            else if (b.updatedAt > cur.updatedAt) { mergeB.add(b); bUpdated++ }
            else bSame++
        }

        val exE = existingE.associateBy { it.id }
        val mergeE = ArrayList<CustomExerciseEntity>()
        var eAdded = 0
        var eUpdated = 0
        var eSame = 0
        for (e in data.exercises) {
            val cur = exE[e.id]
            if (cur == null) { mergeE.add(e); eAdded++ }
            else if (e.updatedAt > cur.updatedAt) { mergeE.add(e); eUpdated++ }
            else eSame++
        }

        val replaceB = inB.filter { it.sessionId in inSIds }
        return ImportPlan(
            mergeSessions = mergeS,
            mergeBreaks = mergeB,
            replaceSessions = inS,
            replaceBreaks = replaceB,
            mergeExercises = mergeE,
            replaceExercises = data.exercises,
            preview = ImportPreview(
                appVersion = data.appVersion,
                exportedAt = data.exportedAt,
                sessions = Counts(sAdded, sUpdated, sSame, 0),
                breaks = Counts(bAdded, bUpdated, bSame, bSkipped),
                currentSessions = existingS.size,
                currentBreaks = existingB.size,
                incomingSessions = inS.size,
                incomingBreaks = replaceB.size,
                exercises = Counts(eAdded, eUpdated, eSame, 0)
            )
        )
    }
}
