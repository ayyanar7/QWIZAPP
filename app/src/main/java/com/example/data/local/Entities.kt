package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswer: String,
    val explanation: String,
    val difficulty: String,
    val languageType: String,
    val topic: String,
    val topicId: String,
    val imageId: String,
    val subject: String = "",
    val subjectId: String = ""
)

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val topicId: String,
    val name: String,
    val easyIdsCsv: String,
    val moderateIdsCsv: String,
    val difficultIdsCsv: String,
    val subject: String = "",
    val subjectId: String = ""
)

@Entity(tableName = "images")
data class ImageAssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val blobBase64: String
)

@Entity(tableName = "local_user")
data class LocalUserEntity(
    @PrimaryKey val id: Int = 1,
    val firebaseUid: String = "",
    val name: String,
    val dob: String,
    val mobile: String,
    val mobileHash: String,
    val email: String,
    val mpinHash: String,
    val subscriptionTier: String = "free",
    val lastLoginDate: String = "",
    val deviceIdHash: String = "",
    val trialStartMillis: Long = System.currentTimeMillis(),
    val trialDays: Int = 7,
    val hasPaidPro: Boolean = false,
    val lastPaymentId: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "test_attempts")
data class TestAttemptEntity(
    @PrimaryKey val attemptId: String,
    val title: String,
    val topicId: String,
    val difficulty: String,
    val dbTier: String,
    val totalQuestions: Int,
    val attemptedCount: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val markedCount: Int,
    val durationSeconds: Int,
    val timestampMillis: Long
)

@Entity(tableName = "attempt_answers", primaryKeys = ["attemptId", "questionId"])
data class AttemptAnswerEntity(
    val attemptId: String,
    val questionId: String,
    val topicId: String,
    val selectedOption: String?,
    val correctOption: String,
    val isCorrect: Boolean,
    val isMarked: Boolean
)

@Entity(tableName = "starred_questions")
data class StarredQuestionEntity(
    @PrimaryKey val questionId: String,
    val dbTier: String,
    val topicId: String,
    val starredAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_remarks")
data class RemarkEntity(
    @PrimaryKey val remarkId: String,
    val title: String,
    val note: String,
    val topicId: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "translation_cache", primaryKeys = ["questionId", "targetLanguage"])
data class TranslationCacheEntity(
    val questionId: String,
    val targetLanguage: String,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val explanation: String,
    val cachedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey val paymentId: String,
    val userId: String,
    val planType: String, // "monthly" | "annual"
    val paymentMethod: String, // "upi" | "card" | "netbanking" | "play_billing_demo"
    val amountInr: Int,
    val status: String, // "success"
    val deviceIdHash: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "contributions")
data class ContributionEntity(
    @PrimaryKey val contributionId: String,
    val userId: String,
    val category: String, // "question" | "feedback" | "donation"
    val subject: String,
    val message: String,
    val amountInr: Int = 0,
    val paymentMethod: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
