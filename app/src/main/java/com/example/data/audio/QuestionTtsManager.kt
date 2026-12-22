package com.example.data.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "QuestionTtsManager"

class QuestionTtsManager(context: Context) {
    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                isReady = status == TextToSpeech.SUCCESS
                if (isReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _speakingId.value = utteranceId
                        }

                        override fun onDone(utteranceId: String?) {
                            if (_speakingId.value == utteranceId) _speakingId.value = null
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (_speakingId.value == utteranceId) _speakingId.value = null
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (_speakingId.value == utteranceId) _speakingId.value = null
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to initialize TextToSpeech", e)
        }
    }

    fun speak(
        utteranceId: String,
        text: String,
        language: AppLanguage,
        speechRate: Float
    ) {
        val engine = tts ?: return
        if (!isReady) {
            Log.w(TAG, "TTS not ready yet")
            return
        }
        if (_speakingId.value == utteranceId) {
            stop()
            return
        }
        val locale = Locale.forLanguageTag(language.localeTag)
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.forLanguageTag("en-IN"))
        }
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.5f))
        _speakingId.value = utteranceId
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _speakingId.value = null
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        _speakingId.value = null
    }
}
