package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WalkRepository
import com.example.data.local.CaminataDatabase
import com.example.data.local.UserSettings
import com.example.data.local.WalkPreferences
import com.example.data.local.WalkSession
import com.example.export.WalkExporter
import com.example.service.LiveWalkState
import com.example.service.WalkTrackingService
import com.example.service.WalkTrackingState
import com.example.util.AchievementBadge
import com.example.util.DayStepPoint
import com.example.util.WalkMotivator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    WALK, CHARTS, HISTORY
}

enum class HistoryFilter {
    ALL, GOAL_MET, IN_PROGRESS
}

data class CaminataUiState(
    val sessions: List<WalkSession> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val liveWalk: LiveWalkState = LiveWalkState(),
    val elapsedMillis: Long = 0L,
    val todayCompletedSteps: Int = 0,
    val streakDays: Int = 0,
    val chartDays: Int = 7,
    val dailySeries: List<DayStepPoint> = emptyList(),
    val badges: List<AchievementBadge> = emptyList(),
    val historyFilter: HistoryFilter = HistoryFilter.ALL
) {
    val todayTotalSteps: Int
        get() = todayCompletedSteps + if (liveWalk.isTracking) liveWalk.steps else 0

    val activeGoalSteps: Int
        get() = if (liveWalk.isTracking && liveWalk.goalSteps > 0) liveWalk.goalSteps else settings.walkGoalSteps

    val filteredSessions: List<WalkSession>
        get() = when (historyFilter) {
            HistoryFilter.ALL -> sessions
            HistoryFilter.GOAL_MET -> sessions.filter { it.goalAchieved }
            HistoryFilter.IN_PROGRESS -> sessions.filter { !it.goalAchieved }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = WalkPreferences(application)
    private val repository = WalkRepository(
        CaminataDatabase.getInstance(application).walkDao(),
        preferences
    )

    private val _chartDays = MutableStateFlow(7)
    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    private val _elapsedMillis = MutableStateFlow(0L)
    private val _selectedTab = MutableStateFlow(AppTab.WALK)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        restorePersistedActiveSessionIfAny()
        startClockLoop()
    }

    val uiState: StateFlow<CaminataUiState> = combine(
        repository.allSessions,
        repository.settings,
        WalkTrackingState.state,
        _elapsedMillis,
        combine(_chartDays, _historyFilter) { days, filter -> days to filter }
    ) { sessions, settings, liveWalk, elapsed, (chartDays, filter) ->
        val todaySteps = WalkMotivator.computeTodaySteps(sessions)
        val streak = WalkMotivator.computeCurrentStreakDays(sessions, settings.dailyGoalSteps)
        val series = WalkMotivator.buildDailySeries(sessions, chartDays, settings.dailyGoalSteps)
        val badges = WalkMotivator.computeBadges(sessions, streak, settings.dailyGoalSteps)
        CaminataUiState(
            sessions = sessions,
            settings = settings,
            liveWalk = liveWalk,
            elapsedMillis = if (liveWalk.isTracking) elapsed else 0L,
            todayCompletedSteps = todaySteps,
            streakDays = streak,
            chartDays = chartDays,
            dailySeries = series,
            badges = badges,
            historyFilter = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CaminataUiState(
            settings = preferences.getCurrentSettings(),
            liveWalk = WalkTrackingState.state.value
        )
    )

    private fun restorePersistedActiveSessionIfAny() {
        val saved = preferences.loadActiveSession()
        if (saved.isActive && !WalkTrackingState.state.value.isTracking) {
            WalkTrackingState.update {
                it.copy(
                    isTracking = true,
                    startMillis = saved.startMillis,
                    steps = saved.steps,
                    goalSteps = saved.goalSteps,
                    lastMilestone = saved.lastMilestone
                )
            }
        }
    }

    private fun startClockLoop() {
        viewModelScope.launch {
            while (true) {
                val live = WalkTrackingState.state.value
                if (live.isTracking && live.startMillis > 0L) {
                    _elapsedMillis.value = (System.currentTimeMillis() - live.startMillis).coerceAtLeast(0L)
                } else {
                    _elapsedMillis.value = 0L
                }
                delay(1000L)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun setChartDays(days: Int) {
        _chartDays.value = days
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun startWalk() {
        val goal = repository.getCurrentSettings().walkGoalSteps
        WalkTrackingState.clearError()
        WalkTrackingService.start(getApplication(), goal)
    }

    fun stopWalk() {
        WalkTrackingService.stop(getApplication())
    }

    fun updateSettings(newSettings: UserSettings) {
        repository.updateSettings(newSettings)
        if (WalkTrackingState.state.value.isTracking) {
            WalkTrackingService.updateGoal(getApplication(), newSettings.walkGoalSteps)
        }
        emitMessage("Metas actualizadas correctamente")
    }

    fun updateSessionNote(session: WalkSession, newNote: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSession(session.copy(note = newNote.trim()))
            emitMessage("Nota guardada")
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSessionById(id)
            emitMessage("Caminata eliminada")
        }
    }

    fun clearAllSessions() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAllSessions()
            emitMessage("Registro local vaciado")
        }
    }

    fun exportCsvToUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val sessions = repository.getAllSessionsOnce()
            if (sessions.isEmpty()) {
                emitMessage("No hay caminatas guardadas para exportar")
                return@launch
            }
            val result = WalkExporter.writeCsvToUri(context, uri, sessions)
            withContext(Dispatchers.Main) {
                result.onSuccess {
                    emitMessage("CSV exportado con ${sessions.size} registros")
                }.onFailure { err ->
                    emitMessage(err.localizedMessage ?: "No se pudo exportar el archivo CSV")
                }
            }
        }
    }

    suspend fun buildShareCsvIntent(context: Context): Result<Intent> = withContext(Dispatchers.IO) {
        val sessions = repository.getAllSessionsOnce()
        if (sessions.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Aún no tienes caminatas para compartir"))
        }
        WalkExporter.createShareCsvIntent(context, sessions)
    }

    fun dismissCelebration() {
        WalkTrackingState.clearCelebration()
    }

    fun dismissSavedWalkSummary() {
        WalkTrackingState.clearLastSavedWalk()
    }

    fun dismissError() {
        WalkTrackingState.clearError()
    }

    fun emitMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }
}
