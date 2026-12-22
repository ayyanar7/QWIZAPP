package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM local_user WHERE id = 1 LIMIT 1")
    fun observeUser(): Flow<LocalUserEntity?>

    @Query("SELECT * FROM local_user WHERE id = 1 LIMIT 1")
    suspend fun getUser(): LocalUserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUser(user: LocalUserEntity)

    @Query("UPDATE local_user SET lastLoginDate = :date WHERE id = 1")
    suspend fun updateLastLoginDate(date: String)

    @Query("UPDATE local_user SET subscriptionTier = :tier, updatedAtMillis = :now WHERE id = 1")
    suspend fun updateSubscriptionTier(tier: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM local_user")
    suspend fun clearUser()

    // Attempts
    @Query("SELECT * FROM test_attempts ORDER BY timestampMillis DESC")
    fun observeAttempts(): Flow<List<TestAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: TestAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttemptAnswers(answers: List<AttemptAnswerEntity>)

    @Query("SELECT * FROM attempt_answers WHERE attemptId = :attemptId")
    suspend fun getAnswersForAttempt(attemptId: String): List<AttemptAnswerEntity>

    @Query("SELECT * FROM attempt_answers")
    fun observeAllAttemptAnswers(): Flow<List<AttemptAnswerEntity>>

    // Starred
    @Query("SELECT * FROM starred_questions ORDER BY starredAtMillis DESC")
    fun observeStarred(): Flow<List<StarredQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun starQuestion(starred: StarredQuestionEntity)

    @Query("DELETE FROM starred_questions WHERE questionId = :questionId")
    suspend fun unstarQuestion(questionId: String)

    // Remarks
    @Query("SELECT * FROM study_remarks ORDER BY updatedAtMillis DESC")
    fun observeRemarks(): Flow<List<RemarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRemark(remark: RemarkEntity)

    @Query("DELETE FROM study_remarks WHERE remarkId = :remarkId")
    suspend fun deleteRemark(remarkId: String)

    // Translation Cache
    @Query("SELECT * FROM translation_cache WHERE questionId = :questionId AND targetLanguage = :targetLang LIMIT 1")
    suspend fun getTranslation(questionId: String, targetLang: String): TranslationCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTranslation(cache: TranslationCacheEntity)

    @Query("SELECT * FROM translation_cache WHERE targetLanguage = :targetLang")
    suspend fun getTranslationsForLanguage(targetLang: String): List<TranslationCacheEntity>
}
