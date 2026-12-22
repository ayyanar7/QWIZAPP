package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun checkMobileRegistered(mobileHash: String): Result<Boolean> {
        val path = "mobileHashes/$mobileHash"
        return try {
            requireUserId()
            val snapshot = db.collection("mobileHashes").document(mobileHash).get().await()
            Result.success(snapshot.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserProfile(): Result<FirestoreUserProfile?> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val doc = db.collection("users").document(uid).get().await()
            val profile = doc.toObject(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAppConfig(): Result<FirestoreAppConfig?> {
        val path = "appConfig/settings"
        return try {
            requireUserId()
            val doc = db.collection("appConfig").document("settings").get().await()
            if (!doc.exists()) return Result.success(null)
            Result.success(doc.toObject(FirestoreAppConfig::class.java))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun getOrRegisterDeviceTrial(deviceIdHash: String, nowMillis: Long): Result<Long> {
        val path = "deviceTrials/$deviceIdHash"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("deviceTrials").document(deviceIdHash)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.getLong("firstAccessMillis") ?: nowMillis
                Result.success(existing)
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "firstAccessMillis" to nowMillis,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(nowMillis)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun registerUserWithMobileIndex(
        name: String,
        dob: String,
        mobile: String,
        mobileHash: String,
        email: String,
        mpinHash: String,
        preferredLanguage: String,
        themeMode: String,
        audioEnabled: Boolean,
        subscriptionTier: String,
        deviceIdHash: String = "",
        trialStartMillis: Long = System.currentTimeMillis(),
        hasPaidPro: Boolean = false
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val hashRef = db.collection("mobileHashes").document(mobileHash)
            path = userRef.path

            val userPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "name" to name.trim().take(100),
                "dob" to dob.trim().take(20),
                "mobile" to mobile.trim().take(20),
                "mobileHash" to mobileHash,
                "email" to email.trim().take(150),
                "mpinHash" to mpinHash,
                "preferredLanguage" to preferredLanguage,
                "themeMode" to themeMode,
                "audioEnabled" to audioEnabled,
                "subscriptionTier" to subscriptionTier,
                "trialStartMillis" to trialStartMillis,
                "hasPaidPro" to hasPaidPro,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (deviceIdHash.length == 64) {
                userPayload["deviceIdHash"] = deviceIdHash
            }
            val hashPayload = mapOf(
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val existingHash = hashRef.get().await()
            val batch = db.batch()
            if (!existingHash.exists()) {
                batch.set(hashRef, hashPayload)
            }
            val existingUser = userRef.get().await()
            if (existingUser.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "name" to name.trim().take(100),
                    "dob" to dob.trim().take(20),
                    "mobile" to mobile.trim().take(20),
                    "mobileHash" to mobileHash,
                    "email" to email.trim().take(150),
                    "mpinHash" to mpinHash,
                    "preferredLanguage" to preferredLanguage,
                    "themeMode" to themeMode,
                    "audioEnabled" to audioEnabled,
                    "subscriptionTier" to subscriptionTier,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (deviceIdHash.length == 64) {
                    updates["deviceIdHash"] = deviceIdHash
                }
                batch.update(userRef, updates)
            } else {
                batch.set(userRef, userPayload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        preferredLanguage: String? = null,
        themeMode: String? = null,
        audioEnabled: Boolean? = null,
        subscriptionTier: String? = null,
        deviceIdHash: String? = null,
        trialStartMillis: Long? = null,
        hasPaidPro: Boolean? = null,
        lastPaymentId: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            preferredLanguage?.let { updates["preferredLanguage"] = it }
            themeMode?.let { updates["themeMode"] = it }
            audioEnabled?.let { updates["audioEnabled"] = it }
            subscriptionTier?.let { updates["subscriptionTier"] = it }
            deviceIdHash?.takeIf { it.length == 64 }?.let { updates["deviceIdHash"] = it }
            trialStartMillis?.let { updates["trialStartMillis"] = it }
            hasPaidPro?.let { updates["hasPaidPro"] = it }
            lastPaymentId?.takeIf { it.isNotBlank() }?.let { updates["lastPaymentId"] = it.take(128) }
            userRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPayment(
        paymentId: String,
        planType: String,
        paymentMethod: String,
        amountInr: Int,
        deviceIdHash: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/$paymentId"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val payRef = userRef.collection("payments").document(paymentId)
            path = payRef.path

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "planType" to planType,
                "paymentMethod" to paymentMethod,
                "amountInr" to amountInr,
                "status" to "success",
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (deviceIdHash.length == 64) {
                payload["deviceIdHash"] = deviceIdHash
            }

            val batch = db.batch()
            batch.set(payRef, payload)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "subscriptionTier" to "pro",
                    "hasPaidPro" to true,
                    "lastPaymentId" to paymentId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (deviceIdHash.length == 64) {
                    updates["deviceIdHash"] = deviceIdHash
                }
                batch.update(userRef, updates)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchPayments(): Result<List<FirestorePaymentRecord>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/payments"
        return try {
            val snap = db.collection("users").document(uid).collection("payments").get().await()
            val list = snap.toObjects(FirestorePaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveContribution(
        contributionId: String,
        category: String,
        subject: String,
        message: String,
        amountInr: Int,
        paymentMethod: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/contributions/$contributionId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("contributions").document(contributionId)
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "category" to category,
                "subject" to subject.trim().take(120),
                "message" to message.trim().take(1500),
                "amountInr" to amountInr.coerceAtLeast(0),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (paymentMethod.isNotBlank()) {
                payload["paymentMethod"] = paymentMethod.take(40)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchContributions(): Result<List<FirestoreContribution>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/contributions"
        return try {
            val snap = db.collection("users").document(uid).collection("contributions").get().await()
            val list = snap.toObjects(FirestoreContribution::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveAttempt(
        attemptId: String,
        title: String,
        topicId: String,
        difficulty: String,
        dbTier: String,
        totalQuestions: Int,
        attemptedCount: Int,
        correctCount: Int,
        wrongCount: Int,
        markedCount: Int,
        durationSeconds: Int
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attempts/$attemptId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("attempts").document(attemptId)
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(120),
                "topicId" to topicId.trim().take(64),
                "difficulty" to difficulty,
                "dbTier" to dbTier,
                "totalQuestions" to totalQuestions,
                "attemptedCount" to attemptedCount,
                "correctCount" to correctCount,
                "wrongCount" to wrongCount,
                "markedCount" to markedCount,
                "durationSeconds" to durationSeconds,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertRemark(
        remarkId: String,
        title: String,
        note: String,
        topicId: String,
        isNew: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/remarks/$remarkId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("remarks").document(remarkId)
            path = docRef.path
            if (isNew) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "title" to title.trim().take(120),
                    "note" to note.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (topicId.isNotBlank()) payload["topicId"] = topicId.take(64)
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to title.trim().take(120),
                    "note" to note.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (topicId.isNotBlank()) updates["topicId"] = topicId.take(64)
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRemark(remarkId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/remarks/$remarkId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("remarks").document(remarkId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setStarredQuestion(questionId: String, dbTier: String, topicId: String, starred: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/starred/$questionId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("starred").document(questionId)
            path = docRef.path
            if (starred) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "questionId" to questionId.take(64),
                        "dbTier" to dbTier,
                        "topicId" to topicId.take(64),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeRemarks(): Flow<List<FirestoreStudyRemark>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/remarks"
        emitAll(
            db.collection("users").document(uid).collection("remarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FirestoreStudyRemark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }
}
