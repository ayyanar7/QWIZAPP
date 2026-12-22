package com.example.data.ai

import android.util.Log
import com.example.data.local.QuestionEntity
import com.example.data.local.TranslationCacheEntity
import com.example.data.local.UserDao
import com.example.data.model.AppLanguage
import com.example.data.model.TranslatedContent
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "QuestionTranslator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class QuestionTranslator(private val userDao: UserDao) {

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string(description = "Translated exam question text"),
            "optionA" to Schema.string(description = "Translated option A text"),
            "optionB" to Schema.string(description = "Translated option B text"),
            "optionC" to Schema.string(description = "Translated option C text"),
            "optionD" to Schema.string(description = "Translated option D text"),
            "explanation" to Schema.string(description = "Translated answer explanation")
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary translation timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary translation transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun translateQuestion(
        question: QuestionEntity,
        targetLanguage: AppLanguage,
        forceRefresh: Boolean = false
    ): Result<TranslatedContent> {
        if (question.languageType.equals(targetLanguage.code, ignoreCase = true)) {
            return Result.success(
                TranslatedContent(
                    languageCode = targetLanguage.code,
                    question = question.question,
                    optionA = question.optionA,
                    optionB = question.optionB,
                    optionC = question.optionC,
                    optionD = question.optionD,
                    explanation = question.explanation
                )
            )
        }

        if (!forceRefresh) {
            val cached = userDao.getTranslation(question.id, targetLanguage.code)
            if (cached != null) {
                return Result.success(
                    TranslatedContent(
                        languageCode = cached.targetLanguage,
                        question = cached.question,
                        optionA = cached.optionA,
                        optionB = cached.optionB,
                        optionC = cached.optionC,
                        optionD = cached.optionD,
                        explanation = cached.explanation
                    )
                )
            }
        }

        val sourceLang = AppLanguage.fromCode(question.languageType)
        val prompt = """
            Translate the following competitive exam multiple-choice question accurately from ${sourceLang.fullName} into ${targetLanguage.fullName}.
            Keep mathematical expressions, numbers, units, and proper nouns accurate. Return clean natural ${targetLanguage.fullName} script.

            Question: ${question.question}
            Option A: ${question.optionA}
            Option B: ${question.optionB}
            Option C: ${question.optionC}
            Option D: ${question.optionD}
            Explanation: ${question.explanation}
        """.trimIndent()

        return try {
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Translation returned empty response."))
            }
            val json = JSONObject(jsonString)
            val result = TranslatedContent(
                languageCode = targetLanguage.code,
                question = json.optString("question", question.question),
                optionA = json.optString("optionA", question.optionA),
                optionB = json.optString("optionB", question.optionB),
                optionC = json.optString("optionC", question.optionC),
                optionD = json.optString("optionD", question.optionD),
                explanation = json.optString("explanation", question.explanation)
            )
            userDao.saveTranslation(
                TranslationCacheEntity(
                    questionId = question.id,
                    targetLanguage = targetLanguage.code,
                    question = result.question,
                    optionA = result.optionA,
                    optionB = result.optionB,
                    optionC = result.optionC,
                    optionD = result.optionD,
                    explanation = result.explanation
                )
            )
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out after fallback", e)
            Result.failure(IllegalStateException("Translation timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation failed for ${question.id} -> ${targetLanguage.code}", e)
            Result.failure(e)
        }
    }
}
