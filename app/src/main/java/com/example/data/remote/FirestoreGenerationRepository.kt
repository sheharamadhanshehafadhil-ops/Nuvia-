package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.remote.engine.RuntimeProviderConfig
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FirestoreGenerationJobDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaType: String = "image", // "image" or "video"
    val operationType: String = "generate", // "generate", "edit", "img2img", "bg_remove", "bg_replace", "text_to_video", "img_to_video"
    val prompt: String = "",
    val aspectRatio: String = "1:1",
    val resolution: String = "1K",
    val providerId: String = "firebase_ai",
    val modelName: String = "",
    val status: String = "COMPLETED",
    val videoUrl: String? = null,
    val localUri: String? = null,
    val errorMessage: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAdminProviderDoc(
    @DocumentId val id: String = "",
    val chatProviderId: String = "firebase_ai",
    val chatModelName: String = "gemini-3.8-flash",
    val imageProviderId: String = "firebase_ai",
    val imageModelName: String = "gemini-nano-banana-2.1",
    val imageEditingProviderId: String = "firebase_ai",
    val imageEditingModelName: String = "gemini-nano-banana-2.1",
    val videoProviderId: String = "google_veo",
    val videoModelName: String = "veo-2.0-generate-001",
    val videoGatewayBaseUrl: String = "",
    val imageGatewayBaseUrl: String = "",
    val chatGatewayBaseUrl: String = "",
    val geminiBackendMode: String = "auto_failover",
    val paidBillingProjectActive: Boolean = false,
    val fallbackChatProviderId: String = "firebase_vertex_ai",
    val fallbackChatModelName: String = "gemini-3.5-flash-lite",
    val dailyVideoLimit: Long = 6L,
    val videoCost10sTSh: Long = 800L,
    val videoCost15sTSh: Long = 1200L,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toRuntimeConfig(): RuntimeProviderConfig = RuntimeProviderConfig(
        chatProviderId = chatProviderId,
        chatModelName = chatModelName,
        geminiBackendMode = geminiBackendMode.ifBlank { "auto_failover" },
        paidBillingProjectActive = paidBillingProjectActive,
        fallbackChatProviderId = fallbackChatProviderId.ifBlank { "firebase_vertex_ai" },
        fallbackChatModelName = fallbackChatModelName.ifBlank { "gemini-3.5-flash-lite" },
        chatGatewayBaseUrl = chatGatewayBaseUrl,
        imageProviderId = imageProviderId,
        imageModelName = imageModelName,
        imageEditingProviderId = imageEditingProviderId,
        imageEditingModelName = imageEditingModelName,
        videoProviderId = videoProviderId,
        videoModelName = videoModelName,
        videoGatewayBaseUrl = videoGatewayBaseUrl,
        imageGatewayBaseUrl = imageGatewayBaseUrl,
        dailyVideoLimit = dailyVideoLimit.toInt().coerceIn(1, 100),
        videoCost10sTSh = videoCost10sTSh.toInt().coerceAtLeast(0),
        videoCost15sTSh = videoCost15sTSh.toInt().coerceAtLeast(0),
        updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

/**
 * Firestore synchronization for generation job metadata (never raw media bytes)
 * and admin-configurable AI provider/model routing.
 */
class FirestoreGenerationRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    )

    companion object {
        const val USERS_COLLECTION = "users"
        const val JOBS_SUBCOLLECTION = "generation_jobs"
        const val ADMIN_CONFIG_COLLECTION = "admin_config"
        const val PROVIDERS_DOC_ID = "generation_providers"
    }

    private fun currentAuthUid(): String? = try {
        Firebase.auth.currentUser?.uid
    } catch (_: Exception) {
        null
    }

    suspend fun saveGenerationJob(job: FirestoreGenerationJobDoc): Result<Unit> {
        val uid = currentAuthUid() ?: return Result.failure(IllegalStateException("User not signed in to Firebase."))
        val safeJobId = job.id.ifBlank { return Result.failure(IllegalArgumentException("Job ID required")) }
        val docPath = "$USERS_COLLECTION/$uid/$JOBS_SUBCOLLECTION/$safeJobId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "mediaType" to job.mediaType.take(24),
                "operationType" to job.operationType.take(40),
                "prompt" to job.prompt.take(2000),
                "aspectRatio" to job.aspectRatio.take(16),
                "resolution" to job.resolution.take(16),
                "providerId" to job.providerId.take(64),
                "modelName" to job.modelName.take(128),
                "status" to job.status.take(32),
                "videoUrl" to job.videoUrl?.take(1024),
                "localUri" to job.localUri?.take(512),
                "errorMessage" to job.errorMessage?.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.document(docPath).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserGenerationJobs(limitCount: Long = 50L): Flow<Result<List<FirestoreGenerationJobDoc>>> =
        callbackFlow<Result<List<FirestoreGenerationJobDoc>>> {
            val uid = currentAuthUid()
            if (uid == null) {
                trySend(Result.success(emptyList()))
                close()
                return@callbackFlow
            }
            val path = "$USERS_COLLECTION/$uid/$JOBS_SUBCOLLECTION"
            val registration = db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(JOBS_SUBCOLLECTION)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, path)
                        trySend(Result.failure(error))
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreGenerationJobDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } ?: emptyList()
                    trySend(Result.success(list))
                }
            awaitClose { registration.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            val fsErr = generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull() ?: err
            emit(Result.failure(fsErr))
        }

    suspend fun deleteGenerationJob(jobId: String): Result<Unit> {
        val uid = currentAuthUid() ?: return Result.failure(IllegalStateException("User not signed in to Firebase."))
        val docPath = "$USERS_COLLECTION/$uid/$JOBS_SUBCOLLECTION/$jobId"
        return try {
            db.document(docPath).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveRuntimeProviderConfig(config: RuntimeProviderConfig): Result<Unit> {
        val uid = currentAuthUid() ?: return Result.failure(IllegalStateException("Owner must sign in with Google to sync remote config."))
        val docPath = "$ADMIN_CONFIG_COLLECTION/$PROVIDERS_DOC_ID"
        return try {
            val docRef = db.document(docPath)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "chatProviderId" to config.chatProviderId,
                    "chatModelName" to config.chatModelName,
                    "geminiBackendMode" to config.geminiBackendMode,
                    "paidBillingProjectActive" to config.paidBillingProjectActive,
                    "fallbackChatProviderId" to config.fallbackChatProviderId,
                    "fallbackChatModelName" to config.fallbackChatModelName,
                    "chatGatewayBaseUrl" to config.chatGatewayBaseUrl,
                    "imageProviderId" to config.imageProviderId,
                    "imageModelName" to config.imageModelName,
                    "imageEditingProviderId" to config.imageEditingProviderId,
                    "imageEditingModelName" to config.imageEditingModelName,
                    "videoProviderId" to config.videoProviderId,
                    "videoModelName" to config.videoModelName,
                    "videoGatewayBaseUrl" to config.videoGatewayBaseUrl,
                    "imageGatewayBaseUrl" to config.imageGatewayBaseUrl,
                    "dailyVideoLimit" to config.dailyVideoLimit.toLong(),
                    "videoCost10sTSh" to config.videoCost10sTSh.toLong(),
                    "videoCost15sTSh" to config.videoCost15sTSh.toLong(),
                    "updatedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val createPayload = mapOf(
                    "chatProviderId" to config.chatProviderId,
                    "chatModelName" to config.chatModelName,
                    "geminiBackendMode" to config.geminiBackendMode,
                    "paidBillingProjectActive" to config.paidBillingProjectActive,
                    "fallbackChatProviderId" to config.fallbackChatProviderId,
                    "fallbackChatModelName" to config.fallbackChatModelName,
                    "chatGatewayBaseUrl" to config.chatGatewayBaseUrl,
                    "imageProviderId" to config.imageProviderId,
                    "imageModelName" to config.imageModelName,
                    "imageEditingProviderId" to config.imageEditingProviderId,
                    "imageEditingModelName" to config.imageEditingModelName,
                    "videoProviderId" to config.videoProviderId,
                    "videoModelName" to config.videoModelName,
                    "videoGatewayBaseUrl" to config.videoGatewayBaseUrl,
                    "imageGatewayBaseUrl" to config.imageGatewayBaseUrl,
                    "dailyVideoLimit" to config.dailyVideoLimit.toLong(),
                    "videoCost10sTSh" to config.videoCost10sTSh.toLong(),
                    "videoCost15sTSh" to config.videoCost15sTSh.toLong(),
                    "updatedByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeRuntimeProviderConfig(): Flow<RuntimeProviderConfig?> = callbackFlow<RuntimeProviderConfig?> {
        if (currentAuthUid() == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val docPath = "$ADMIN_CONFIG_COLLECTION/$PROVIDERS_DOC_ID"
        val registration = db.document(docPath)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, docPath)
                    trySend(null)
                    return@addSnapshotListener
                }
                val parsed = snapshot?.toObject(
                    FirestoreAdminProviderDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                trySend(parsed?.toRuntimeConfig())
            }
        awaitClose { registration.remove() }
    }.catch { err ->
        if (err is CancellationException) throw err
        emit(null)
    }
}
