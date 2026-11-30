package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.ElevenLabsApiClient
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.firestore.AppThemeMode
import com.example.data.security.ApiSettingsRepository
import com.example.data.security.AssistantPreferences
import com.example.data.security.ChatLanguage
import com.example.data.security.DefaultVoices
import com.example.data.security.ElevenLabsVoicePreset
import com.example.data.security.PrimaryLanguage
import com.example.data.security.VoiceLanguage
import com.example.ui.components.UiCopy
import com.example.voice.AudioPlaybackManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ApiSettingsUiState(
    val elevenLabsApiKey: String = "",
    val elevenLabsVoiceId: String = "21m00Tcm4TlvDq8ikWAM",
    val elevenLabsVoiceName: String = "Rachel (Female • Warm & Natural)",
    val elevenLabsModelId: String = "eleven_multilingual_v2",
    val elevenLabsConnected: Boolean = false,
    val elevenLabsStatus: String = "Not configured",
    val availableVoices: List<ElevenLabsVoicePreset> = DefaultVoices.presets,
    val voiceGenderFilter: String = "All",
    val isTestingElevenLabs: Boolean = false,
    val isPreviewingVoice: Boolean = false,

    val geminiApiKey: String = "",
    val geminiModelId: String = DefaultVoices.DEFAULT_GEMINI_MODEL,
    val geminiConnected: Boolean = false,
    val geminiStatus: String = "Not configured",
    val isTestingGemini: Boolean = false,

    val snackbarMessage: String? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = ApiSettingsRepository(application)
    private val elevenLabsClient = ElevenLabsApiClient()
    private val geminiClient = GeminiApiClient()
    private val audioPlayer = AudioPlaybackManager(application, elevenLabsClient)

    private val _uiState = MutableStateFlow(ApiSettingsUiState())
    val uiState: StateFlow<ApiSettingsUiState> = _uiState.asStateFlow()
    private var elevenLabsAutoSaveJob: Job? = null
    private var geminiAutoSaveJob: Job? = null

    val preferences: StateFlow<AssistantPreferences> = repo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AssistantPreferences())

    init {
        viewModelScope.launch {
            val el = repo.getElevenLabsSnapshot()
            val gm = repo.getGeminiSnapshot()
            _uiState.value = _uiState.value.copy(
                elevenLabsApiKey = el.apiKey,
                elevenLabsVoiceId = el.voiceId,
                elevenLabsVoiceName = el.voiceName,
                elevenLabsModelId = el.modelId,
                elevenLabsConnected = el.isConnected,
                elevenLabsStatus = el.statusMessage,
                geminiApiKey = gm.apiKey,
                geminiModelId = gm.modelId,
                geminiConnected = gm.isConnected,
                geminiStatus = gm.statusMessage
            )
        }
    }

    fun clearSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }

    fun updateElevenLabsKey(key: String) {
        _uiState.value = _uiState.value.copy(elevenLabsApiKey = key)
        scheduleAutoSaveElevenLabs()
    }

    fun updateElevenLabsVoiceId(voiceId: String) {
        _uiState.value = _uiState.value.copy(elevenLabsVoiceId = voiceId)
        scheduleAutoSaveElevenLabs()
    }

    fun setVoiceGenderFilter(gender: String) {
        _uiState.value = _uiState.value.copy(voiceGenderFilter = gender)
    }

    fun selectVoicePreset(preset: ElevenLabsVoicePreset) {
        _uiState.value = _uiState.value.copy(
            elevenLabsVoiceId = preset.voiceId,
            elevenLabsVoiceName = preset.displayName
        )
        scheduleAutoSaveElevenLabs()
    }

    fun selectQuickVoiceProfile(male: Boolean) {
        val target = if (male) {
            _uiState.value.availableVoices.firstOrNull { it.gender.equals("Male", ignoreCase = true) }
                ?: DefaultVoices.presets.first { it.gender == "Male" }
        } else {
            _uiState.value.availableVoices.firstOrNull { it.gender.equals("Female", ignoreCase = true) }
                ?: DefaultVoices.presets.first { it.gender == "Female" }
        }
        _uiState.value = _uiState.value.copy(
            voiceGenderFilter = if (male) "Male" else "Female",
            elevenLabsVoiceId = target.voiceId,
            elevenLabsVoiceName = target.displayName,
            snackbarMessage = "Voice switched to ${target.displayName}"
        )
        scheduleAutoSaveElevenLabs()
    }

    fun selectElevenLabsModel(modelId: String) {
        _uiState.value = _uiState.value.copy(elevenLabsModelId = modelId)
        scheduleAutoSaveElevenLabs()
    }

    private fun scheduleAutoSaveElevenLabs() {
        elevenLabsAutoSaveJob?.cancel()
        elevenLabsAutoSaveJob = viewModelScope.launch {
            delay(450)
            val s = _uiState.value
            repo.saveElevenLabsSettings(
                apiKey = s.elevenLabsApiKey,
                voiceId = s.elevenLabsVoiceId,
                voiceName = s.elevenLabsVoiceName,
                modelId = s.elevenLabsModelId
            )
        }
    }

    fun saveAndTestElevenLabs() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.value = s.copy(isTestingElevenLabs = true)
            repo.saveElevenLabsSettings(
                apiKey = s.elevenLabsApiKey,
                voiceId = s.elevenLabsVoiceId,
                voiceName = s.elevenLabsVoiceName,
                modelId = s.elevenLabsModelId
            )
            val result = elevenLabsClient.testConnection(s.elevenLabsApiKey)
            result.onSuccess { status ->
                repo.updateElevenLabsStatus(true, status)
                // Also load custom voices from user's account
                val voicesRes = elevenLabsClient.fetchVoices(s.elevenLabsApiKey)
                val mergedVoices = voicesRes.getOrNull()?.takeIf { it.isNotEmpty() } ?: DefaultVoices.presets
                _uiState.value = _uiState.value.copy(
                    isTestingElevenLabs = false,
                    elevenLabsConnected = true,
                    elevenLabsStatus = status,
                    availableVoices = mergedVoices,
                    snackbarMessage = "ElevenLabs saved & connected!"
                )
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "ElevenLabs connection failed"
                repo.updateElevenLabsStatus(false, msg)
                _uiState.value = _uiState.value.copy(
                    isTestingElevenLabs = false,
                    elevenLabsConnected = false,
                    elevenLabsStatus = msg,
                    snackbarMessage = msg
                )
            }
        }
    }

    fun previewElevenLabsVoice() {
        val s = _uiState.value
        if (s.elevenLabsApiKey.isBlank()) {
            _uiState.value = s.copy(snackbarMessage = "Enter your ElevenLabs API Key first to preview voice.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isPreviewingVoice = true)
            repo.saveElevenLabsSettings(
                apiKey = s.elevenLabsApiKey,
                voiceId = s.elevenLabsVoiceId,
                voiceName = s.elevenLabsVoiceName,
                modelId = s.elevenLabsModelId
            )
            val elConfig = repo.getElevenLabsSnapshot()
            val prefs = repo.getPreferencesSnapshot()
            val sampleText = when (prefs.voiceLanguage) {
                VoiceLanguage.BENGALI -> "হ্যালো! আমি নেহাস্তাইল এআই অ্যাসিস্ট্যান্ট। আপনার সাহায্যের জন্য আমি প্রস্তুত।"
                VoiceLanguage.HINDI -> "नमस्ते! मैं नेहास्टाइल एआई असिस्टेंट हूँ। आपकी मदद के लिए तैयार हूँ।"
                VoiceLanguage.MALAY -> "Hai! Saya Nehastyle AI, bersedia membantu anda hari ini."
                VoiceLanguage.ARABIC -> "مرحباً! أنا نيهاستيل، جاهزة لمساعدتك."
                else -> "Hello! I am Nehastyle AI, ready to help you in any language."
            }
            audioPlayer.speak(
                text = sampleText,
                elevenLabsConfig = elConfig,
                voiceLanguage = prefs.voiceLanguage,
                allowDeviceFallback = false,
                voiceSpeed = prefs.voiceSpeed,
                voicePitch = prefs.voicePitch,
                volume = prefs.voiceVolume,
                onError = { err ->
                    _uiState.value = _uiState.value.copy(
                        isPreviewingVoice = false,
                        snackbarMessage = err
                    )
                },
                onComplete = {
                    _uiState.value = _uiState.value.copy(isPreviewingVoice = false)
                }
            )
        }
    }

    fun updateGeminiKey(key: String) {
        _uiState.value = _uiState.value.copy(geminiApiKey = key)
        scheduleAutoSaveGemini()
    }

    fun selectGeminiModel(modelId: String) {
        _uiState.value = _uiState.value.copy(geminiModelId = modelId)
        scheduleAutoSaveGemini()
    }

    private fun scheduleAutoSaveGemini() {
        geminiAutoSaveJob?.cancel()
        geminiAutoSaveJob = viewModelScope.launch {
            delay(450)
            val s = _uiState.value
            repo.saveGeminiSettings(
                apiKey = s.geminiApiKey,
                modelId = s.geminiModelId
            )
        }
    }

    fun saveGeminiOnly() {
        val s = _uiState.value
        viewModelScope.launch {
            repo.saveGeminiSettings(
                apiKey = s.geminiApiKey,
                modelId = s.geminiModelId
            )
            _uiState.value = _uiState.value.copy(snackbarMessage = "Gemini settings saved securely.")
        }
    }

    fun testAndSaveGemini() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.value = s.copy(isTestingGemini = true)
            repo.saveGeminiSettings(
                apiKey = s.geminiApiKey,
                modelId = s.geminiModelId
            )
            val result = geminiClient.testConnection(s.geminiApiKey, s.geminiModelId)
            result.onSuccess { status ->
                repo.updateGeminiStatus(true, status)
                _uiState.value = _uiState.value.copy(
                    isTestingGemini = false,
                    geminiConnected = true,
                    geminiStatus = status,
                    snackbarMessage = "Gemini API connected & saved!"
                )
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gemini connection failed"
                repo.updateGeminiStatus(false, msg)
                _uiState.value = _uiState.value.copy(
                    isTestingGemini = false,
                    geminiConnected = false,
                    geminiStatus = msg,
                    snackbarMessage = msg
                )
            }
        }
    }

    fun selectPrimaryLanguage(language: PrimaryLanguage, speakConfirmation: Boolean = true) {
        viewModelScope.launch {
            repo.updatePreferences {
                it.copy(
                    primaryLanguage = language,
                    chatLanguage = language.chatLanguage,
                    voiceLanguage = language.voiceLanguage,
                    autoDetectLanguage = language == PrimaryLanguage.AUTO
                )
            }
            val copy = UiCopy.forLanguage(language)
            _uiState.value = _uiState.value.copy(
                snackbarMessage = "Spoken language set to ${language.englishLabel}"
            )
            if (speakConfirmation) {
                val elConfig = repo.getElevenLabsSnapshot()
                val prefs = repo.getPreferencesSnapshot()
                val spokenPhrase = when (language) {
                    PrimaryLanguage.BENGALI -> "হ্যালো! এখন থেকে আমি বাংলায় কথা বলবো।"
                    PrimaryLanguage.HINDI -> "नमस्ते! अब मैं हिन्दी में बात करूँगी।"
                    PrimaryLanguage.MALAY -> "Hai! Saya bersedia membantu dalam Bahasa Melayu."
                    PrimaryLanguage.ARABIC -> "مرحباً! أنا جاهزة لمساعدتك باللغة العربية."
                    else -> copy.voiceConfirmationPhrase
                }
                audioPlayer.speak(
                    text = spokenPhrase,
                    elevenLabsConfig = elConfig,
                    voiceLanguage = language.voiceLanguage,
                    allowDeviceFallback = prefs.useDeviceTtsFallback,
                    voiceSpeed = prefs.voiceSpeed,
                    voicePitch = prefs.voicePitch,
                    volume = prefs.voiceVolume,
                    detectedLocaleTag = language.speechLocale
                )
            }
        }
    }

    fun updateLanguageSettings(chatLanguage: ChatLanguage, voiceLanguage: VoiceLanguage) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(chatLanguage = chatLanguage, voiceLanguage = voiceLanguage) }
        }
    }

    fun updateDeviceTtsFallback(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(useDeviceTtsFallback = enabled) }
        }
    }

    fun updateVoiceSpeed(speed: Float) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(voiceSpeed = speed.coerceIn(0.75f, 1.35f)) }
        }
    }

    fun updateVoicePitch(pitch: Float) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(voicePitch = pitch.coerceIn(0.80f, 1.25f)) }
        }
    }

    fun applyVoiceTonePreset(speed: Float, pitch: Float, presetLabel: String) {
        viewModelScope.launch {
            repo.updatePreferences {
                it.copy(
                    voiceSpeed = speed.coerceIn(0.75f, 1.35f),
                    voicePitch = pitch.coerceIn(0.80f, 1.25f)
                )
            }
            _uiState.value = _uiState.value.copy(
                snackbarMessage = "Voice tone set to $presetLabel (${String.format("%.2fx", speed)} speed)"
            )
        }
    }

    fun setAutoDetectLanguage(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                selectPrimaryLanguage(PrimaryLanguage.AUTO, speakConfirmation = false)
            } else {
                val current = preferences.value.primaryLanguage
                val fallback = if (current == PrimaryLanguage.AUTO) PrimaryLanguage.ENGLISH else current
                selectPrimaryLanguage(fallback, speakConfirmation = false)
            }
        }
    }

    fun updateContinuousListening(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(continuousListening = enabled) }
        }
    }

    fun updateWakeGreetingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(wakeGreetingEnabled = enabled) }
        }
    }

    fun updateSmartModelRouting(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(smartModelRoutingEnabled = enabled) }
        }
    }

    fun updateFastModelId(modelId: String) {
        viewModelScope.launch {
            val normalized = DefaultVoices.normalizeGeminiModelId(modelId, DefaultVoices.DEFAULT_FAST_GEMINI_MODEL)
            repo.updatePreferences { it.copy(fastModelId = normalized) }
        }
    }

    fun updateReasoningModelId(modelId: String) {
        viewModelScope.launch {
            val normalized = DefaultVoices.normalizeGeminiModelId(modelId, DefaultVoices.DEFAULT_REASONING_GEMINI_MODEL)
            repo.updatePreferences { it.copy(reasoningModelId = normalized) }
        }
    }

    fun updatePrivateNoMemoryMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(privateNoMemoryMode = enabled) }
            _uiState.value = _uiState.value.copy(
                snackbarMessage = if (enabled) {
                    "Private No-Memory Mode enabled — sessions excluded from long-term memory."
                } else {
                    "Private Mode disabled."
                }
            )
        }
    }

    fun updateBatterySaverMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(batterySaverMode = enabled) }
        }
    }

    fun updateDataSaverMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(dataSaverMode = enabled) }
        }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(themeMode = mode) }
            _uiState.value = _uiState.value.copy(snackbarMessage = "Theme updated to ${mode.name.lowercase().replaceFirstChar { it.uppercase() }}")
        }
    }

    fun updateVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        audioPlayer.setLiveVolume(clamped)
        viewModelScope.launch {
            repo.updatePreferences { it.copy(voiceVolume = clamped) }
        }
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(notificationsEnabled = enabled) }
        }
    }

    fun updateVibrationFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(vibrationFeedbackEnabled = enabled) }
        }
    }

    fun updateSmartKeyboardHelperEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(smartKeyboardHelperEnabled = enabled) }
        }
    }

    fun updateCloudSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(cloudSyncEnabled = enabled) }
        }
    }

    fun updateAutoSaveMemories(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(autoSaveMemories = enabled) }
        }
    }

    fun updateInjectMemories(enabled: Boolean) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(injectMemories = enabled) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}
