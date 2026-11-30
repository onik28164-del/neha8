package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

class VoiceRecognitionManager(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listenGeneration = AtomicLong(0L)
    private var recognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private var onFinalResult: ((String) -> Unit)? = null
    private var onErrorOrSilence: ((Int) -> Unit)? = null

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(
        languageTag: String? = null,
        onResult: (String) -> Unit,
        onFailure: (Int) -> Unit
    ) {
        if (!isAvailable()) {
            onFailure(SpeechRecognizer.ERROR_CLIENT)
            return
        }
        runOnMainThread {
            stopListeningInternal()
            val currentGen = listenGeneration.incrementAndGet()
            onFinalResult = onResult
            onErrorOrSilence = onFailure

            val sr = runCatching {
                SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            }.getOrNull()
            if (sr == null) {
                onErrorOrSilence?.invoke(SpeechRecognizer.ERROR_CLIENT)
                clearCallbacks()
                return@runOnMainThread
            }
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (listenGeneration.get() != currentGen) return
                    _isListening.value = true
                    _partialText.value = ""
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    if (listenGeneration.get() != currentGen) return
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _rmsLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (listenGeneration.get() != currentGen) return
                    _isListening.value = false
                    _rmsLevel.value = 0f
                }

                override fun onError(error: Int) {
                    if (listenGeneration.get() != currentGen) return
                    listenGeneration.incrementAndGet()
                    val failureCb = onErrorOrSilence
                    clearCallbacks()
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    _partialText.value = ""
                    destroyRecognizerSafely()
                    failureCb?.invoke(error)
                }

                override fun onResults(results: Bundle?) {
                    if (listenGeneration.get() != currentGen) return
                    listenGeneration.incrementAndGet()
                    val successCb = onFinalResult
                    val failureCb = onErrorOrSilence
                    clearCallbacks()
                    _isListening.value = false
                    _rmsLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty().trim()
                    _partialText.value = ""
                    destroyRecognizerSafely()
                    if (text.isNotBlank()) {
                        successCb?.invoke(text)
                    } else {
                        failureCb?.invoke(SpeechRecognizer.ERROR_NO_MATCH)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (listenGeneration.get() != currentGen) return
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) {
                        _partialText.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                if (!languageTag.isNullOrBlank()) {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                }
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1100L)
            }
            _isListening.value = true
            runCatching {
                sr.startListening(intent)
            }.onFailure {
                listenGeneration.incrementAndGet()
                val failureCb = onErrorOrSilence
                clearCallbacks()
                _isListening.value = false
                destroyRecognizerSafely()
                failureCb?.invoke(SpeechRecognizer.ERROR_CLIENT)
            }
        }
    }

    fun stopListening() {
        listenGeneration.incrementAndGet()
        clearCallbacks()
        _isListening.value = false
        _rmsLevel.value = 0f
        _partialText.value = ""
        runOnMainThread {
            stopListeningInternal()
        }
    }

    private fun stopListeningInternal() {
        _isListening.value = false
        _rmsLevel.value = 0f
        _partialText.value = ""
        clearCallbacks()
        destroyRecognizerSafely()
    }

    private fun destroyRecognizerSafely() {
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            recognizer = null
        }
    }

    private fun clearCallbacks() {
        onFinalResult = null
        onErrorOrSilence = null
    }

    private fun runOnMainThread(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}

