package com.aajli.breakwise.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPlannerTest {
    private fun s(id: String, upd: Long, start: Long = 1000L, end: Long? = 2000L) =
        SessionEntity(id, start, end, "standard", upd)

    private fun b(id: String, sid: String, upd: Long, outcome: String = Outcome.DONE) =
        BreakEventEntity(id, sid, "MOVEMENT", 1500L, outcome, "x", 60, upd)

    private fun e(id: String, upd: Long) = CustomExerciseEntity(id, "n", "s", "back", 60, true, upd)

    private fun data(
        sessions: List<SessionEntity>,
        breaks: List<BreakEventEntity> = emptyList(),
        exercises: List<CustomExerciseEntity> = emptyList(),
        exportedAt: Long = 9000L
    ) = BackupData("1.8.0", exportedAt, null, sessions, breaks, exercises)

    @Test fun countsNewUpdatedUnchanged() {
        val plan = BackupPlanner.plan(
            listOf(s("s1", 10), s("s2", 20)),
            emptyList(),
            data(listOf(s("s1", 15), s("s2", 20), s("s3", 5)))
        )
        val c = plan.preview.sessions
        assertEquals(1, c.added)
        assertEquals(1, c.updated)
        assertEquals(1, c.unchanged)
        assertEquals(listOf("s1", "s3"), plan.mergeSessions.map { it.id })
    }

    @Test fun tieKeepsCurrentRow() {
        val plan = BackupPlanner.plan(listOf(s("s1", 10)), emptyList(), data(listOf(s("s1", 10))))
        assertTrue(plan.mergeSessions.isEmpty())
        assertEquals(1, plan.preview.sessions.unchanged)
    }

    @Test fun olderBackupRowDoesNotOverwrite() {
        val plan = BackupPlanner.plan(listOf(s("s1", 50)), emptyList(), data(listOf(s("s1", 10))))
        assertTrue(plan.mergeSessions.isEmpty())
    }

    @Test fun runningSessionIsClosedAtExportTime() {
        val plan = BackupPlanner.plan(emptyList(), emptyList(), data(listOf(s("s1", 5, start = 1000L, end = null)), exportedAt = 5000L))
        assertEquals(5000L, plan.replaceSessions.first().endedAt)
    }

    @Test fun runningSessionNeverEndsBeforeItStarted() {
        val plan = BackupPlanner.plan(emptyList(), emptyList(), data(listOf(s("s1", 5, start = 8000L, end = null)), exportedAt = 5000L))
        assertEquals(8000L, plan.replaceSessions.first().endedAt)
    }

    @Test fun pendingBreakBecomesMissed() {
        val plan = BackupPlanner.plan(emptyList(), emptyList(), data(listOf(s("s1", 5)), listOf(b("b1", "s1", 5, Outcome.PENDING))))
        assertEquals(Outcome.MISSED, plan.mergeBreaks.first().outcome)
    }

    @Test fun orphanBreakIsSkipped() {
        val plan = BackupPlanner.plan(emptyList(), emptyList(), data(listOf(s("s1", 5)), listOf(b("b1", "s1", 5), b("b2", "ghost", 5))))
        assertEquals(1, plan.preview.breaks.added)
        assertEquals(1, plan.preview.breaks.skipped)
        assertEquals(listOf("b1"), plan.mergeBreaks.map { it.id })
    }

    @Test fun breakOfExistingPhoneSessionIsAccepted() {
        val plan = BackupPlanner.plan(listOf(s("s9", 5)), emptyList(), data(emptyList(), listOf(b("b1", "s9", 5))))
        assertEquals(1, plan.preview.breaks.added)
        // but a Replace would drop it, because its session is not in the backup
        assertTrue(plan.replaceBreaks.isEmpty())
    }

    @Test fun exercisesMergeByIdNewestWins() {
        val plan = BackupPlanner.plan(
            emptyList(), emptyList(),
            data(emptyList(), exercises = listOf(e("x1", 20), e("x2", 5), e("x3", 5))),
            existingE = listOf(e("x1", 10), e("x2", 5))
        )
        val c = plan.preview.exercises
        assertEquals(1, c.added)
        assertEquals(1, c.updated)
        assertEquals(1, c.unchanged)
    }

    @Test fun previewKeepsCurrentAndIncomingTotals() {
        val plan = BackupPlanner.plan(listOf(s("s1", 1), s("s2", 1)), listOf(b("b1", "s1", 1)), data(listOf(s("s3", 1)), listOf(b("b2", "s3", 1))))
        assertEquals(2, plan.preview.currentSessions)
        assertEquals(1, plan.preview.currentBreaks)
        assertEquals(1, plan.preview.incomingSessions)
        assertEquals(1, plan.preview.incomingBreaks)
    }
}
