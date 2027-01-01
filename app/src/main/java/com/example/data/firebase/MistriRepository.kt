package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AppFeedback
import com.example.data.model.AppNotification
import com.example.data.model.FeedbackStatus
import com.example.data.model.FeedbackType
import com.example.data.model.MistriCatalog
import com.example.data.model.NotificationType
import com.example.data.model.ReportReason
import com.example.data.model.WorkerProfile
import com.example.data.model.WorkerReview
import com.example.data.model.WorkerStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class WorkerFormInput(
    val existingWorkerId: String? = null,
    val name: String,
    val categoryId: String,
    val areaId: String,
    val phone: String,
    val whatsapp: String,
    val experienceYears: Int,
    val rateText: String,
    val bio: String,
    val availableToday: Boolean
)

class MistriRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google first.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == MistriCatalog.ADMIN_EMAIL
    }

    suspend fun ensureUserProfile(languageCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val displayName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Mistri User").take(80)
            if (!snapshot.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "language" to languageCode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "language" to languageCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserDisplayName(uid: String): Flow<String?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snapshot -> snapshot.getString("displayName") }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(null)
            }

    suspend fun updateUserDisplayName(newName: String): Result<String> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val cleanName = newName.trim().take(80)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Name must be at least 2 characters"))
        }
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "language" to "bn",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            try {
                auth.currentUser?.updateProfile(
                    userProfileChangeRequest { displayName = cleanName }
                )?.await()
            } catch (_: Exception) {
                // Non-fatal if FirebaseAuth profile sync hiccups offline; Firestore is updated
            }
            Result.success(cleanName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeApprovedWorkers(
        areaId: String? = null,
        limit: Long = DEFAULT_WORKERS_PAGE_SIZE
    ): Flow<List<WorkerProfile>> = flow {
        val uid = requireUserId()
        val path = "workers"
        var query = db.collection(path)
            .whereEqualTo("status", WorkerStatus.APPROVED.value)
        if (!areaId.isNullOrBlank()) {
            query = query.whereEqualTo("areaId", areaId)
        }
        emitAll(
            query
                .limit(limit.coerceAtLeast(DEFAULT_WORKERS_PAGE_SIZE))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    companion object {
        const val DEFAULT_WORKERS_PAGE_SIZE = 20L
    }

    fun observeMyWorkers(ownerUid: String): Flow<List<WorkerProfile>> = flow {
        val path = "workers"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerUid", ownerUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == ownerUid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePendingWorkersForAdmin(): Flow<List<WorkerProfile>> = flow {
        val uid = requireUserId()
        val path = "workers"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", WorkerStatus.PENDING.value)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveWorkerProfile(input: WorkerFormInput): Result<String> {
        var docPath = "workers"
        return try {
            val uid = requireUserId()
            val cleanName = input.name.trim().take(80)
            val cleanPhone = input.phone.trim()
            val cleanWa = input.whatsapp.trim()
            val cleanRate = input.rateText.trim().take(60)
            val cleanBio = input.bio.trim().take(300)
            val exp = input.experienceYears.coerceIn(0, 50).toLong()

            require(cleanName.length >= 2) { "Name must be at least 2 characters" }
            require(cleanPhone.matches(Regex("^01[3-9][0-9]{8}$"))) { "Invalid BD mobile number" }
            if (cleanWa.isNotEmpty()) {
                require(cleanWa.matches(Regex("^01[3-9][0-9]{8}$"))) { "Invalid WhatsApp number" }
            }
            require(cleanRate.length >= 2) { "Rate is required" }

            if (input.existingWorkerId.isNullOrBlank()) {
                val docRef = db.collection("workers").document()
                docPath = docRef.path
                val payload = mutableMapOf<String, Any?>(
                    "ownerUid" to uid,
                    "name" to cleanName,
                    "categoryId" to input.categoryId,
                    "areaId" to input.areaId,
                    "phone" to cleanPhone,
                    "whatsapp" to cleanWa.takeIf { it.isNotEmpty() },
                    "experienceYears" to exp,
                    "rateText" to cleanRate,
                    "bio" to cleanBio,
                    "availableToday" to input.availableToday,
                    "hasPhoto" to false,
                    "status" to WorkerStatus.PENDING.value,
                    "avgRating" to 0.0,
                    "reviewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                Result.success(docRef.id)
            } else {
                val docRef = db.collection("workers").document(input.existingWorkerId)
                docPath = docRef.path
                val updates = mutableMapOf<String, Any?>(
                    "name" to cleanName,
                    "categoryId" to input.categoryId,
                    "areaId" to input.areaId,
                    "phone" to cleanPhone,
                    "experienceYears" to exp,
                    "rateText" to cleanRate,
                    "bio" to cleanBio,
                    "availableToday" to input.availableToday,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanWa.isNotEmpty()) {
                    updates["whatsapp"] = cleanWa
                }
                docRef.update(updates).await()
                Result.success(input.existingWorkerId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAvailability(workerId: String, availableToday: Boolean): Result<Unit> {
        val docPath = "workers/$workerId"
        return try {
            requireUserId()
            db.collection("workers").document(workerId)
                .update(
                    mapOf(
                        "availableToday" to availableToday,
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

    suspend fun deleteWorkerProfile(workerId: String): Result<Unit> {
        val docPath = "workers/$workerId"
        return try {
            requireUserId()
            try {
                db.collection("worker_photos").document(workerId).delete().await()
            } catch (_: Exception) {
                // Photo doc may not exist
            }
            db.collection("workers").document(workerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchWorkerPhoto(workerId: String): Result<String?> {
        val docPath = "worker_photos/$workerId"
        return try {
            requireUserId()
            val snap = db.collection("worker_photos").document(workerId).get().await()
            val uri = snap.getString("photoDataUri")
            Result.success(uri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Permission or missing doc handled gracefully without crashing list
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadWorkerPhoto(workerId: String, photoDataUri: String): Result<Unit> {
        val docPath = "worker_photos/$workerId"
        return try {
            val uid = requireUserId()
            require(photoDataUri.startsWith("data:image/jpeg;base64,")) { "Invalid photo format" }
            require(photoDataUri.length <= 210_000) { "Photo exceeds 150 KB compressed limit" }

            val photoRef = db.collection("worker_photos").document(workerId)
            val existing = photoRef.get().await()
            if (!existing.exists()) {
                photoRef.set(
                    mapOf(
                        "ownerUid" to uid,
                        "photoDataUri" to photoDataUri,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                photoRef.update(
                    mapOf(
                        "photoDataUri" to photoDataUri,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("workers").document(workerId).update(
                mapOf(
                    "hasPhoto" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeWorkerPhoto(workerId: String): Result<Unit> {
        val docPath = "worker_photos/$workerId"
        return try {
            requireUserId()
            try {
                db.collection("worker_photos").document(workerId).delete().await()
            } catch (_: Exception) {
                // Photo doc may already be absent
            }
            db.collection("workers").document(workerId).update(
                mapOf(
                    "hasPhoto" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeReviewsForWorker(workerId: String): Flow<List<WorkerReview>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection(path)
                .whereEqualTo("workerId", workerId)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WorkerReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitOrUpdateReview(
        worker: WorkerProfile,
        rating: Int,
        comment: String
    ): Result<Unit> {
        var docPath = "reviews"
        return try {
            val uid = requireUserId()
            require(worker.ownerUid != uid) { "Self-review is not allowed" }
            val cleanComment = comment.trim().take(400)
            require(cleanComment.isNotEmpty()) { "Comment cannot be empty" }
            val clampedRating = rating.coerceIn(1, 5).toLong()
            val reviewerName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "User").take(60)
            val reviewDocId = "${worker.id}_$uid"
            val docRef = db.collection("reviews").document(reviewDocId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "workerId" to worker.id,
                        "workerOwnerUid" to worker.ownerUid,
                        "reviewerUid" to uid,
                        "reviewerName" to reviewerName,
                        "rating" to clampedRating,
                        "comment" to cleanComment,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "reviewerName" to reviewerName,
                        "rating" to clampedRating,
                        "comment" to cleanComment,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            // Best-effort notification to the worker about the new/updated review
            runCatching {
                sendNotification(
                    recipientUid = worker.ownerUid,
                    type = NotificationType.NEW_REVIEW,
                    titleBn = "নতুন রিভিউ পেয়েছেন!",
                    titleEn = "New review received!",
                    bodyBn = "$reviewerName আপনাকে $clampedRating★ রিভিউ দিয়েছেন।",
                    bodyEn = "$reviewerName gave you a $clampedRating★ review.",
                    refId = worker.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        workerId: String,
        reason: ReportReason,
        details: String
    ): Result<Unit> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("reports").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "workerId" to workerId,
                    "reporterUid" to uid,
                    "reason" to reason.value,
                    "details" to details.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun moderateWorkerStatus(workerId: String, newStatus: WorkerStatus): Result<Unit> {
        val docPath = "workers/$workerId"
        return try {
            requireUserId()
            db.collection("workers").document(workerId).update(
                mapOf(
                    "status" to newStatus.value,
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

    suspend fun submitAppFeedback(
        type: FeedbackType,
        message: String,
        deviceInfo: String
    ): Result<Unit> {
        var docPath = "app_feedback"
        return try {
            val uid = requireUserId()
            val cleanMessage = message.trim().take(500)
            require(cleanMessage.length >= 5) { "Message must be at least 5 characters" }
            val cleanDevice = deviceInfo.trim().take(120)
            val docRef = db.collection("app_feedback").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "reporterUid" to uid,
                    "type" to type.value,
                    "message" to cleanMessage,
                    "deviceInfo" to cleanDevice,
                    "status" to FeedbackStatus.OPEN.value,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAppFeedbackForAdmin(): Flow<List<AppFeedback>> = flow {
        val uid = requireUserId()
        val path = "app_feedback"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppFeedback::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<AppFeedback> { it.feedbackStatus == FeedbackStatus.RESOLVED }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateFeedbackStatus(feedbackId: String, newStatus: FeedbackStatus): Result<Unit> {
        val docPath = "app_feedback/$feedbackId"
        return try {
            requireUserId()
            db.collection("app_feedback").document(feedbackId)
                .update("status", newStatus.value)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeNotifications(recipientUid: String): Flow<List<AppNotification>> = flow {
        val path = "notifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("recipientUid", recipientUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppNotification::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == recipientUid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendNotification(
        recipientUid: String,
        type: NotificationType,
        titleBn: String,
        titleEn: String,
        bodyBn: String,
        bodyEn: String,
        refId: String = ""
    ): Result<Unit> {
        var docPath = "notifications"
        return try {
            val uid = requireUserId()
            if (recipientUid.isBlank()) return Result.failure(IllegalArgumentException("Missing recipientUid"))
            val docRef = db.collection("notifications").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "recipientUid" to recipientUid,
                    "senderUid" to uid,
                    "type" to type.value,
                    "titleBn" to titleBn.trim().take(80),
                    "titleEn" to titleEn.trim().take(80),
                    "bodyBn" to bodyBn.trim().take(240),
                    "bodyEn" to bodyEn.trim().take(240),
                    "refId" to refId.trim().take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val docPath = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notificationIds: List<String>): Result<Unit> {
        if (notificationIds.isEmpty()) return Result.success(Unit)
        return try {
            requireUserId()
            val batch = db.batch()
            notificationIds.take(400).forEach { id ->
                batch.update(db.collection("notifications").document(id), "read", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val docPath = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}




