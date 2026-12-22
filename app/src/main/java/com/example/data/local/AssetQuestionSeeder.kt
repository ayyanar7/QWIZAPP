package com.example.data.local

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AssetQuestionSeeder"

/**
 * Parses the asset JSON format:
 *   Questions: { id: { Id, Question, Option A..D, Correct Answer, Explanation, Difficulty level, language type, Subject, Subject ID, Topic, Topic ID, Image ID } }
 *   Topic:     { topicId: { name, subject, subjectId, easy: [...], moderate: [...], difficult: [...] } }
 *   Images:    { id: { name, blob } }
 *
 * Strictly executes once on first launch after install; retries only if previous seed did not complete.
 */
class AssetQuestionSeeder(
    private val context: Context,
    private val freeDb: FreeQuestionDatabase,
    private val proDb: ProQuestionDatabase,
    private val prefs: AppPreferences
) {
    suspend fun ensureSeeded(forceReseed: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val freeDone = prefs.isFreeSeedCompleted() && freeDb.questionDao().getQuestionCount() > 0
            if (forceReseed || !freeDone) {
                seedDatabase(
                    assetFile = "questions_free.json",
                    db = freeDb,
                    dao = freeDb.questionDao(),
                    onCompleted = { prefs.setFreeSeedCompleted(true) }
                )
            }

            val proDone = prefs.isProSeedCompleted() && proDb.questionDao().getQuestionCount() > 0
            if (forceReseed || !proDone) {
                seedDatabase(
                    assetFile = "questions_pro.json",
                    db = proDb,
                    dao = proDb.questionDao(),
                    onCompleted = { prefs.setProSeedCompleted(true) }
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to seed question databases from assets", e)
            Result.failure(e)
        }
    }

    private suspend fun <T : androidx.room.RoomDatabase> seedDatabase(
        assetFile: String,
        db: T,
        dao: QuestionBankDao,
        onCompleted: suspend () -> Unit
    ) {
        val rawJson = context.assets.open(assetFile).bufferedReader().use { it.readText() }
        val root = JSONObject(rawJson)

        val questionsObj = root.optJSONObject("Questions") ?: JSONObject()
        val questions = mutableListOf<QuestionEntity>()
        val qKeys = questionsObj.keys()
        while (qKeys.hasNext()) {
            val key = qKeys.next()
            val q = questionsObj.optJSONObject(key) ?: continue
            questions += QuestionEntity(
                id = q.optString("Id", key),
                question = q.optString("Question", ""),
                optionA = q.optString("Option A", ""),
                optionB = q.optString("Option B", ""),
                optionC = q.optString("Option C", ""),
                optionD = q.optString("Option D", ""),
                correctAnswer = q.optString("Correct Answer", "A").uppercase().take(1),
                explanation = q.optString("Explanation", ""),
                difficulty = q.optString("Difficulty level", "easy").lowercase(),
                languageType = q.optString("language type", "en").lowercase(),
                topic = q.optString("Topic", "General"),
                topicId = q.optString("Topic ID", "TOP_GENERAL"),
                imageId = q.optString("Image ID", ""),
                subject = q.optString("Subject", "").ifBlank { q.optString("Topic", "General") },
                subjectId = q.optString("Subject ID", "").ifBlank { "SUB_" + q.optString("Topic ID", "GENERAL").removePrefix("TOP_") }
            )
        }

        val topicsObj = root.optJSONObject("Topic") ?: JSONObject()
        val topics = mutableListOf<TopicEntity>()
        val tKeys = topicsObj.keys()
        while (tKeys.hasNext()) {
            val topicId = tKeys.next()
            val t = topicsObj.optJSONObject(topicId) ?: continue
            val easyList = t.optJSONArray("easy").toStringList()
            val moderateList = t.optJSONArray("moderate").toStringList()
            val difficultList = t.optJSONArray("difficult").toStringList()
            val inferredName = t.optString("name", "").ifBlank {
                questions.firstOrNull { it.topicId == topicId }?.topic ?: topicId
            }
            val sampleQ = questions.firstOrNull { it.topicId == topicId }
            val inferredSubject = t.optString("subject", "").ifBlank { sampleQ?.subject ?: inferredName }
            val inferredSubjectId = t.optString("subjectId", "").ifBlank { sampleQ?.subjectId ?: "SUB_${topicId.removePrefix("TOP_")}" }
            topics += TopicEntity(
                topicId = topicId,
                name = inferredName,
                easyIdsCsv = easyList.joinToString(","),
                moderateIdsCsv = moderateList.joinToString(","),
                difficultIdsCsv = difficultList.joinToString(","),
                subject = inferredSubject,
                subjectId = inferredSubjectId
            )
        }

        val imagesObj = root.optJSONObject("Images") ?: JSONObject()
        val images = mutableListOf<ImageAssetEntity>()
        val iKeys = imagesObj.keys()
        while (iKeys.hasNext()) {
            val imgId = iKeys.next()
            val img = imagesObj.optJSONObject(imgId) ?: continue
            images += ImageAssetEntity(
                id = imgId,
                name = img.optString("name", imgId),
                blobBase64 = img.optString("blob", "")
            )
        }

        // Write atomically so partial runs never mark seed complete
        db.withTransaction {
            dao.clearQuestions()
            dao.clearTopics()
            dao.clearImages()
            dao.insertQuestions(questions)
            dao.insertTopics(topics)
            dao.insertImages(images)
        }
        onCompleted()
        Log.d(TAG, "Seeded $assetFile -> ${questions.size} questions, ${topics.size} topics, ${images.size} images")
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx -> optString(idx).takeIf { it.isNotBlank() } }
    }
}
