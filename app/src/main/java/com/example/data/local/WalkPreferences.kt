package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSettings(
    val walkGoalSteps: Int = 4000,
    val dailyGoalSteps: Int = 8000,
    val strideMeters: Float = 0.76f,
    val userWeightKg: Float = 70f,
    val milestoneNotificationsEnabled: Boolean = true
)

data class PersistedActiveSession(
    val isActive: Boolean = false,
    val startMillis: Long = 0L,
    val goalSteps: Int = 4000,
    val steps: Int = 0,
    val lastMilestone: Int = 0,
    val stepCounterBaseline: Float = -1f,
    val sensorTypeLabel: String = ""
)

class WalkPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private fun loadSettings(): UserSettings = UserSettings(
        walkGoalSteps = prefs.getInt(KEY_WALK_GOAL, 4000).coerceIn(500, 50000),
        dailyGoalSteps = prefs.getInt(KEY_DAILY_GOAL, 8000).coerceIn(1000, 100000),
        strideMeters = prefs.getFloat(KEY_STRIDE_METERS, 0.76f).coerceIn(0.45f, 1.25f),
        userWeightKg = prefs.getFloat(KEY_WEIGHT_KG, 70f).coerceIn(30f, 200f),
        milestoneNotificationsEnabled = prefs.getBoolean(KEY_MILESTONE_NOTIFS, true)
    )

    fun updateSettings(newSettings: UserSettings) {
        val sanitized = newSettings.copy(
            walkGoalSteps = newSettings.walkGoalSteps.coerceIn(500, 50000),
            dailyGoalSteps = newSettings.dailyGoalSteps.coerceIn(1000, 100000),
            strideMeters = newSettings.strideMeters.coerceIn(0.45f, 1.25f),
            userWeightKg = newSettings.userWeightKg.coerceIn(30f, 200f)
        )
        prefs.edit()
            .putInt(KEY_WALK_GOAL, sanitized.walkGoalSteps)
            .putInt(KEY_DAILY_GOAL, sanitized.dailyGoalSteps)
            .putFloat(KEY_STRIDE_METERS, sanitized.strideMeters)
            .putFloat(KEY_WEIGHT_KG, sanitized.userWeightKg)
            .putBoolean(KEY_MILESTONE_NOTIFS, sanitized.milestoneNotificationsEnabled)
            .apply()
        _settings.value = sanitized
    }

    fun getCurrentSettings(): UserSettings = _settings.value

    fun loadActiveSession(): PersistedActiveSession = PersistedActiveSession(
        isActive = prefs.getBoolean(KEY_ACTIVE, false),
        startMillis = prefs.getLong(KEY_ACTIVE_START, 0L),
        goalSteps = prefs.getInt(KEY_ACTIVE_GOAL, _settings.value.walkGoalSteps),
        steps = prefs.getInt(KEY_ACTIVE_STEPS, 0),
        lastMilestone = prefs.getInt(KEY_ACTIVE_LAST_MILESTONE, 0),
        stepCounterBaseline = prefs.getFloat(KEY_ACTIVE_BASELINE, -1f),
        sensorTypeLabel = prefs.getString(KEY_ACTIVE_SENSOR, "") ?: ""
    )

    fun saveActiveSession(session: PersistedActiveSession) {
        prefs.edit()
            .putBoolean(KEY_ACTIVE, session.isActive)
            .putLong(KEY_ACTIVE_START, session.startMillis)
            .putInt(KEY_ACTIVE_GOAL, session.goalSteps)
            .putInt(KEY_ACTIVE_STEPS, session.steps)
            .putInt(KEY_ACTIVE_LAST_MILESTONE, session.lastMilestone)
            .putFloat(KEY_ACTIVE_BASELINE, session.stepCounterBaseline)
            .putString(KEY_ACTIVE_SENSOR, session.sensorTypeLabel)
            .apply()
    }

    fun clearActiveSession() {
        prefs.edit()
            .putBoolean(KEY_ACTIVE, false)
            .putLong(KEY_ACTIVE_START, 0L)
            .putInt(KEY_ACTIVE_STEPS, 0)
            .putInt(KEY_ACTIVE_LAST_MILESTONE, 0)
            .putFloat(KEY_ACTIVE_BASELINE, -1f)
            .putString(KEY_ACTIVE_SENSOR, "")
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "caminatalog_prefs"
        private const val KEY_WALK_GOAL = "walk_goal_steps"
        private const val KEY_DAILY_GOAL = "daily_goal_steps"
        private const val KEY_STRIDE_METERS = "stride_meters"
        private const val KEY_WEIGHT_KG = "user_weight_kg"
        private const val KEY_MILESTONE_NOTIFS = "milestone_notifs"

        private const val KEY_ACTIVE = "active_is_tracking"
        private const val KEY_ACTIVE_START = "active_start_millis"
        private const val KEY_ACTIVE_GOAL = "active_goal_steps"
        private const val KEY_ACTIVE_STEPS = "active_steps"
        private const val KEY_ACTIVE_LAST_MILESTONE = "active_last_milestone"
        private const val KEY_ACTIVE_BASELINE = "active_step_baseline"
        private const val KEY_ACTIVE_SENSOR = "active_sensor_label"
    }
}
