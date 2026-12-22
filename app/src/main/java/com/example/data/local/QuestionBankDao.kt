package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionBankDao {
    @Query("SELECT * FROM questions ORDER BY topicId, id")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions ORDER BY topicId, id")
    suspend fun getAllQuestions(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id = :id LIMIT 1")
    suspend fun getQuestionById(id: String): QuestionEntity?

    @Query("SELECT * FROM questions WHERE topicId = :topicId ORDER BY id")
    suspend fun getQuestionsByTopic(topicId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE topicId = :topicId AND difficulty = :difficulty ORDER BY id")
    suspend fun getQuestionsByTopicAndDifficulty(topicId: String, difficulty: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId ORDER BY topicId, id")
    suspend fun getQuestionsBySubject(subjectId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId AND difficulty = :difficulty ORDER BY topicId, id")
    suspend fun getQuestionsBySubjectAndDifficulty(subjectId: String, difficulty: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE difficulty = :difficulty ORDER BY topicId, id")
    suspend fun getQuestionsByDifficulty(difficulty: String): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionCount(): Int

    @Query("SELECT * FROM topics ORDER BY name")
    fun observeAllTopics(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics ORDER BY name")
    suspend fun getAllTopics(): List<TopicEntity>

    @Query("SELECT * FROM images WHERE id = :imageId LIMIT 1")
    suspend fun getImageById(imageId: String): ImageAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<TopicEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImages(images: List<ImageAssetEntity>)

    @Query("DELETE FROM questions")
    suspend fun clearQuestions()

    @Query("DELETE FROM topics")
    suspend fun clearTopics()

    @Query("DELETE FROM images")
    suspend fun clearImages()
}
