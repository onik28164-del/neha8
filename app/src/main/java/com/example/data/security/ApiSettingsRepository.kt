package com.example.data.security

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.remote.firestore.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore(
    name = "nehastyle_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

enum class AssistantPersonality(val label: String, val description: String) {
    FRIENDLY("Friendly", "Warm, sweet, conversational companion"),
    ANALYTICAL("Analytical", "Crisp, structured, data-driven reasoning"),
    CREATIVE("Creative", "Expressive, imaginative brainstorming"),
    CYBER_MENTOR("Cyber Mentor", "Security-first ethical defense guide")
}

enum class ChatLanguage(val label: String, val promptDirective: String) {
    AUTO("Auto-Detect (Match User)", "Detect the user's exact language automatically (Bengali, English, Hindi, Malay, Arabic, Spanish, French, Japanese, or any world language) and write chat_reply fluently in that exact same language."),
    ENGLISH("English", "Write chat_reply strictly in clear, natural English."),
    BENGALI("Bengali", "Write chat_reply in natural, fluent Bengali."),
    HINDI("Hindi", "Write chat_reply in natural, fluent Hindi."),
    MALAY("Malay", "Write chat_reply in natural, fluent Bahasa Melayu (Malay)."),
    ARABIC("Arabic", "Write chat_reply in natural, fluent Arabic."),
    SPANISH("Spanish", "Write chat_reply in natural, fluent Spanish."),
    FRENCH("French", "Write chat_reply in natural, fluent French.")
}

enum class VoiceLanguage(val label: String, val speechLocale: String, val promptDirective: String) {
    AUTO("Auto-Detect (All Languages)", "en-US", "Detect the user's spoken or typed language and write speech_reply warmly in that exact same language for natural ElevenLabs multilingual speech."),
    ENGLISH("English", "en-US", "Write speech_reply strictly in natural, expressive English."),
    BENGALI("Bengali", "bn-BD", "Write speech_reply strictly in natural, warm conversational Bengali suitable for ElevenLabs multilingual speech."),
    HINDI("Hindi", "hi-IN", "Write speech_reply strictly in natural, warm conversational Hindi suitable for ElevenLabs multilingual speech."),
    MALAY("Malay", "ms-MY", "Write speech_reply strictly in natural, warm conversational Bahasa Melayu suitable for ElevenLabs multilingual speech."),
    ARABIC("Arabic", "ar-SA", "Write speech_reply strictly in natural, warm conversational Arabic suitable for ElevenLabs multilingual speech."),
    MATCH_CHAT("Match Chat Language", "en-US", "Write speech_reply in the exact same language as chat_reply.")
}

enum class PrimaryLanguage(
    val nativeLabel: String,
    val englishLabel: String,
    val speechLocale: String,
    val chatLanguage: ChatLanguage,
    val voiceLanguage: VoiceLanguage
) {
    AUTO("Auto-Detect", "Auto-Detect", "en-US", ChatLanguage.AUTO, VoiceLanguage.AUTO),
    ENGLISH("English", "English", "en-US", ChatLanguage.ENGLISH, VoiceLanguage.ENGLISH),
    BENGALI("Bengali", "Bengali", "bn-BD", ChatLanguage.BENGALI, VoiceLanguage.BENGALI),
    HINDI("Hindi", "Hindi", "hi-IN", ChatLanguage.HINDI, VoiceLanguage.HINDI),
    MALAY("Malay", "Malay", "ms-MY", ChatLanguage.MALAY, VoiceLanguage.MALAY),
    ARABIC("Arabic", "Arabic", "ar-SA", ChatLanguage.ARABIC, VoiceLanguage.ARABIC)
}

data class ElevenLabsConfig(
    val apiKey: String = "",
    val voiceId: String = "21m00Tcm4TlvDq8ikWAM",
    val voiceName: String = "Rachel (Multilingual)",
    val modelId: String = "eleven_multilingual_v2",
    val isConnected: Boolean = false,
    val statusMessage: String = "Not tested yet"
)

data class GeminiConfig(
    val apiKey: String = "",
    val modelId: String = DefaultVoices.DEFAULT_GEMINI_MODEL,
    val isConnected: Boolean = false,
    val statusMessage: String = "Not tested yet"
)

data class AssistantPreferences(
    val personality: AssistantPersonality = AssistantPersonality.FRIENDLY,
    val primaryLanguage: PrimaryLanguage = PrimaryLanguage.AUTO,
    val chatLanguage: ChatLanguage = ChatLanguage.AUTO,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.AUTO,
    val autoDetectLanguage: Boolean = true,
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val wakeGreetingEnabled: Boolean = true,
    val autoSaveMemories: Boolean = true,
    val injectMemories: Boolean = true,
    val continuousListening: Boolean = true,
    val incomingCallAssistantEnabled: Boolean = false,
    val incomingCallVoiceConfirm: Boolean = true,
    val useDeviceTtsFallback: Boolean = true,
    val smartModelRoutingEnabled: Boolean = true,
    val fastModelId: String = DefaultVoices.DEFAULT_FAST_GEMINI_MODEL,
    val reasoningModelId: String = DefaultVoices.DEFAULT_REASONING_GEMINI_MODEL,
    val privateNoMemoryMode: Boolean = false,
    val batterySaverMode: Boolean = false,
    val dataSaverMode: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val voiceVolume: Float = 1.0f,
    val preferredVoiceGender: String = "All",
    val notificationsEnabled: Boolean = true,
    val vibrationFeedbackEnabled: Boolean = true,
    val smartKeyboardHelperEnabled: Boolean = true,
    val cloudSyncEnabled: Boolean = true
)

data class ElevenLabsVoicePreset(
    val voiceId: String,
    val displayName: String,
    val category: String = "Premade",
    val gender: String = "Neutral",
    val styleTag: String = "Conversational"
)

data class GeminiModelOption(
    val modelId: String,
    val title: String,
    val tierLabel: String
)

object DefaultVoices {
    const val DEFAULT_GEMINI_MODEL = "models/gemini-3.5-flash-lite"
    const val DEFAULT_FAST_GEMINI_MODEL = "models/gemini-3.5-flash-lite"
    const val DEFAULT_REASONING_GEMINI_MODEL = "gemini-2.5-pro"

    private val deprecatedModels = setOf(
        "gemini-2.5-flash-lite",
        "models/gemini-2.5-flash-lite",
        "gemini-1.5-flash",
        "models/gemini-1.5-flash",
        "gemini-1.5-pro",
        "models/gemini-1.5-pro"
    )

    fun normalizeGeminiModelId(raw: String?, fallback: String = DEFAULT_GEMINI_MODEL): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return fallback
        return if (trimmed.lowercase() in deprecatedModels) {
            DEFAULT_GEMINI_MODEL
        } else {
            trimmed
        }
    }

    val presets = listOf(
        ElevenLabsVoicePreset(
            voiceId = "21m00Tcm4TlvDq8ikWAM",
            displayName = "Rachel (Female • Warm & Natural)",
            category = "Premade",
            gender = "Female",
            styleTag = "Warm, Conversational"
        ),
        ElevenLabsVoicePreset(
            voiceId = "IKne3meq5aSn9XLyUdCD",
            displayName = "Charlie (Male • Calm & Conversational)",
            category = "Premade",
            gender = "Male",
            styleTag = "Calm, Clear"
        ),
        ElevenLabsVoicePreset(
            voiceId = "TX3LPaxmHKxFdv7VOQHJ",
            displayName = "Liam (Male • Natural & Friendly)",
            category = "Premade",
            gender = "Male",
            styleTag = "Natural, Conversational"
        ),
        ElevenLabsVoicePreset(
            voiceId = "ErXwobaYiN019PkySvjV",
            displayName = "Antoni (Male • Clear & Polite)",
            category = "Premade",
            gender = "Male",
            styleTag = "Clear, Polite"
        ),
        ElevenLabsVoicePreset(
            voiceId = "pNInz6obpgDQGcFmaJgB",
            displayName = "Adam (Male • Deep & Steady)",
            category = "Premade",
            gender = "Male",
            styleTag = "Deep, Narration"
        ),
        ElevenLabsVoicePreset(
            voiceId = "onwK4e9ZLuTAKqWW03F9",
            displayName = "Daniel (Male • Crisp Studio)",
            category = "Premade",
            gender = "Male",
            styleTag = "Crisp, Steady"
        ),
        ElevenLabsVoicePreset(
            voiceId = "EXAVITQu4vr4xnSDxMaL",
            displayName = "Sarah (Female • Soft & Calm)",
            category = "Premade",
            gender = "Female",
            styleTag = "Soft, Gentle"
        ),
        ElevenLabsVoicePreset(
            voiceId = "9BWtsMINqrJLrRacOk9x",
            displayName = "Aria (Female • Expressive)",
            category = "Premade",
            gender = "Female",
            styleTag = "Expressive, Bright"
        ),
        ElevenLabsVoicePreset(
            voiceId = "Xb7hH8MSUJpSbSDYk0k2",
            displayName = "Alice (Female • Clear & Crisp)",
            category = "Premade",
            gender = "Female",
            styleTag = "Clear, News"
        )
    )

    val elevenLabsModels = listOf(
        "eleven_multilingual_v2",
        "eleven_flash_v2_5",
        "eleven_turbo_v2_5"
    )

    val geminiModelOptions = listOf(
        GeminiModelOption("models/gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "Fast Default"),
        GeminiModelOption("gemini-3.8-flash", "Gemini 3.8 Flash", "Flagship Built-In"),
        GeminiModelOption("gemini-2.5-flash", "Gemini 2.5 Flash", "Balanced Multimodal"),
        GeminiModelOption("gemini-2.5-pro", "Gemini 2.5 Pro", "Deep Reasoning"),
        GeminiModelOption("gemini-2.0-flash", "Gemini 2.0 Flash", "Lightweight Backup")
    )

    val geminiModels = geminiModelOptions.map { it.modelId }
}

class ApiSettingsRepository(private val context: Context) {
    private val crypto = CryptoManager()
    private val securePrefs = context.getSharedPreferences("nehastyle_secure_vault", Context.MODE_PRIVATE)

    private object SecureKeys {
        const val ELEVENLABS_API_KEY = "enc_elevenlabs_key"
        const val GEMINI_API_KEY = "enc_gemini_key"
    }

    private object PrefKeys {
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
        val ELEVENLABS_VOICE_NAME = stringPreferencesKey("elevenlabs_voice_name")
        val ELEVENLABS_MODEL_ID = stringPreferencesKey("elevenlabs_model_id")
        val ELEVENLABS_CONNECTED = booleanPreferencesKey("elevenlabs_connected")
        val ELEVENLABS_STATUS = stringPreferencesKey("elevenlabs_status")

        val GEMINI_MODEL_ID = stringPreferencesKey("gemini_model_id")
        val GEMINI_CONNECTED = booleanPreferencesKey("gemini_connected")
        val GEMINI_STATUS = stringPreferencesKey("gemini_status")

        val PERSONALITY = stringPreferencesKey("assistant_personality")
        val PRIMARY_LANGUAGE = stringPreferencesKey("primary_language")
        val CHAT_LANGUAGE = stringPreferencesKey("chat_language")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language")
        val AUTO_DETECT_LANGUAGE = booleanPreferencesKey("auto_detect_language")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val WAKE_GREETING_ENABLED = booleanPreferencesKey("wake_greeting_enabled")
        val AUTO_SAVE_MEMORIES = booleanPreferencesKey("auto_save_memories")
        val INJECT_MEMORIES = booleanPreferencesKey("inject_memories")
        val CONTINUOUS_LISTENING = booleanPreferencesKey("continuous_listening")
        val INCOMING_CALL_ENABLED = booleanPreferencesKey("incoming_call_enabled")
        val INCOMING_CALL_VOICE_CONFIRM = booleanPreferencesKey("incoming_call_voice_confirm")
        val USE_DEVICE_TTS_FALLBACK = booleanPreferencesKey("use_device_tts_fallback")
        val SMART_MODEL_ROUTING = booleanPreferencesKey("smart_model_routing")
        val FAST_MODEL_ID = stringPreferencesKey("fast_model_id")
        val REASONING_MODEL_ID = stringPreferencesKey("reasoning_model_id")
        val PRIVATE_NO_MEMORY_MODE = booleanPreferencesKey("private_no_memory_mode")
        val BATTERY_SAVER_MODE = booleanPreferencesKey("battery_saver_mode")
        val DATA_SAVER_MODE = booleanPreferencesKey("data_saver_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val PREFERRED_VOICE_GENDER = stringPreferencesKey("preferred_voice_gender")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val VIBRATION_FEEDBACK = booleanPreferencesKey("vibration_feedback")
        val SMART_KEYBOARD_HELPER = booleanPreferencesKey("smart_keyboard_helper")
        val CLOUD_SYNC_ENABLED = booleanPreferencesKey("cloud_sync_enabled")
    }

    private val safeDataFlow: Flow<Preferences> = context.settingsDataStore.data.catch { err ->
        if (err is IOException) emit(emptyPreferences()) else throw err
    }

    fun getElevenLabsApiKey(): String = runCatching {
        crypto.decrypt(securePrefs.getString(SecureKeys.ELEVENLABS_API_KEY, "").orEmpty())
    }.getOrDefault("")

    fun getGeminiApiKey(): String = runCatching {
        crypto.decrypt(securePrefs.getString(SecureKeys.GEMINI_API_KEY, "").orEmpty())
    }.getOrDefault("")

    val elevenLabsConfigFlow: Flow<ElevenLabsConfig> = safeDataFlow.map { prefs ->
        ElevenLabsConfig(
            apiKey = getElevenLabsApiKey(),
            voiceId = prefs[PrefKeys.ELEVENLABS_VOICE_ID] ?: "21m00Tcm4TlvDq8ikWAM",
            voiceName = prefs[PrefKeys.ELEVENLABS_VOICE_NAME] ?: "Rachel (Female • Warm)",
            modelId = prefs[PrefKeys.ELEVENLABS_MODEL_ID] ?: "eleven_multilingual_v2",
            isConnected = prefs[PrefKeys.ELEVENLABS_CONNECTED] ?: false,
            statusMessage = prefs[PrefKeys.ELEVENLABS_STATUS] ?: "Not configured"
        )
    }

    val geminiConfigFlow: Flow<GeminiConfig> = safeDataFlow.map { prefs ->
        GeminiConfig(
            apiKey = getGeminiApiKey(),
            modelId = DefaultVoices.normalizeGeminiModelId(
                prefs[PrefKeys.GEMINI_MODEL_ID],
                DefaultVoices.DEFAULT_GEMINI_MODEL
            ),
            isConnected = prefs[PrefKeys.GEMINI_CONNECTED] ?: false,
            statusMessage = prefs[PrefKeys.GEMINI_STATUS] ?: "Not configured"
        )
    }

    val preferencesFlow: Flow<AssistantPreferences> = safeDataFlow.map { prefs ->
        AssistantPreferences(
            personality = runCatching {
                AssistantPersonality.valueOf(prefs[PrefKeys.PERSONALITY] ?: AssistantPersonality.FRIENDLY.name)
            }.getOrDefault(AssistantPersonality.FRIENDLY),
            primaryLanguage = runCatching {
                PrimaryLanguage.valueOf(prefs[PrefKeys.PRIMARY_LANGUAGE] ?: PrimaryLanguage.AUTO.name)
            }.getOrDefault(PrimaryLanguage.AUTO),
            chatLanguage = runCatching {
                ChatLanguage.valueOf(prefs[PrefKeys.CHAT_LANGUAGE] ?: ChatLanguage.AUTO.name)
            }.getOrDefault(ChatLanguage.AUTO),
            voiceLanguage = runCatching {
                VoiceLanguage.valueOf(prefs[PrefKeys.VOICE_LANGUAGE] ?: VoiceLanguage.AUTO.name)
            }.getOrDefault(VoiceLanguage.AUTO),
            autoDetectLanguage = prefs[PrefKeys.AUTO_DETECT_LANGUAGE] ?: true,
            voiceSpeed = (prefs[PrefKeys.VOICE_SPEED] ?: 1.0f).coerceIn(0.75f, 1.35f),
            voicePitch = (prefs[PrefKeys.VOICE_PITCH] ?: 1.0f).coerceIn(0.80f, 1.25f),
            wakeGreetingEnabled = prefs[PrefKeys.WAKE_GREETING_ENABLED] ?: true,
            autoSaveMemories = prefs[PrefKeys.AUTO_SAVE_MEMORIES] ?: true,
            injectMemories = prefs[PrefKeys.INJECT_MEMORIES] ?: true,
            continuousListening = prefs[PrefKeys.CONTINUOUS_LISTENING] ?: true,
            incomingCallAssistantEnabled = prefs[PrefKeys.INCOMING_CALL_ENABLED] ?: false,
            incomingCallVoiceConfirm = prefs[PrefKeys.INCOMING_CALL_VOICE_CONFIRM] ?: true,
            useDeviceTtsFallback = prefs[PrefKeys.USE_DEVICE_TTS_FALLBACK] ?: true,
            smartModelRoutingEnabled = prefs[PrefKeys.SMART_MODEL_ROUTING] ?: true,
            fastModelId = DefaultVoices.normalizeGeminiModelId(
                prefs[PrefKeys.FAST_MODEL_ID],
                DefaultVoices.DEFAULT_FAST_GEMINI_MODEL
            ),
            reasoningModelId = DefaultVoices.normalizeGeminiModelId(
                prefs[PrefKeys.REASONING_MODEL_ID],
                DefaultVoices.DEFAULT_REASONING_GEMINI_MODEL
            ),
            privateNoMemoryMode = prefs[PrefKeys.PRIVATE_NO_MEMORY_MODE] ?: false,
            batterySaverMode = prefs[PrefKeys.BATTERY_SAVER_MODE] ?: false,
            dataSaverMode = prefs[PrefKeys.DATA_SAVER_MODE] ?: false,
            themeMode = AppThemeMode.safeParse(prefs[PrefKeys.THEME_MODE]),
            voiceVolume = (prefs[PrefKeys.VOICE_VOLUME] ?: 1.0f).coerceIn(0.0f, 1.0f),
            preferredVoiceGender = prefs[PrefKeys.PREFERRED_VOICE_GENDER] ?: "All",
            notificationsEnabled = prefs[PrefKeys.NOTIFICATIONS_ENABLED] ?: true,
            vibrationFeedbackEnabled = prefs[PrefKeys.VIBRATION_FEEDBACK] ?: true,
            smartKeyboardHelperEnabled = prefs[PrefKeys.SMART_KEYBOARD_HELPER] ?: true,
            cloudSyncEnabled = prefs[PrefKeys.CLOUD_SYNC_ENABLED] ?: true
        )
    }

    suspend fun getPreferencesSnapshot(): AssistantPreferences = preferencesFlow.first()
    suspend fun getElevenLabsSnapshot(): ElevenLabsConfig = elevenLabsConfigFlow.first()
    suspend fun getGeminiSnapshot(): GeminiConfig = geminiConfigFlow.first()

    suspend fun saveElevenLabsSettings(
        apiKey: String,
        voiceId: String,
        voiceName: String,
        modelId: String,
        isConnected: Boolean? = null,
        statusMessage: String? = null
    ) {
        securePrefs.edit().putString(SecureKeys.ELEVENLABS_API_KEY, crypto.encrypt(apiKey.trim())).commit()
        context.settingsDataStore.edit { prefs ->
            prefs[PrefKeys.ELEVENLABS_VOICE_ID] = voiceId.trim().ifBlank { "21m00Tcm4TlvDq8ikWAM" }
            prefs[PrefKeys.ELEVENLABS_VOICE_NAME] = voiceName.ifBlank { "Custom Voice" }
            prefs[PrefKeys.ELEVENLABS_MODEL_ID] = modelId.ifBlank { "eleven_multilingual_v2" }
            if (isConnected != null) prefs[PrefKeys.ELEVENLABS_CONNECTED] = isConnected
            if (statusMessage != null) prefs[PrefKeys.ELEVENLABS_STATUS] = statusMessage
        }
    }

    suspend fun updateElevenLabsStatus(isConnected: Boolean, statusMessage: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[PrefKeys.ELEVENLABS_CONNECTED] = isConnected
            prefs[PrefKeys.ELEVENLABS_STATUS] = statusMessage
        }
    }

    suspend fun saveGeminiSettings(
        apiKey: String,
        modelId: String,
        isConnected: Boolean? = null,
        statusMessage: String? = null
    ) {
        securePrefs.edit().putString(SecureKeys.GEMINI_API_KEY, crypto.encrypt(apiKey.trim())).commit()
        context.settingsDataStore.edit { prefs ->
            prefs[PrefKeys.GEMINI_MODEL_ID] = DefaultVoices.normalizeGeminiModelId(
                modelId,
                DefaultVoices.DEFAULT_GEMINI_MODEL
            )
            if (isConnected != null) prefs[PrefKeys.GEMINI_CONNECTED] = isConnected
            if (statusMessage != null) prefs[PrefKeys.GEMINI_STATUS] = statusMessage
        }
    }

    suspend fun updateGeminiStatus(isConnected: Boolean, statusMessage: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[PrefKeys.GEMINI_CONNECTED] = isConnected
            prefs[PrefKeys.GEMINI_STATUS] = statusMessage
        }
    }

    suspend fun updatePreferences(transform: (AssistantPreferences) -> AssistantPreferences) {
        val updated = transform(getPreferencesSnapshot())
        context.settingsDataStore.edit { prefs ->
            prefs[PrefKeys.PERSONALITY] = updated.personality.name
            prefs[PrefKeys.PRIMARY_LANGUAGE] = updated.primaryLanguage.name
            prefs[PrefKeys.CHAT_LANGUAGE] = updated.chatLanguage.name
            prefs[PrefKeys.VOICE_LANGUAGE] = updated.voiceLanguage.name
            prefs[PrefKeys.AUTO_DETECT_LANGUAGE] = updated.autoDetectLanguage
            prefs[PrefKeys.VOICE_SPEED] = updated.voiceSpeed.coerceIn(0.75f, 1.35f)
            prefs[PrefKeys.VOICE_PITCH] = updated.voicePitch.coerceIn(0.80f, 1.25f)
            prefs[PrefKeys.WAKE_GREETING_ENABLED] = updated.wakeGreetingEnabled
            prefs[PrefKeys.AUTO_SAVE_MEMORIES] = updated.autoSaveMemories
            prefs[PrefKeys.INJECT_MEMORIES] = updated.injectMemories
            prefs[PrefKeys.CONTINUOUS_LISTENING] = updated.continuousListening
            prefs[PrefKeys.INCOMING_CALL_ENABLED] = updated.incomingCallAssistantEnabled
            prefs[PrefKeys.INCOMING_CALL_VOICE_CONFIRM] = updated.incomingCallVoiceConfirm
            prefs[PrefKeys.USE_DEVICE_TTS_FALLBACK] = updated.useDeviceTtsFallback
            prefs[PrefKeys.SMART_MODEL_ROUTING] = updated.smartModelRoutingEnabled
            prefs[PrefKeys.FAST_MODEL_ID] = updated.fastModelId
            prefs[PrefKeys.REASONING_MODEL_ID] = updated.reasoningModelId
            prefs[PrefKeys.PRIVATE_NO_MEMORY_MODE] = updated.privateNoMemoryMode
            prefs[PrefKeys.BATTERY_SAVER_MODE] = updated.batterySaverMode
            prefs[PrefKeys.DATA_SAVER_MODE] = updated.dataSaverMode
            prefs[PrefKeys.THEME_MODE] = updated.themeMode.name
            prefs[PrefKeys.VOICE_VOLUME] = updated.voiceVolume.coerceIn(0.0f, 1.0f)
            prefs[PrefKeys.PREFERRED_VOICE_GENDER] = updated.preferredVoiceGender
            prefs[PrefKeys.NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
            prefs[PrefKeys.VIBRATION_FEEDBACK] = updated.vibrationFeedbackEnabled
            prefs[PrefKeys.SMART_KEYBOARD_HELPER] = updated.smartKeyboardHelperEnabled
            prefs[PrefKeys.CLOUD_SYNC_ENABLED] = updated.cloudSyncEnabled
        }
    }
}
