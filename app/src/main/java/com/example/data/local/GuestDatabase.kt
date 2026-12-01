package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "guest_profile")
data class GuestProfileEntity(
    @PrimaryKey val id: String = "guest",
    val displayName: String = "ضيف الرحمن",
    val totalIstighfar: Long = 0L,
    val totalSalawat: Long = 0L,
    val totalTasbih: Long = 0L,
    val currentStreak: Long = 1L,
    val dailyGoal: Long = 300L,
    val preferredSound: String = "feroza",
    val ambientEnabled: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L
)

@Entity(tableName = "guest_dhikr_items")
data class GuestDhikrEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val targetCount: Long,
    val currentCount: Long,
    val totalCompletedCount: Long,
    val cyclesCompleted: Long,
    val preset: Boolean,
    val sortOrder: Long
)

@Entity(tableName = "guest_daily_logs")
data class GuestDailyLogEntity(
    @PrimaryKey val dateKey: String,
    val istighfarCount: Long,
    val salawatCount: Long,
    val totalCount: Long
)

@Dao
interface GuestSabhahDao {
    @Query("SELECT * FROM guest_profile WHERE id = 'guest' LIMIT 1")
    fun observeProfile(): Flow<GuestProfileEntity?>

    @Query("SELECT * FROM guest_profile WHERE id = 'guest' LIMIT 1")
    suspend fun getProfileOnce(): GuestProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: GuestProfileEntity)

    @Query("SELECT * FROM guest_dhikr_items ORDER BY sortOrder ASC")
    fun observeDhikrItems(): Flow<List<GuestDhikrEntity>>

    @Query("SELECT * FROM guest_dhikr_items ORDER BY sortOrder ASC")
    suspend fun getDhikrItemsOnce(): List<GuestDhikrEntity>

    @Query("SELECT * FROM guest_dhikr_items WHERE id = :id LIMIT 1")
    suspend fun getDhikrById(id: String): GuestDhikrEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDhikr(item: GuestDhikrEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDhikrListIgnore(items: List<GuestDhikrEntity>)

    @Query("DELETE FROM guest_dhikr_items WHERE id = :id")
    suspend fun deleteDhikrById(id: String)

    @Query("SELECT * FROM guest_daily_logs ORDER BY dateKey DESC LIMIT 14")
    fun observeDailyLogs(): Flow<List<GuestDailyLogEntity>>

    @Query("SELECT * FROM guest_daily_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDailyLogOnce(dateKey: String): GuestDailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: GuestDailyLogEntity)
}

@Database(
    entities = [GuestProfileEntity::class, GuestDhikrEntity::class, GuestDailyLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SabhahDatabase : RoomDatabase() {
    abstract fun guestSabhahDao(): GuestSabhahDao

    companion object {
        @Volatile
        private var INSTANCE: SabhahDatabase? = null

        fun getInstance(context: Context): SabhahDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SabhahDatabase::class.java,
                    "sabhah_guest.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
