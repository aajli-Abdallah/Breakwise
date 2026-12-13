package com.aajli.breakwise.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: SessionEntity)

    @Update
    suspend fun update(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun activeOnce(): SessionEntity?

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    fun allFlow(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions")
    suspend fun allOnce(): List<SessionEntity>

    @Upsert
    suspend fun upsertAll(items: List<SessionEntity>)

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()

    @Query("SELECT * FROM sessions WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun activeFlow(): Flow<SessionEntity?>

    @Query(
        """SELECT s.id AS id, s.startedAt AS startedAt, s.endedAt AS endedAt,
        (SELECT COUNT(*) FROM break_events b WHERE b.sessionId = s.id AND b.outcome = 'DONE') AS done,
        (SELECT COUNT(*) FROM break_events b WHERE b.sessionId = s.id AND b.outcome IN ('DONE','SKIPPED','MISSED')) AS total
        FROM sessions s ORDER BY s.startedAt DESC LIMIT 30"""
    )
    fun summaries(): Flow<List<SessionSummary>>
}

@Dao
interface BreakDao {
    @Insert
    suspend fun insert(event: BreakEventEntity)

    @Update
    suspend fun update(event: BreakEventEntity)

    @Query("SELECT * FROM break_events WHERE outcome = 'PENDING' ORDER BY plannedAt DESC LIMIT 1")
    suspend fun pendingOnce(): BreakEventEntity?

    @Query("SELECT * FROM break_events")
    fun allFlow(): Flow<List<BreakEventEntity>>

    @Query("SELECT * FROM break_events")
    suspend fun allOnce(): List<BreakEventEntity>

    @Upsert
    suspend fun upsertAll(items: List<BreakEventEntity>)

    @Query("DELETE FROM break_events")
    suspend fun deleteAll()

    @Query("SELECT * FROM break_events WHERE outcome = 'PENDING' ORDER BY plannedAt DESC LIMIT 1")
    fun pendingFlow(): Flow<BreakEventEntity?>

    @Query("UPDATE break_events SET outcome = 'MISSED', updatedAt = :ts WHERE sessionId = :sessionId AND outcome = 'PENDING'")
    suspend fun markPendingMissed(sessionId: String, ts: Long)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM custom_exercises ORDER BY name COLLATE NOCASE")
    fun allFlow(): Flow<List<CustomExerciseEntity>>

    @Query("SELECT * FROM custom_exercises WHERE enabled = 1")
    suspend fun enabledOnce(): List<CustomExerciseEntity>

    @Query("SELECT * FROM custom_exercises")
    suspend fun allOnce(): List<CustomExerciseEntity>

    @Upsert
    suspend fun upsert(item: CustomExerciseEntity)

    @Upsert
    suspend fun upsertAll(items: List<CustomExerciseEntity>)

    @Delete
    suspend fun delete(item: CustomExerciseEntity)

    @Query("DELETE FROM custom_exercises")
    suspend fun deleteAll()
}
