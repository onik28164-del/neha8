package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.remote.ElevenLabsApiClient
import com.example.data.security.ElevenLabsConfig
import com.example.data.security.VoiceLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

class AudioPlaybackManager(
    private val context: Context,
    private val elevenLabsClient: ElevenLabsApiClient = ElevenLabsApiClient()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var pulseJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var onPlaybackCompletedCallback: (() -> Unit)? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _voiceSourceLabel = MutableStateFlow("ElevenLabs")
    val voiceSourceLabel: StateFlow<String> = _voiceSourceLabel.asStateFlow()

    private val _speakingAmplitude = MutableStateFlow(0f)
    val speakingAmplitude: StateFlow<Float> = _speakingAmplitude.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }.apply {
            setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    startAmplitudePulse()
                }

                override fun onDone(utteranceId: String?) {
                    scope.launch {
                        stopInternal()
                        onPlaybackCompletedCallback?.invoke()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    scope.launch {
                        stopInternal()
                        onPlaybackCompletedCallback?.invoke()
                    }
                }
            })
        }
    }

    suspend fun speak(
        text: String,
        elevenLabsConfig: ElevenLabsConfig,
        voiceLanguage: VoiceLanguage,
        allowDeviceFallback: Boolean,
        voiceSpeed: Float = 1.0f,
        voicePitch: Float = 1.0f,
        detectedLocaleTag: String? = null,
        onError: (String) -> Unit = {},
        onComplete: () -> Unit = {}
    ) {
        stopSpeaking()
        if (text.isBlank()) {
            onComplete()
            return
        }
        onPlaybackCompletedCallback = onComplete

        val clampedSpeed = voiceSpeed.coerceIn(0.75f, 1.35f)
        val clampedPitch = voicePitch.coerceIn(0.80f, 1.25f)

        if (elevenLabsConfig.apiKey.isNotBlank()) {
            val audioFile = File(context.cacheDir, "tts_nehastyle_${System.currentTimeMillis()}.mp3")
            val result = elevenLabsClient.synthesizeToFile(
                apiKey = elevenLabsConfig.apiKey,
                voiceId = elevenLabsConfig.voiceId,
                modelId = elevenLabsConfig.modelId,
                text = text,
                outputFile = audioFile,
                speed = clampedSpeed.coerceIn(0.7f, 1.2f)
            )
            result.onSuccess { file ->
                _voiceSourceLabel.value = "ElevenLabs (${elevenLabsConfig.voiceName.substringBefore(" ")})"
                val residualSpeed = if (clampedSpeed > 1.2f) clampedSpeed / 1.2f else 1.0f
                playAudioFile(file, residualSpeed, clampedPitch, onError)
                return
            }.onFailure { err ->
                onError("ElevenLabs error: ${err.localizedMessage ?: "Audio generation failed."}")
                if (!allowDeviceFallback) {
                    onComplete()
                    return
                }
            }
        }

        if (allowDeviceFallback && ttsReady) {
            _voiceSourceLabel.value = "Device TTS"
            val localeTag = when (voiceLanguage) {
                VoiceLanguage.AUTO, VoiceLanguage.MATCH_CHAT -> {
                    detectedLocaleTag ?: LanguageDetector.detectLanguage(text).localeTag
                }
                else -> voiceLanguage.speechLocale
            }
            tts?.language = LanguageDetector.localeForTag(localeTag)
            tts?.setSpeechRate(clampedSpeed)
            tts?.setPitch(clampedPitch)
            _isSpeaking.value = true
            startAmplitudePulse()
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nehastyle_utt_${System.currentTimeMillis()}")
        } else {
            onError("Configure ElevenLabs API key in Settings for realistic AI speech.")
            onComplete()
        }
    }

    private fun playAudioFile(
        file: File,
        speed: Float,
        pitch: Float,
        onError: (String) -> Unit
    ) {
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    runCatching {
                        if (speed != 1.0f || pitch != 1.0f) {
                            mp.playbackParams = PlaybackParams().setSpeed(speed).setPitch(pitch)
                        }
                    }
                    _isSpeaking.value = true
                    startAmplitudePulse()
                    mp.start()
                }
                setOnCompletionListener {
                    file.delete()
                    stopInternal()
                    onPlaybackCompletedCallback?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    file.delete()
                    stopInternal()
                    onError("Unable to play ElevenLabs audio stream.")
                    onPlaybackCompletedCallback?.invoke()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            file.delete()
            stopInternal()
            onError(e.localizedMessage ?: "Audio playback failed.")
            onPlaybackCompletedCallback?.invoke()
        }
    }

    fun stopSpeaking() {
        onPlaybackCompletedCallback = null
        stopInternal()
    }

    private fun stopInternal() {
        pulseJob?.cancel()
        pulseJob = null
        _speakingAmplitude.value = 0f
        _isSpeaking.value = false
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    private fun startAmplitudePulse() {
        pulseJob?.cancel()
        pulseJob = scope.launch {
            while (_isSpeaking.value) {
                _speakingAmplitude.value = 0.35f + Random.nextFloat() * 0.65f
                delay(90L)
            }
            _speakingAmplitude.value = 0f
        }
    }

    fun release() {
        stopSpeaking()
        tts?.shutdown()
        tts = null
    }
}
