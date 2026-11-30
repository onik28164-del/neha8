package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.remote.ElevenLabsApiClient
import com.example.data.security.ElevenLabsConfig
import com.example.data.security.VoiceLanguage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

class AudioPlaybackManager(
    private val context: Context,
    private val elevenLabsClient: ElevenLabsApiClient = ElevenLabsApiClient()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private val speechToken = AtomicLong(0L)

    private var mediaPlayer: MediaPlayer? = null
    private var pulseJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitDeferred: CompletableDeferred<Boolean>? = null
    private var onPlaybackCompletedCallback: (() -> Unit)? = null

    private var activeVolume: Float = 1.0f
    private var activeTtsText: String = ""
    private var activeTtsCharOffset: Int = 0
    private var activeTtsLocaleTag: String? = null
    private var activeTtsSpeed: Float = 1.0f
    private var activeTtsPitch: Float = 1.0f

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _voiceSourceLabel = MutableStateFlow("ElevenLabs")
    val voiceSourceLabel: StateFlow<String> = _voiceSourceLabel.asStateFlow()

    private val _speakingAmplitude = MutableStateFlow(0f)
    val speakingAmplitude: StateFlow<Float> = _speakingAmplitude.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            cleanupStaleCacheFiles()
        }
    }

    private suspend fun ensureTtsInitialized(): Boolean = withContext(Dispatchers.Main.immediate) {
        if (ttsReady && tts != null) return@withContext true
        val existingDeferred = ttsInitDeferred
        if (existingDeferred != null && !existingDeferred.isCompleted) {
            return@withContext withTimeoutOrNull(3500L) { existingDeferred.await() } ?: false
        }
        val deferred = CompletableDeferred<Boolean>()
        ttsInitDeferred = deferred
        runCatching {
            val engine = TextToSpeech(context.applicationContext) { status ->
                val ok = status == TextToSpeech.SUCCESS
                ttsReady = ok
                if (!deferred.isCompleted) deferred.complete(ok)
            }
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    scope.launch {
                        _isPaused.value = false
                        _isSpeaking.value = true
                        startAmplitudePulse()
                    }
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    activeTtsCharOffset = start.coerceAtLeast(0)
                }

                override fun onDone(utteranceId: String?) {
                    scope.launch {
                        if (!_isPaused.value) {
                            val cb = onPlaybackCompletedCallback
                            onPlaybackCompletedCallback = null
                            stopInternal()
                            cb?.invoke()
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    scope.launch {
                        val cb = onPlaybackCompletedCallback
                        onPlaybackCompletedCallback = null
                        stopInternal()
                        cb?.invoke()
                    }
                }
            })
            tts = engine
        }.onFailure {
            if (!deferred.isCompleted) deferred.complete(false)
        }
        withTimeoutOrNull(3500L) { deferred.await() } ?: ttsReady
    }

    fun setLiveVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        activeVolume = clamped
        runCatching { mediaPlayer?.setVolume(clamped, clamped) }
    }

    suspend fun speak(
        text: String,
        elevenLabsConfig: ElevenLabsConfig,
        voiceLanguage: VoiceLanguage,
        allowDeviceFallback: Boolean,
        voiceSpeed: Float = 1.0f,
        voicePitch: Float = 1.0f,
        volume: Float = activeVolume,
        detectedLocaleTag: String? = null,
        onError: (String) -> Unit = {},
        onComplete: () -> Unit = {}
    ) {
        stopSpeaking()
        if (text.isBlank()) {
            withContext(Dispatchers.Main.immediate) { onComplete() }
            return
        }
        val activeToken = speechToken.incrementAndGet()
        onPlaybackCompletedCallback = onComplete

        val clampedSpeed = voiceSpeed.coerceIn(0.75f, 1.35f)
        val clampedPitch = voicePitch.coerceIn(0.80f, 1.25f)
        val clampedVolume = volume.coerceIn(0.0f, 1.0f)
        activeVolume = clampedVolume
        _isPaused.value = false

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
            if (speechToken.get() != activeToken) {
                audioFile.delete()
                return
            }
            result.onSuccess { file ->
                _voiceSourceLabel.value = "ElevenLabs (${elevenLabsConfig.voiceName.substringBefore(" ")})"
                val residualSpeed = if (clampedSpeed > 1.2f) clampedSpeed / 1.2f else 1.0f
                withContext(Dispatchers.Main.immediate) {
                    if (speechToken.get() != activeToken) {
                        file.delete()
                    } else {
                        playAudioFile(file, residualSpeed, clampedPitch, clampedVolume, activeToken, onError)
                    }
                }
                return
            }.onFailure { err ->
                audioFile.delete()
                withContext(Dispatchers.Main.immediate) {
                    onError("ElevenLabs error: ${err.localizedMessage ?: "Audio generation failed."}")
                }
                if (!allowDeviceFallback) {
                    withContext(Dispatchers.Main.immediate) {
                        val cb = onPlaybackCompletedCallback
                        onPlaybackCompletedCallback = null
                        cb?.invoke()
                    }
                    return
                }
            }
        }

        val deviceTtsReady = if (allowDeviceFallback) ensureTtsInitialized() else false

        withContext(Dispatchers.Main.immediate) {
            if (speechToken.get() != activeToken) return@withContext
            if (allowDeviceFallback && deviceTtsReady && tts != null) {
                _voiceSourceLabel.value = "Device TTS"
                val localeTag = when (voiceLanguage) {
                    VoiceLanguage.AUTO, VoiceLanguage.MATCH_CHAT -> {
                        detectedLocaleTag ?: LanguageDetector.detectLanguage(text).localeTag
                    }
                    else -> voiceLanguage.speechLocale
                }
                activeTtsText = text
                activeTtsCharOffset = 0
                activeTtsLocaleTag = localeTag
                activeTtsSpeed = clampedSpeed
                activeTtsPitch = clampedPitch

                val ok = startTtsUtterance(text, localeTag, clampedSpeed, clampedPitch, clampedVolume)
                if (!ok) {
                    val cb = onPlaybackCompletedCallback
                    onPlaybackCompletedCallback = null
                    stopInternal()
                    onError("Device TTS could not speak this response.")
                    cb?.invoke()
                }
            } else {
                val cb = onPlaybackCompletedCallback
                onPlaybackCompletedCallback = null
                onError("Configure ElevenLabs API key in Settings for cloud speech, or enable Device TTS fallback.")
                cb?.invoke()
            }
        }
    }

    private fun startTtsUtterance(
        text: String,
        localeTag: String?,
        speed: Float,
        pitch: Float,
        volume: Float
    ): Boolean {
        val engine = tts ?: return false
        requestSpeechAudioFocus()
        if (!localeTag.isNullOrBlank()) {
            engine.language = LanguageDetector.localeForTag(localeTag)
        }
        engine.setSpeechRate(speed)
        engine.setPitch(pitch)
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
        }
        _isPaused.value = false
        _isSpeaking.value = true
        startAmplitudePulse()
        val speakStatus = engine.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            params,
            "nehastyle_utt_${System.currentTimeMillis()}"
        )
        return speakStatus != TextToSpeech.ERROR
    }

    fun pauseSpeaking() {
        if (!_isSpeaking.value || _isPaused.value) return
        val mp = mediaPlayer
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    _isPaused.value = true
                    _isSpeaking.value = false
                    pulseJob?.cancel()
                    _speakingAmplitude.value = 0f
                }
            }
            return
        }
        if (tts != null && activeTtsText.isNotBlank()) {
            _isPaused.value = true
            _isSpeaking.value = false
            pulseJob?.cancel()
            _speakingAmplitude.value = 0f
            runCatching { tts?.stop() }
        }
    }

    fun resumeSpeaking() {
        if (!_isPaused.value) return
        val mp = mediaPlayer
        if (mp != null) {
            runCatching {
                requestSpeechAudioFocus()
                mp.setVolume(activeVolume, activeVolume)
                mp.start()
                _isPaused.value = false
                _isSpeaking.value = true
                startAmplitudePulse()
            }
            return
        }
        if (tts != null && activeTtsText.isNotBlank()) {
            val remaining = if (activeTtsCharOffset in activeTtsText.indices) {
                activeTtsText.substring(activeTtsCharOffset).trimStart()
            } else {
                activeTtsText
            }
            if (remaining.isNotBlank()) {
                activeTtsText = remaining
                activeTtsCharOffset = 0
                startTtsUtterance(remaining, activeTtsLocaleTag, activeTtsSpeed, activeTtsPitch, activeVolume)
            } else {
                _isPaused.value = false
                val cb = onPlaybackCompletedCallback
                onPlaybackCompletedCallback = null
                stopInternal()
                cb?.invoke()
            }
        }
    }

    private fun playAudioFile(
        file: File,
        speed: Float,
        pitch: Float,
        volume: Float,
        token: Long,
        onError: (String) -> Unit
    ) {
        try {
            requestSpeechAudioFocus()
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    if (speechToken.get() != token) {
                        file.delete()
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    runCatching {
                        mp.setVolume(volume, volume)
                        if (speed != 1.0f || pitch != 1.0f) {
                            mp.playbackParams = PlaybackParams().setSpeed(speed).setPitch(pitch)
                        }
                    }
                    _isPaused.value = false
                    _isSpeaking.value = true
                    startAmplitudePulse()
                    mp.start()
                }
                setOnCompletionListener {
                    file.delete()
                    val cb = if (speechToken.get() == token) {
                        val c = onPlaybackCompletedCallback
                        onPlaybackCompletedCallback = null
                        c
                    } else null
                    stopInternal()
                    cb?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    file.delete()
                    val cb = if (speechToken.get() == token) {
                        val c = onPlaybackCompletedCallback
                        onPlaybackCompletedCallback = null
                        c
                    } else null
                    stopInternal()
                    onError("Unable to play ElevenLabs audio stream.")
                    cb?.invoke()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            file.delete()
            val cb = onPlaybackCompletedCallback
            onPlaybackCompletedCallback = null
            stopInternal()
            onError(e.localizedMessage ?: "Audio playback failed.")
            cb?.invoke()
        }
    }

    fun stopSpeaking() {
        speechToken.incrementAndGet()
        onPlaybackCompletedCallback = null
        activeTtsText = ""
        activeTtsCharOffset = 0
        _isPaused.value = false
        stopInternal()
    }

    private fun stopInternal() {
        pulseJob?.cancel()
        pulseJob = null
        _speakingAmplitude.value = 0f
        _isSpeaking.value = false
        _isPaused.value = false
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
        abandonSpeechAudioFocus()
    }

    private fun requestSpeechAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        }
    }

    private fun abandonSpeechAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    private fun startAmplitudePulse() {
        pulseJob?.cancel()
        pulseJob = scope.launch {
            while (_isSpeaking.value && !_isPaused.value) {
                _speakingAmplitude.value = 0.35f + Random.nextFloat() * 0.65f
                delay(110L)
            }
            _speakingAmplitude.value = 0f
        }
    }

    private fun cleanupStaleCacheFiles() {
        runCatching {
            context.cacheDir.listFiles { file ->
                file.name.startsWith("tts_nehastyle_") && file.name.endsWith(".mp3")
            }?.forEach { it.delete() }
        }
    }

    fun release() {
        stopSpeaking()
        cleanupStaleCacheFiles()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
