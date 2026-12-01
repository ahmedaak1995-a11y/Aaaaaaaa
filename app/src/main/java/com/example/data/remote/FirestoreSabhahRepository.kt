package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.DailyDhikrLog
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrEntry
import com.example.data.model.PresetDhikrCatalog
import com.example.data.model.UserStatsProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreSabhahRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : SabhahRepository {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun observeProfile(): Flow<UserStatsProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserStatsProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeDhikrItems(): Flow<List<DhikrEntry>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/dhikr_items"
        emitAll(
            db.collection("users").document(uid).collection("dhikr_items")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DhikrEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeDailyLogs(): Flow<List<DailyDhikrLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/daily_logs"
        emitAll(
            db.collection("users").document(uid).collection("daily_logs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(14)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyDhikrLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureInitialized(displayName: String): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val safeName = displayName.trim().ifEmpty { "مستخدم السبحة" }.take(80)

            val profileSnap = userRef.get().await()
            if (!profileSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "totalIstighfar" to 0L,
                    "totalSalawat" to 0L,
                    "totalTasbih" to 0L,
                    "currentStreak" to 1L,
                    "dailyGoal" to 300L,
                    "preferredSound" to "feroza",
                    "ambientEnabled" to false,
                    "reminderEnabled" to true,
                    "reminderHour" to 20L,
                    "reminderMinute" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            }

            val dhikrCol = userRef.collection("dhikr_items")
            currentPath = dhikrCol.path
            val existingItems = dhikrCol.limit(1).get().await()
            if (existingItems.isEmpty) {
                val batch = db.batch()
                PresetDhikrCatalog.defaultPresets(uid).forEach { preset ->
                    val docRef = dhikrCol.document(preset.id)
                    val payload = mapOf(
                        "userId" to uid,
                        "title" to preset.title,
                        "subtitle" to preset.subtitle,
                        "category" to preset.category,
                        "targetCount" to preset.targetCount,
                        "currentCount" to 0L,
                        "totalCompletedCount" to 0L,
                        "cyclesCompleted" to 0L,
                        "preset" to preset.preset,
                        "sortOrder" to preset.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(docRef, payload)
                }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    override suspend fun recordTap(dhikr: DhikrEntry, todayDateKey: String): Result<Boolean> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dhikr_items/${dhikr.id}"
        return try {
            val uid = requireUserId()
            require(dhikr.id.isNotBlank()) { "Dhikr ID must not be blank" }
            val userRef = db.collection("users").document(uid)
            val dhikrRef = userRef.collection("dhikr_items").document(dhikr.id)
            val logRef = userRef.collection("daily_logs").document(todayDateKey)

            val nextRaw = dhikr.currentCount + 1L
            val completedCycle = nextRaw >= dhikr.targetCount
            val nextCurrent = if (completedCycle) 0L else nextRaw

            val isIstighfar = dhikr.categoryEnum == DhikrCategory.ISTIGHFAR
            val isSalawat = dhikr.categoryEnum == DhikrCategory.SALAWAT

            currentPath = dhikrRef.path
            dhikrRef.update(
                mapOf(
                    "currentCount" to nextCurrent,
                    "totalCompletedCount" to FieldValue.increment(1L),
                    "cyclesCompleted" to FieldValue.increment(if (completedCycle) 1L else 0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            currentPath = userRef.path
            val profileUpdates = mutableMapOf<String, Any>(
                "totalTasbih" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isIstighfar) {
                profileUpdates["totalIstighfar"] = FieldValue.increment(1L)
            }
            if (isSalawat) {
                profileUpdates["totalSalawat"] = FieldValue.increment(1L)
            }
            userRef.update(profileUpdates).await()

            currentPath = logRef.path
            val logSnap = logRef.get().await()
            if (!logSnap.exists()) {
                logRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to todayDateKey,
                        "istighfarCount" to if (isIstighfar) 1L else 0L,
                        "salawatCount" to if (isSalawat) 1L else 0L,
                        "totalCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val logUpdates = mutableMapOf<String, Any>(
                    "totalCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isIstighfar) {
                    logUpdates["istighfarCount"] = FieldValue.increment(1L)
                }
                if (isSalawat) {
                    logUpdates["salawatCount"] = FieldValue.increment(1L)
                }
                logRef.update(logUpdates).await()
            }

            Result.success(completedCycle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    override suspend fun resetDhikrCycle(dhikrId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dhikr_items/$dhikrId"
        return try {
            val uid = requireUserId()
            require(dhikrId.isNotBlank()) { "Dhikr ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("dhikr_items").document(dhikrId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "currentCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dhikr_items"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Title must not be empty" }
            val cleanSubtitle = subtitle.trim().take(200)
            val safeTarget = targetCount.coerceIn(1L, 100000L)
            val safeOrder = nextSortOrder.coerceIn(0L, 1000L)

            val docId = "custom_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val docRef = db.collection("users").document(uid).collection("dhikr_items").document(docId)
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "subtitle" to cleanSubtitle,
                "category" to category.name,
                "targetCount" to safeTarget,
                "currentCount" to 0L,
                "totalCompletedCount" to 0L,
                "cyclesCompleted" to 0L,
                "preset" to false,
                "sortOrder" to safeOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteCustomDhikr(dhikrId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/dhikr_items/$dhikrId"
        return try {
            val uid = requireUserId()
            require(dhikrId.isNotBlank()) { "Dhikr ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("dhikr_items").document(dhikrId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (preferredSound != null && preferredSound in listOf("feroza", "wood", "silent")) {
                updates["preferredSound"] = preferredSound
            }
            if (ambientEnabled != null) updates["ambientEnabled"] = ambientEnabled
            if (reminderEnabled != null) updates["reminderEnabled"] = reminderEnabled
            if (reminderHour != null) updates["reminderHour"] = reminderHour.coerceIn(0L, 23L)
            if (reminderMinute != null) updates["reminderMinute"] = reminderMinute.coerceIn(0L, 59L)
            if (dailyGoal != null) updates["dailyGoal"] = dailyGoal.coerceIn(1L, 100000L)

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
