package com.example.data

import com.example.data.local.UserSettings
import com.example.data.local.WalkDao
import com.example.data.local.WalkPreferences
import com.example.data.local.WalkSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class WalkRepository(
    private val walkDao: WalkDao,
    private val preferences: WalkPreferences
) {
    val allSessions: Flow<List<WalkSession>> = walkDao.observeAllSessions()
    val settings: StateFlow<UserSettings> = preferences.settings

    fun getCurrentSettings(): UserSettings = preferences.getCurrentSettings()

    fun updateSettings(newSettings: UserSettings) {
        preferences.updateSettings(newSettings)
    }

    suspend fun insertSession(session: WalkSession): Long = walkDao.insertSession(session)

    suspend fun updateSession(session: WalkSession) = walkDao.updateSession(session)

    suspend fun deleteSessionById(id: Long) = walkDao.deleteSessionById(id)

    suspend fun deleteAllSessions() = walkDao.deleteAllSessions()

    suspend fun getAllSessionsOnce(): List<WalkSession> = walkDao.getAllSessionsOnce()

    companion object {
        fun calculateDistanceMeters(steps: Int, strideMeters: Float): Double {
            return steps * strideMeters.toDouble()
        }

        fun calculateCalories(steps: Int, weightKg: Float): Double {
            // Standard walking expenditure approximation (~0.00057 kcal per step per kg)
            return steps * 0.00057 * weightKg.toDouble()
        }
    }
}
