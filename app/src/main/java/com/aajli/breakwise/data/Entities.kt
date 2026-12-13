package com.aajli.breakwise.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One work session. endedAt == null means it is still running. */
@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val startedAt: Long,
    val endedAt: Long?,
    val profile: String,
    val updatedAt: Long
)

/** One break alert. exerciseName is a snapshot (history never depends on current data). */
@Entity(
    tableName = "break_events",
    foreignKeys = [ForeignKey(
        entity = SessionEntity::class,
        parentColumns = ["id"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("sessionId")]
)
data class BreakEventEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val tier: String,
    val plannedAt: Long,
    val outcome: String,
    val exerciseName: String,
    val durationSec: Int,
    val updatedAt: Long
)

/** User-made exercise (v1.7.0). Built-in exercises live in code. */
@Entity(tableName = "custom_exercises")
data class CustomExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val steps: String,
    val area: String,
    val seconds: Int,
    val enabled: Boolean,
    val updatedAt: Long
)

data class SessionSummary(
    val id: String,
    val startedAt: Long,
    val endedAt: Long?,
    val done: Int,
    val total: Int
)

object Outcome {
    const val PENDING = "PENDING"
    const val DONE = "DONE"
    const val SNOOZED = "SNOOZED"
    const val SKIPPED = "SKIPPED"
    const val MISSED = "MISSED"
}
