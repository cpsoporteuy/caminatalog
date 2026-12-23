package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class SensorSource(val labelEs: String) {
    STEP_COUNTER("Sensor de pasos"),
    STEP_DETECTOR("Detector de pasos"),
    ACCELEROMETER("Acelerómetro"),
    NONE("Sin sensor detectado")
}

data class MilestoneCelebration(
    val id: Long,
    val milestonePercent: Int,
    val title: String,
    val message: String
)

data class SavedWalkSummary(
    val id: Long,
    val steps: Int,
    val goalSteps: Int,
    val durationMillis: Long,
    val distanceMeters: Double,
    val calories: Double,
    val goalAchieved: Boolean
)

data class LiveWalkState(
    val isTracking: Boolean = false,
    val startMillis: Long = 0L,
    val steps: Int = 0,
    val goalSteps: Int = 4000,
    val lastMilestone: Int = 0,
    val sensorSource: SensorSource = SensorSource.NONE,
    val errorMessage: String? = null,
    val celebration: MilestoneCelebration? = null,
    val lastSavedWalk: SavedWalkSummary? = null
)

object WalkTrackingState {
    private val _state = MutableStateFlow(LiveWalkState())
    val state: StateFlow<LiveWalkState> = _state.asStateFlow()

    fun update(transform: (LiveWalkState) -> LiveWalkState) {
        _state.update(transform)
    }

    fun clearCelebration() {
        _state.update { it.copy(celebration = null) }
    }

    fun clearLastSavedWalk() {
        _state.update { it.copy(lastSavedWalk = null) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }
}
