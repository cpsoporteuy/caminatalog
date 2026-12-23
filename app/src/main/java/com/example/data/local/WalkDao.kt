package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WalkDao {
    @Query("SELECT * FROM walk_sessions ORDER BY startedAtMillis DESC")
    fun observeAllSessions(): Flow<List<WalkSession>>

    @Query("SELECT * FROM walk_sessions WHERE startedAtMillis >= :startMillis ORDER BY startedAtMillis DESC")
    fun observeSessionsSince(startMillis: Long): Flow<List<WalkSession>>

    @Query("SELECT * FROM walk_sessions ORDER BY startedAtMillis DESC")
    suspend fun getAllSessionsOnce(): List<WalkSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WalkSession): Long

    @Update
    suspend fun updateSession(session: WalkSession)

    @Query("DELETE FROM walk_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM walk_sessions")
    suspend fun deleteAllSessions()
}
