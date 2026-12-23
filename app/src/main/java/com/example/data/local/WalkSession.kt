package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "walk_sessions")
data class WalkSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val steps: Int,
    val goalSteps: Int,
    val distanceMeters: Double,
    val calories: Double,
    val goalAchieved: Boolean,
    val note: String = ""
) {
    val durationMillis: Long
        get() = (endedAtMillis - startedAtMillis).coerceAtLeast(0L)

    val durationMinutes: Double
        get() = durationMillis / 60_000.0

    val progressPercent: Int
        get() = if (goalSteps > 0) ((steps * 100f) / goalSteps).toInt() else 0
}
