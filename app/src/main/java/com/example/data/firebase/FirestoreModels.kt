package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val dob: String = "",
    val mobile: String = "",
    val mobileHash: String = "",
    val email: String = "",
    val mpinHash: String = "",
    val preferredLanguage: String = "en",
    val themeMode: String = "system",
    val audioEnabled: Boolean = true,
    val subscriptionTier: String = "free",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTestAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val topicId: String = "",
    val difficulty: String = "all",
    val dbTier: String = "free",
    val totalQuestions: Long = 0L,
    val attemptedCount: Long = 0L,
    val correctCount: Long = 0L,
    val wrongCount: Long = 0L,
    val markedCount: Long = 0L,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStudyRemark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val note: String = "",
    val topicId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStarredQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val dbTier: String = "free",
    val topicId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
