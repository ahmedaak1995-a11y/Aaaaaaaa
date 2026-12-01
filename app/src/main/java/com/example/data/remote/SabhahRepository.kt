package com.example.data.remote

import com.example.data.model.DailyDhikrLog
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrEntry
import com.example.data.model.UserStatsProfile
import kotlinx.coroutines.flow.Flow

interface SabhahRepository {
    fun observeProfile(): Flow<UserStatsProfile?>
    fun observeDhikrItems(): Flow<List<DhikrEntry>>
    fun observeDailyLogs(): Flow<List<DailyDhikrLog>>

    suspend fun ensureInitialized(displayName: String): Result<Unit>

    suspend fun recordTap(
        dhikr: DhikrEntry,
        todayDateKey: String
    ): Result<Boolean> // returns true if a full cycle was just completed

    suspend fun resetDhikrCycle(dhikrId: String): Result<Unit>

    suspend fun addCustomDhikr(
        title: String,
        subtitle: String,
        category: DhikrCategory,
        targetCount: Long,
        nextSortOrder: Long
    ): Result<String>

    suspend fun deleteCustomDhikr(dhikrId: String): Result<Unit>

    suspend fun updateAudioAndReminderPreferences(
        preferredSound: String? = null,
        ambientEnabled: Boolean? = null,
        reminderEnabled: Boolean? = null,
        reminderHour: Long? = null,
        reminderMinute: Long? = null,
        dailyGoal: Long? = null
    ): Result<Unit>
}
