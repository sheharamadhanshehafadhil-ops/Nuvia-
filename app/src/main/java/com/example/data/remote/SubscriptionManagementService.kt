package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.dao.UserDao
import com.example.data.local.entity.UserEntity
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Date
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class SubscriptionExpiryCheckResult(
    val isExpired: Boolean,
    val isVideoGenerationAllowed: Boolean,
    val expiryDateMillis: Long,
    val currentTimestamp: Long = System.currentTimeMillis(),
    val planName: String = "Free Explorer",
    val subscriptionStatus: String = "NONE",
    val message: String
)

data class FirestoreSubscriptionData(
    val userId: String = "",
    val email: String = "",
    val planId: String = "free",
    val planName: String = "Free Explorer",
    val isVideoSubscribed: Boolean = false,
    val isPremium: Boolean = false,
    val subscriptionStatus: String = "NONE",
    val subscriptionPrice: String = "0",
    val expiryDate: Long = 0L,
    val renewalDate: Long = 0L,
    val lastCheckedTimestamp: Long = System.currentTimeMillis()
)

class SubscriptionManagementService(
    private val userDao: UserDao,
    private val customFirestore: FirebaseFirestore? = null,
    context: Context? = null
) {
    private val appContext = context?.applicationContext

    companion object {
        private const val TAG = "SubscriptionMgmtService"
        const val USERS_COLLECTION = "users"
    }

    private val firestore: FirebaseFirestore? by lazy {
        if (customFirestore != null) return@lazy customFirestore
        val ctx = appContext ?: return@lazy null
        try {
            val dbId = ctx.getString(R.string.firestore_database_id)
            if (dbId.isBlank()) null else FirebaseFirestore.getInstance(dbId)
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseFirestore unavailable: ${t.message}")
            null
        }
    }

    private fun resolveRemoteDocId(localUserId: String): String? {
        if (customFirestore != null) return localUserId
        return try {
            Firebase.auth.currentUser?.uid
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun checkUserExpiryAndEnforce(userId: String): SubscriptionExpiryCheckResult {
        val currentTimestamp = System.currentTimeMillis()
        val localUser = userDao.getUserByIdSync(userId)

        try {
            val fs = firestore
            val remoteDocId = resolveRemoteDocId(userId)
            if (fs != null && remoteDocId != null) {
                val docPath = "$USERS_COLLECTION/$remoteDocId"
                val userDoc = fs.document(docPath)
                    .get()
                    .awaitTask()

                if (userDoc.exists()) {
                    val expiryMillis = extractExpiryMillis(userDoc)
                    val status = userDoc.getString("subscriptionStatus") ?: localUser?.subscriptionStatus ?: "NONE"
                    val isSubscribedRemote = userDoc.getBoolean("isVideoSubscribed") == true ||
                        userDoc.getBoolean("isPremium") == true ||
                        status.equals("ACTIVE", ignoreCase = true)
                    val planName = userDoc.getString("planName") ?: localUser?.planName ?: "Free Explorer"

                    if (expiryMillis > 0L && currentTimestamp >= expiryMillis) {
                        Log.i(TAG, "User $userId subscription EXPIRED. Expiry=$expiryMillis, Now=$currentTimestamp.")

                        userDao.updateSubscriptionDetails(
                            userId = userId,
                            isSubscribed = false,
                            planName = "Free Explorer",
                            planId = "free",
                            status = "EXPIRED",
                            price = localUser?.subscriptionPrice ?: "0",
                            expiry = expiryMillis,
                            renewal = 0L
                        )

                        val updateMap = mapOf(
                            "isPremium" to false,
                            "isVideoSubscribed" to false,
                            "subscriptionStatus" to "EXPIRED",
                            "lastExpiredAt" to currentTimestamp,
                            "videoGenerationEnabled" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        try {
                            fs.document(docPath).update(updateMap).awaitTask()
                        } catch (writeErr: Exception) {
                            handleFirestoreError(writeErr, OperationType.UPDATE, docPath)
                        }

                        return SubscriptionExpiryCheckResult(
                            isExpired = true,
                            isVideoGenerationAllowed = false,
                            expiryDateMillis = expiryMillis,
                            currentTimestamp = currentTimestamp,
                            planName = planName,
                            subscriptionStatus = "EXPIRED",
                            message = "Kifurushi chako cha AI Video kimekwisha muda wake (Expired). Tarehe ya mwisho ya kulipia imefika. Uwezo wa kutengeneza video umezimwa hadi utakapolipia tena."
                        )
                    } else if (isSubscribedRemote) {
                        if (localUser != null && (!localUser.isVideoSubscribed || localUser.subscriptionStatus == "EXPIRED")) {
                            userDao.updateSubscriptionDetails(
                                userId = userId,
                                isSubscribed = true,
                                planName = planName,
                                planId = userDoc.getString("planId") ?: "monthly",
                                status = "ACTIVE",
                                price = userDoc.getString("subscriptionPrice") ?: "TSh 45,000",
                                expiry = expiryMillis,
                                renewal = expiryMillis
                            )
                        }

                        return SubscriptionExpiryCheckResult(
                            isExpired = false,
                            isVideoGenerationAllowed = true,
                            expiryDateMillis = expiryMillis,
                            currentTimestamp = currentTimestamp,
                            planName = planName,
                            subscriptionStatus = "ACTIVE",
                            message = "Subscription is active. AI Video Generation is enabled."
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$USERS_COLLECTION/$userId")
        }

        if (localUser != null) {
            val localExpiry = localUser.subscriptionExpiryDate
            val isLocallySubscribed = localUser.isPremium || localUser.isVideoSubscribed ||
                localUser.subscriptionStatus.startsWith("ACTIVE", ignoreCase = true)

            if (localExpiry > 0L && currentTimestamp >= localExpiry) {
                userDao.updateSubscriptionDetails(
                    userId = userId,
                    isSubscribed = false,
                    planName = "Free Explorer",
                    planId = "free",
                    status = "EXPIRED",
                    price = localUser.subscriptionPrice,
                    expiry = localExpiry,
                    renewal = 0L
                )
                return SubscriptionExpiryCheckResult(
                    isExpired = true,
                    isVideoGenerationAllowed = false,
                    expiryDateMillis = localExpiry,
                    currentTimestamp = currentTimestamp,
                    planName = localUser.planName,
                    subscriptionStatus = "EXPIRED",
                    message = "Kifurushi chako cha AI Video kimekwisha muda wake (Expired). Uwezo wa kutengeneza video umezimwa hadi utakapolipia tena."
                )
            } else if (isLocallySubscribed) {
                return SubscriptionExpiryCheckResult(
                    isExpired = false,
                    isVideoGenerationAllowed = true,
                    expiryDateMillis = localExpiry,
                    currentTimestamp = currentTimestamp,
                    planName = localUser.planName,
                    subscriptionStatus = "ACTIVE",
                    message = "Subscription is active."
                )
            }
        }

        return SubscriptionExpiryCheckResult(
            isExpired = false,
            isVideoGenerationAllowed = false,
            expiryDateMillis = 0L,
            currentTimestamp = currentTimestamp,
            planName = "Free Explorer",
            subscriptionStatus = "NONE",
            message = "AI Video Generation requires an active Video subscription."
        )
    }

    suspend fun isVideoGenerationAllowed(userId: String): Result<Boolean> {
        val result = checkUserExpiryAndEnforce(userId)
        return if (result.isVideoGenerationAllowed) {
            Result.success(true)
        } else {
            Result.failure(Exception(result.message))
        }
    }

    suspend fun syncSubscriptionToFirestore(user: UserEntity): Result<Unit> {
        val fs = firestore ?: return Result.success(Unit)
        val remoteDocId = resolveRemoteDocId(user.id) ?: return Result.success(Unit)
        val docPath = "$USERS_COLLECTION/$remoteDocId"

        return try {
            val docRef = fs.document(docPath)
            val existing = docRef.get().awaitTask()

            if (existing.exists()) {
                val updateData = mapOf(
                    "email" to user.email,
                    "displayName" to user.displayName,
                    "planId" to user.planId,
                    "planName" to user.planName,
                    "isPremium" to user.isPremium,
                    "isVideoSubscribed" to user.isVideoSubscribed,
                    "subscriptionStatus" to user.subscriptionStatus,
                    "subscriptionPrice" to user.subscriptionPrice,
                    "subscriptionExpiryDate" to user.subscriptionExpiryDate,
                    "subscriptionRenewalDate" to user.subscriptionRenewalDate,
                    "videoGenerationEnabled" to (user.isPremium || user.isVideoSubscribed),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateData).awaitTask()
            } else {
                val createData = mapOf(
                    "uid" to remoteDocId,
                    "email" to user.email,
                    "displayName" to user.displayName,
                    "planId" to user.planId,
                    "planName" to user.planName,
                    "isPremium" to user.isPremium,
                    "isVideoSubscribed" to user.isVideoSubscribed,
                    "subscriptionStatus" to user.subscriptionStatus,
                    "subscriptionPrice" to user.subscriptionPrice,
                    "subscriptionExpiryDate" to user.subscriptionExpiryDate,
                    "subscriptionRenewalDate" to user.subscriptionRenewalDate,
                    "videoGenerationEnabled" to (user.isPremium || user.isVideoSubscribed),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createData).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeFirestoreSubscription(userId: String): Flow<FirestoreSubscriptionData?> = callbackFlow {
        val fs = firestore
        val remoteDocId = resolveRemoteDocId(userId)
        if (fs == null || remoteDocId == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val docPath = "$USERS_COLLECTION/$remoteDocId"
        var listener: ListenerRegistration? = null
        try {
            listener = fs.document(docPath)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.GET, docPath)
                        return@addSnapshotListener
                    }
                    if (snapshot != null && snapshot.exists()) {
                        val expiry = extractExpiryMillis(snapshot)
                        val data = FirestoreSubscriptionData(
                            userId = remoteDocId,
                            email = snapshot.getString("email") ?: "",
                            planId = snapshot.getString("planId") ?: "free",
                            planName = snapshot.getString("planName") ?: "Free Explorer",
                            isVideoSubscribed = snapshot.getBoolean("isVideoSubscribed") ?: false,
                            isPremium = snapshot.getBoolean("isPremium") ?: false,
                            subscriptionStatus = snapshot.getString("subscriptionStatus") ?: "NONE",
                            subscriptionPrice = snapshot.getString("subscriptionPrice") ?: "0",
                            expiryDate = expiry,
                            renewalDate = (snapshot.get("subscriptionRenewalDate") as? Number)?.toLong() ?: 0L,
                            lastCheckedTimestamp = System.currentTimeMillis()
                        )
                        trySend(data)
                    } else {
                        trySend(null)
                    }
                }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            trySend(null)
        }

        awaitClose {
            listener?.remove()
        }
    }

    private fun extractExpiryMillis(doc: DocumentSnapshot): Long {
        return when (val raw = doc.get("subscriptionExpiryDate")) {
            is Timestamp -> raw.toDate().time
            is Long -> raw
            is Number -> raw.toLong()
            is Date -> raw.time
            else -> {
                when (val alt = doc.get("expiryDate")) {
                    is Timestamp -> alt.toDate().time
                    is Long -> alt
                    is Number -> alt.toLong()
                    is Date -> alt.time
                    else -> 0L
                }
            }
        }
    }
}

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exception ->
        if (cont.isActive) cont.resumeWithException(exception)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}
