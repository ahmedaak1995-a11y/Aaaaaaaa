package com.example.data.local

import com.example.data.model.DailyDhikrLog
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrEntry
import com.example.data.model.PresetDhikrCatalog
import com.example.data.model.UserStatsProfile
import com.example.data.remote.SabhahRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalRoomSabhahRepository(
    private val dao: GuestSabhahDao
) : SabhahRepository {

    override fun observeProfile(): Flow<UserStatsProfile?> =
        dao.observeProfile().map { entity ->
            entity?.let {
                UserStatsProfile(
                    id = it.id,
                    userId = "guest",
                    displayName = it.displayName,
                    totalIstighfar = it.totalIstighfar,
                    totalSalawat = it.totalSalawat,
                    totalTasbih = it.totalTasbih,
                    currentStreak = it.currentStreak,
                    dailyGoal = it.dailyGoal,
                    preferredSound = it.preferredSound,
                    ambientEnabled = it.ambientEnabled,
                    reminderEnabled = it.reminderEnabled,
                    reminderHour = it.reminderHour,
                    reminderMinute = it.reminderMinute
                )
            }
        }

    override fun observeDhikrItems(): Flow<List<DhikrEntry>> =
        dao.observeDhikrItems().map { list ->
            list.map {
                DhikrEntry(
                    id = it.id,
                    userId = "guest",
                    title = it.title,
                    subtitle = it.subtitle,
                    category = it.category,
                    targetCount = it.targetCount,
                    currentCount = it.currentCount,
                    totalCompletedCount = it.totalCompletedCount,
                    cyclesCompleted = it.cyclesCompleted,
                    preset = it.preset,
                    sortOrder = it.sortOrder
                )
            }
        }

    override fun observeDailyLogs(): Flow<List<DailyDhikrLog>> =
        dao.observeDailyLogs().map { logs ->
            logs.map {
                DailyDhikrLog(
                    id = it.dateKey,
                    userId = "guest",
                    dateKey = it.dateKey,
                    istighfarCount = it.istighfarCount,
                    salawatCount = it.salawatCount,
                    totalCount = it.totalCount
                )
            }
        }

    override suspend fun ensureInitialized(displayName: String): Result<Unit> {
        return try {
            if (dao.getProfileOnce() == null) {
                dao.upsertProfile(
                    GuestProfileEntity(
                        displayName = displayName.ifBlank { "ضيف الرحمن" }
                    )
                )
            }
            if (dao.getDhikrItemsOnce().isEmpty()) {
                val presets = PresetDhikrCatalog.defaultPresets("guest").map {
                    GuestDhikrEntity(
                        id = it.id,
                        title = it.title,
                        subtitle = it.subtitle,
                        category = it.category,
                        targetCount = it.targetCount,
                        currentCount = 0L,
                        totalCompletedCount = 0L,
                        cyclesCompleted = 0L,
                        preset = it.preset,
                        sortOrder = it.sortOrder
                    )
                }
                dao.insertDhikrListIgnore(presets)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun recordTap(dhikr: DhikrEntry, todayDateKey: String): Result<Boolean> {
        return try {
            val currentEntity = dao.getDhikrById(dhikr.id)
                ?: return Result.failure(IllegalStateException("Dhikr not found"))
            val nextRaw = currentEntity.currentCount + 1L
            val completedCycle = nextRaw >= currentEntity.targetCount
            val nextCurrent = if (completedCycle) 0L else nextRaw

            dao.upsertDhikr(
                currentEntity.copy(
                    currentCount = nextCurrent,
                    totalCompletedCount = currentEntity.totalCompletedCount + 1L,
                    cyclesCompleted = currentEntity.cyclesCompleted + if (completedCycle) 1L else 0L
                )
            )

            val isIstighfar = dhikr.categoryEnum == DhikrCategory.ISTIGHFAR
            val isSalawat = dhikr.categoryEnum == DhikrCategory.SALAWAT

            val profile = dao.getProfileOnce() ?: GuestProfileEntity()
            dao.upsertProfile(
                profile.copy(
                    totalTasbih = profile.totalTasbih + 1L,
                    totalIstighfar = profile.totalIstighfar + if (isIstighfar) 1L else 0L,
                    totalSalawat = profile.totalSalawat + if (isSalawat) 1L else 0L
                )
            )

            val log = dao.getDailyLogOnce(todayDateKey) ?: GuestDailyLogEntity(
                dateKey = todayDateKey,
                istighfarCount = 0L,
                salawatCount = 0L,
                totalCount = 0L
            )
            dao.upsertDailyLog(
                log.copy(
                    totalCount = log.totalCount + 1L,
                    istighfarCount = log.istighfarCount + if (isIstighfar) 1L else 0L,
                    salawatCount = log.salawatCount + if (isSalawat) 1L else 0L
                )
            )

            Result.success(completedCycle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun resetDhikrCycle(dhikrId: String): Result<Unit> {
        return try {
            val entity = dao.getDhikrById(dhikrId) ?: return Result.success(Unit)
            dao.upsertDhikr(entity.copy(currentCount = 0L))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun addCustomDhikr(
        title: String,
        subtitle: String,
        category: DhikrCategory,
        targetCount: Long,
        nextSortOrder: Long
    ): Result<String> {
        return try {
            val id = "custom_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            dao.upsertDhikr(
                GuestDhikrEntity(
                    id = id,
                    title = title.trim().take(120),
                    subtitle = subtitle.trim().take(200),
                    category = category.name,
                    targetCount = targetCount.coerceIn(1L, 100000L),
                    currentCount = 0L,
                    totalCompletedCount = 0L,
                    cyclesCompleted = 0L,
                    preset = false,
                    sortOrder = nextSortOrder.coerceIn(0L, 1000L)
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteCustomDhikr(dhikrId: String): Result<Unit> {
        return try {
            dao.deleteDhikrById(dhikrId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateAudioAndReminderPreferences(
        preferredSound: String?,
        ambientEnabled: Boolean?,
        reminderEnabled: Boolean?,
        reminderHour: Long?,
        reminderMinute: Long?,
        dailyGoal: Long?
    ): Result<Unit> {
        return try {
            val profile = dao.getProfileOnce() ?: GuestProfileEntity()
            dao.upsertProfile(
                profile.copy(
                    preferredSound = preferredSound ?: profile.preferredSound,
                    ambientEnabled = ambientEnabled ?: profile.ambientEnabled,
                    reminderEnabled = reminderEnabled ?: profile.reminderEnabled,
                    reminderHour = reminderHour?.coerceIn(0L, 23L) ?: profile.reminderHour,
                    reminderMinute = reminderMinute?.coerceIn(0L, 59L) ?: profile.reminderMinute,
                    dailyGoal = dailyGoal?.coerceIn(1L, 100000L) ?: profile.dailyGoal
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
