package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.ChatDeepLinkAction
import com.example.automation.ChatDeepLinkResolver
import com.example.automation.ContactMatch
import com.example.automation.DeviceAutomationHelper
import com.example.automation.DeviceResourceSnapshot
import com.example.automation.ModelRouter
import com.example.automation.ModelRoutingDecision
import com.example.automation.ParsedUiCommand
import com.example.automation.ProductivitySystemHelper
import com.example.automation.ReplayableUiAction
import com.example.automation.ScreenAutomationController
import com.example.automation.SystemEnvironmentMonitor
import com.example.automation.VoiceCommandRouter
import com.example.call.IncomingCallEvent
import com.example.call.IncomingCallStateHolder
import com.example.data.local.AppDatabase
import com.example.data.local.AssistantRepository
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.WorkspaceRepository
import com.example.data.remote.ElevenLabsApiClient
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.StockMarketClient
import com.example.data.remote.firestore.AiRateLimiter
import com.example.data.remote.firestore.AppThemeMode
import com.example.data.security.ApiSettingsRepository
import com.example.data.security.AssistantPersonality
import com.example.data.security.AssistantPreferences
import com.example.data.security.ChatLanguage
import com.example.data.security.PrimaryLanguage
import com.example.data.security.VoiceLanguage
import com.example.ui.components.UiCopy
import com.example.voice.AudioPlaybackManager
import com.example.voice.LanguageDetector
import com.example.voice.VoiceRecognitionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

enum class OrbPhase { IDLE, LISTENING, THINKING, SPEAKING }

sealed interface PendingAction {
    data class WhatsAppConfirmation(
        val contactQuery: String,
        val matchedContacts: List<ContactMatch>,
        val selectedContact: ContactMatch?,
        val messageBody: String,
        val missingContactsPermission: Boolean
    ) : PendingAction

    data class PhoneCallConfirmation(
        val contactQuery: String,
        val matchedContacts: List<ContactMatch>,
        val selectedContact: ContactMatch?,
        val missingContactsPermission: Boolean
    ) : PendingAction
}

data class MemorySuggestion(
    val category: String,
    val content: String
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = AssistantRepository(db.memoryDao(), db.chatMessageDao(), db.tradingDao(), db.chatSessionDao())
    private val workspaceRepo = WorkspaceRepository(
        db.voiceMacroDao(),
        db.smartReminderDao(),
        db.voiceNoteDao(),
        db.tradingJournalDao(),
        db.watchlistNoteDao(),
        db.promptTemplateDao()
    )
    val settingsRepo = ApiSettingsRepository(application)
    private val geminiClient = GeminiApiClient()
    private val elevenLabsClient = ElevenLabsApiClient()
    private val stockClient = StockMarketClient()

    val audioPlayback = AudioPlaybackManager(application, elevenLabsClient)
    val voiceRecognizer = VoiceRecognitionManager(application)

    val memories: StateFlow<List<MemoryEntity>> = repository.memoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<AssistantPreferences> = settingsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AssistantPreferences())

    private val _activeSessionId = MutableStateFlow("default")
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    val chatSessions: StateFlow<List<ChatSessionEntity>> = (repository.sessionsFlow
        ?: MutableStateFlow(listOf(ChatSessionEntity(id = "default", title = "Main Assistant"))))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf(ChatSessionEntity(id = "default", title = "Main Assistant")))

    private val _privateSessionMessages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())

    val allMessages: StateFlow<List<ChatMessageEntity>> = combine(
        preferences,
        repository.messagesFlow,
        _privateSessionMessages
    ) { prefs, persistent, ephemeral ->
        if (prefs.privateNoMemoryMode) ephemeral else persistent
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<ChatMessageEntity>> = combine(
        preferences,
        repository.messagesFlow,
        _privateSessionMessages,
        _activeSessionId
    ) { prefs, persistent, ephemeral, sessionId ->
        if (prefs.privateNoMemoryMode) {
            ephemeral
        } else {
            persistent.filter { it.sessionId == sessionId }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val geminiConfig = settingsRepo.geminiConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.data.security.GeminiConfig())

    val elevenLabsConfig = settingsRepo.elevenLabsConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.data.security.ElevenLabsConfig())

    val activeIncomingCall: StateFlow<IncomingCallEvent?> = IncomingCallStateHolder.activeCall

    private val _liveCallActive = MutableStateFlow(false)
    val liveCallActive: StateFlow<Boolean> = _liveCallActive.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _lastUserTranscript = MutableStateFlow("")
    val lastUserTranscript: StateFlow<String> = _lastUserTranscript.asStateFlow()

    private val _lastAssistantReply = MutableStateFlow("")
    val lastAssistantReply: StateFlow<String> = _lastAssistantReply.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _actionStatusBanner = MutableStateFlow<String?>(null)
    val actionStatusBanner: StateFlow<String?> = _actionStatusBanner.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingAction?>(null)
    val pendingAction: StateFlow<PendingAction?> = _pendingAction.asStateFlow()

    private val _memorySuggestion = MutableStateFlow<MemorySuggestion?>(null)
    val memorySuggestion: StateFlow<MemorySuggestion?> = _memorySuggestion.asStateFlow()

    private val _lastRoutingDecision = MutableStateFlow<ModelRoutingDecision?>(null)
    val lastRoutingDecision: StateFlow<ModelRoutingDecision?> = _lastRoutingDecision.asStateFlow()

    private val _deviceResources = MutableStateFlow(SystemEnvironmentMonitor.readResourceSnapshot(application))
    val deviceResources: StateFlow<DeviceResourceSnapshot> = _deviceResources.asStateFlow()

    private val _detectedLanguage = MutableStateFlow("Auto-Detect")
    val detectedLanguage: StateFlow<String> = _detectedLanguage.asStateFlow()

    private val _streamingReplyText = MutableStateFlow<String?>(null)
    val streamingReplyText: StateFlow<String?> = _streamingReplyText.asStateFlow()

    private val _attachedDocumentName = MutableStateFlow<String?>(null)
    val attachedDocumentName: StateFlow<String?> = _attachedDocumentName.asStateFlow()

    private val _attachedDocumentText = MutableStateFlow<String?>(null)
    val attachedDocumentText: StateFlow<String?> = _attachedDocumentText.asStateFlow()

    val liveActionStatus: StateFlow<String?> = ScreenAutomationController.liveStepStatus

    private val _detectedLocaleTag = MutableStateFlow("en-US")
    private var listeningLaunchJob: Job? = null
    private var voiceRetryCount = 0

    init {
        viewModelScope.launch {
            val seedPrefs = application.getSharedPreferences("nehastyle_seed_flags", android.content.Context.MODE_PRIVATE)
            repository.ensureCreatorIdentitySeeded(
                alreadySeededCheck = seedPrefs.getBoolean("creator_onik_seeded", false),
                markSeeded = { seedPrefs.edit().putBoolean("creator_onik_seeded", true).apply() }
            )
            repository.ensureDefaultSession()
        }
        viewModelScope.launch {
            IncomingCallStateHolder.activeCall.collectLatest { callEvent ->
                if (callEvent != null) {
                    val prefs = settingsRepo.getPreferencesSnapshot()
                    if (prefs.incomingCallAssistantEnabled || callEvent.isSimulated) {
                        val el = settingsRepo.getElevenLabsSnapshot()
                        audioPlayback.speak(
                            text = callEvent.announcementText,
                            elevenLabsConfig = el,
                            voiceLanguage = prefs.voiceLanguage,
                            allowDeviceFallback = prefs.useDeviceTtsFallback,
                            voiceSpeed = prefs.voiceSpeed,
                            voicePitch = prefs.voicePitch,
                            volume = prefs.voiceVolume,
                            detectedLocaleTag = _detectedLocaleTag.value,
                            onComplete = {
                                if (prefs.incomingCallVoiceConfirm) {
                                    listenForIncomingCallConfirmation()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    fun getCurrentOrbPhase(isListening: Boolean, isSpeaking: Boolean, isThinking: Boolean): OrbPhase {
        return when {
            isThinking -> OrbPhase.THINKING
            isSpeaking -> OrbPhase.SPEAKING
            isListening -> OrbPhase.LISTENING
            else -> OrbPhase.IDLE
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearActionBanner() {
        _actionStatusBanner.value = null
    }

    fun stopAllDeviceActions() {
        ScreenAutomationController.emergencyStop()
        _actionStatusBanner.value = "Stopped all automated device, pointer, and keyboard actions."
    }

    fun togglePrivateNoMemoryMode() {
        viewModelScope.launch {
            val current = settingsRepo.getPreferencesSnapshot().privateNoMemoryMode
            val next = !current
            settingsRepo.updatePreferences { it.copy(privateNoMemoryMode = next) }
            if (next) {
                _memorySuggestion.value = null
                _actionStatusBanner.value = "Private Mode active: conversations excluded from long-term memory."
            } else {
                _privateSessionMessages.value = emptyList()
                _actionStatusBanner.value = "Standard Memory Mode restored."
            }
        }
    }

    fun clearPrivateSession() {
        _privateSessionMessages.value = emptyList()
        _actionStatusBanner.value = "Cleared ephemeral private session."
    }

    fun refreshDeviceResources() {
        _deviceResources.value = SystemEnvironmentMonitor.readResourceSnapshot(getApplication())
    }

    fun launchChatDeepLink(action: ChatDeepLinkAction) {
        val result = ChatDeepLinkResolver.launchDeepLink(getApplication(), action)
        result.fold(
            onSuccess = { msg -> _actionStatusBanner.value = msg },
            onFailure = { err -> _errorMessage.value = err.localizedMessage ?: "Unable to open ${action.label}" }
        )
    }

    fun toggleLiveCallMode(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _errorMessage.value = "Microphone permission is required for Live Voice Call."
            return
        }
        if (_liveCallActive.value) {
            stopLiveCallMode()
        } else {
            voiceRetryCount = 0
            _liveCallActive.value = true
            _isMuted.value = false
            _errorMessage.value = null
            val prefs = preferences.value
            if (prefs.wakeGreetingEnabled && _lastAssistantReply.value.isBlank()) {
                viewModelScope.launch {
                    val el = settingsRepo.getElevenLabsSnapshot()
                    val greet = when (prefs.primaryLanguage) {
                        PrimaryLanguage.BENGALI -> "হ্যালো! আমি নেহাস্তাইল এআই। বলুন, কীভাবে সাহায্য করতে পারি?"
                        PrimaryLanguage.HINDI -> "नमस्ते! मैं नेहास्टाइल एआई हूँ। बताइए, मैं आपकी क्या मदद कर सकती हूँ?"
                        PrimaryLanguage.MALAY -> "Hai! Saya Nehastyle AI. Apa yang boleh saya bantu hari ini?"
                        PrimaryLanguage.ARABIC -> "مرحباً! أنا نيهاستيل. كيف يمكنني مساعدتك اليوم؟"
                        else -> "Hi there! I'm Nehastyle, ready to help in any language."
                    }
                    _statusMessage.value = "Speaking..."
                    audioPlayback.speak(
                        text = greet,
                        elevenLabsConfig = el,
                        voiceLanguage = prefs.voiceLanguage,
                        allowDeviceFallback = prefs.useDeviceTtsFallback,
                        voiceSpeed = prefs.voiceSpeed,
                        voicePitch = prefs.voicePitch,
                        volume = prefs.voiceVolume,
                        detectedLocaleTag = prefs.primaryLanguage.speechLocale,
                        onComplete = {
                            if (_liveCallActive.value && !_isMuted.value) {
                                startListeningCycle(delayMs = 180L)
                            }
                        }
                    )
                }
            } else {
                startListeningCycle(delayMs = 80L)
            }
        }
    }

    fun stopLiveCallMode() {
        listeningLaunchJob?.cancel()
        listeningLaunchJob = null
        voiceRetryCount = 0
        _liveCallActive.value = false
        voiceRecognizer.stopListening()
        audioPlayback.stopSpeaking()
        _statusMessage.value = "Voice conversation paused"
    }

    fun toggleMute() {
        val nextMuted = !_isMuted.value
        _isMuted.value = nextMuted
        if (nextMuted) {
            listeningLaunchJob?.cancel()
            voiceRecognizer.stopListening()
            _statusMessage.value = "Microphone muted"
        } else if (_liveCallActive.value && !audioPlayback.isSpeaking.value && !_isThinking.value) {
            voiceRetryCount = 0
            startListeningCycle(delayMs = 120L)
        }
    }

    fun interruptAndListen(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _errorMessage.value = "Microphone permission is required for voice input."
            return
        }
        listeningLaunchJob?.cancel()
        audioPlayback.stopSpeaking()
        voiceRetryCount = 0
        _errorMessage.value = null
        _isMuted.value = false
        if (!_liveCallActive.value) {
            _liveCallActive.value = true
        }
        startListeningCycle(delayMs = 180L)
    }

    private fun startListeningCycle(delayMs: Long = 160L) {
        if (!_liveCallActive.value || _isMuted.value || _isThinking.value || audioPlayback.isSpeaking.value) return
        listeningLaunchJob?.cancel()
        listeningLaunchJob = viewModelScope.launch {
            if (delayMs > 0L) delay(delayMs)
            if (!_liveCallActive.value || _isMuted.value || _isThinking.value || audioPlayback.isSpeaking.value) {
                return@launch
            }
            val prefs = preferences.value
            val locale: String? = when (prefs.chatLanguage) {
                ChatLanguage.BENGALI -> "bn-BD"
                ChatLanguage.HINDI -> "hi-IN"
                ChatLanguage.MALAY -> "ms-MY"
                ChatLanguage.ARABIC -> "ar-SA"
                ChatLanguage.SPANISH -> "es-ES"
                ChatLanguage.FRENCH -> "fr-FR"
                ChatLanguage.ENGLISH -> "en-US"
                ChatLanguage.AUTO -> {
                    if (prefs.primaryLanguage != PrimaryLanguage.AUTO) {
                        prefs.primaryLanguage.speechLocale
                    } else {
                        null
                    }
                }
            }
            _statusMessage.value = UiCopy.forLanguage(prefs.primaryLanguage).listeningLabel
            voiceRecognizer.startListening(
                languageTag = locale,
                onResult = { spokenText ->
                    voiceRetryCount = 0
                    val detected = LanguageDetector.detectLanguage(spokenText)
                    _detectedLanguage.value = detected.name
                    _detectedLocaleTag.value = detected.localeTag
                    _lastUserTranscript.value = spokenText
                    sendMessage(spokenText, imageUri = null, speakResponse = true)
                },
                onFailure = { errorCode ->
                    if (_liveCallActive.value && !_isMuted.value && !_isThinking.value && !audioPlayback.isSpeaking.value) {
                        when (errorCode) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                            SpeechRecognizer.ERROR_AUDIO -> {
                                if (voiceRetryCount < 3) {
                                    voiceRetryCount++
                                    val backoff = if (errorCode == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 550L else 320L
                                    startListeningCycle(delayMs = backoff)
                                } else {
                                    voiceRetryCount = 0
                                    _liveCallActive.value = false
                                    _statusMessage.value = "Paused after silence — tap Orb to resume"
                                }
                            }
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                                voiceRetryCount = 0
                                _liveCallActive.value = false
                                _errorMessage.value = "Microphone permission is needed to listen."
                            }
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                                voiceRetryCount = 0
                                _liveCallActive.value = false
                                _errorMessage.value = "Speech recognition network error. Check connection and tap Orb."
                            }
                            else -> {
                                voiceRetryCount = 0
                                _liveCallActive.value = false
                                _statusMessage.value = "Tap Orb to resume listening"
                            }
                        }
                    }
                }
            )
        }
    }

    fun attachDocument(uri: Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val (name, extracted) = withContext(Dispatchers.IO) {
                var displayName = "document.txt"
                ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        c.getString(0)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                }
                val bytes = ctx.contentResolver.openInputStream(uri)?.use { stream ->
                    val buffer = ByteArray(24 * 1024)
                    val read = stream.read(buffer)
                    if (read > 0) buffer.copyOf(read) else ByteArray(0)
                } ?: ByteArray(0)
                val decoded = String(bytes, Charsets.UTF_8)
                    .replace("\u0000", "")
                    .trim()
                displayName to decoded.take(12_000)
            }
            if (extracted.isBlank()) {
                _errorMessage.value = "Could not extract readable text from $name."
            } else {
                _attachedDocumentName.value = name
                _attachedDocumentText.value = extracted
                _actionStatusBanner.value = "Attached document: $name (${extracted.length} chars)"
            }
        }
    }

    fun clearAttachedDocument() {
        _attachedDocumentName.value = null
        _attachedDocumentText.value = null
    }

    fun regenerateLastResponse() {
        val currentMsgs = messages.value
        val lastUser = currentMsgs.lastOrNull { it.role == "user" } ?: return
        val lastMsg = currentMsgs.lastOrNull()
        viewModelScope.launch {
            if (lastMsg != null && lastMsg.role == "assistant") {
                if (preferences.value.privateNoMemoryMode) {
                    _privateSessionMessages.value = _privateSessionMessages.value.dropLast(1)
                } else {
                    repository.deleteMessage(lastMsg.id)
                }
            }
            sendMessage(
                text = lastUser.chatText,
                imageUri = lastUser.imageUri?.let { Uri.parse(it) },
                speakResponse = false,
                appendUserBubble = false
            )
        }
    }

    fun exportActiveSessionText(format: String = "MARKDOWN"): String {
        val activeMsgs = messages.value
        val title = chatSessions.value.firstOrNull { it.id == _activeSessionId.value }?.title ?: "Nehastyle Chat"
        return when (format.uppercase()) {
            "JSON" -> {
                val arr = JSONArray()
                activeMsgs.forEach { m ->
                    arr.put(
                        JSONObject()
                            .put("role", m.role)
                            .put("text", m.chatText)
                            .put("timestamp", m.timestamp)
                    )
                }
                JSONObject()
                    .put("session", title)
                    .put("messages", arr)
                    .toString(2)
            }
            "TEXT" -> buildString {
                appendLine("=== $title ===")
                activeMsgs.forEach { m ->
                    appendLine("[${m.role.uppercase()}] ${m.chatText}")
                    appendLine()
                }
            }
            else -> buildString {
                appendLine("# $title")
                appendLine()
                activeMsgs.forEach { m ->
                    val speaker = if (m.role == "user") "**You**" else "**Nehastyle AI**"
                    appendLine("$speaker:")
                    appendLine(m.chatText)
                    appendLine()
                }
            }
        }
    }

    fun sendMessage(
        text: String,
        imageUri: Uri? = null,
        speakResponse: Boolean = true,
        appendUserBubble: Boolean = true
    ) {
        val trimmed = text.trim()
        val docName = _attachedDocumentName.value
        val docText = _attachedDocumentText.value
        if (trimmed.isBlank() && imageUri == null && docText.isNullOrBlank()) return

        viewModelScope.launch {
            if (!AiRateLimiter.checkAndRecord(30L)) {
                _errorMessage.value = "Rate limit protection active. Please wait a few seconds before sending again."
                return@launch
            }
            _isThinking.value = true
            _streamingReplyText.value = null
            _errorMessage.value = null
            _statusMessage.value = "Thinking..."
            voiceRecognizer.stopListening()
            refreshDeviceResources()

            val gConfig = settingsRepo.getGeminiSnapshot()
            val elConfig = settingsRepo.getElevenLabsSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val isPrivate = prefs.privateNoMemoryMode

            val ctx = getApplication<Application>()
            val baseUserText = trimmed.ifBlank {
                if (!docName.isNullOrBlank()) "Summarize and analyze $docName" else "Analyze attached photo"
            }
            val userDisplayText = if (!docName.isNullOrBlank() && appendUserBubble) {
                "$baseUserText\n[Document: $docName]"
            } else {
                baseUserText
            }
            val sessionId = _activeSessionId.value
            if (appendUserBubble) {
                val userMsg = ChatMessageEntity(
                    id = if (isPrivate) System.currentTimeMillis() else 0L,
                    sessionId = sessionId,
                    role = "user",
                    chatText = userDisplayText,
                    imageUri = imageUri?.toString()
                )
                if (isPrivate) {
                    _privateSessionMessages.value = _privateSessionMessages.value + userMsg
                } else {
                    repository.addMessage(userMsg)
                    repository.touchSessionWithPreview(sessionId, userDisplayText)
                }
            }

            if (!docText.isNullOrBlank()) {
                _attachedDocumentName.value = null
                _attachedDocumentText.value = null
            }

            val immediateCmd = VoiceCommandRouter.matchImmediateCommand(baseUserText)
            if (immediateCmd is ParsedUiCommand.EmergencyStop) {
                ScreenAutomationController.emergencyStop()
                val stopText = "All automated device, pointer, and keyboard actions have been stopped."
                _lastAssistantReply.value = stopText
                _actionStatusBanner.value = stopText
                val assistantMsg = ChatMessageEntity(
                    id = if (isPrivate) System.currentTimeMillis() + 1 else 0L,
                    sessionId = sessionId,
                    role = "assistant",
                    chatText = stopText,
                    speechText = stopText,
                    intentType = "UI_ACTION",
                    intentSummary = "STOP ALL ACTIONS executed"
                )
                if (isPrivate) {
                    _privateSessionMessages.value = _privateSessionMessages.value + assistantMsg
                } else {
                    repository.addMessage(assistantMsg)
                }
                _isThinking.value = false
                if (speakResponse) {
                    audioPlayback.speak(
                        text = stopText,
                        elevenLabsConfig = elConfig,
                        voiceLanguage = prefs.voiceLanguage,
                        allowDeviceFallback = true,
                        voiceSpeed = prefs.voiceSpeed,
                        voicePitch = prefs.voicePitch,
                        volume = prefs.voiceVolume,
                        detectedLocaleTag = _detectedLocaleTag.value
                    )
                }
                _statusMessage.value = "Automation stopped"
                return@launch
            }

            var bitmap = imageUri?.let { loadBitmap(it) }
            val mems = if (!isPrivate && prefs.injectMemories) repository.getRecentMemories(25) else emptyList()
            val history = if (isPrivate) {
                _privateSessionMessages.value.dropLast(1).takeLast(12)
            } else {
                repository.getRecentMessagesForSession(sessionId, 14).dropLast(1)
            }

            val immediateExecStatus: String? = if (immediateCmd != null) {
                val res = VoiceCommandRouter.executeParsedCommand(ctx, immediateCmd)
                res.fold(
                    onSuccess = { ok ->
                        _actionStatusBanner.value = ok
                        "Pre-executed UI action succeeded: $ok"
                    },
                    onFailure = { err ->
                        val msg = err.localizedMessage ?: "UI action unavailable"
                        _actionStatusBanner.value = msg
                        "Pre-executed UI action failed: $msg"
                    }
                )
            } else {
                null
            }

            if (immediateExecStatus != null && gConfig.apiKey.isBlank()) {
                val replyText = immediateExecStatus.removePrefix("Pre-executed UI action succeeded: ")
                _lastAssistantReply.value = replyText
                val assistantMsg = ChatMessageEntity(
                    id = if (isPrivate) System.currentTimeMillis() + 1 else 0L,
                    sessionId = sessionId,
                    role = "assistant",
                    chatText = replyText,
                    speechText = replyText,
                    intentType = "UI_ACTION",
                    intentSummary = replyText
                )
                if (isPrivate) {
                    _privateSessionMessages.value = _privateSessionMessages.value + assistantMsg
                } else {
                    repository.addMessage(assistantMsg)
                }
                _isThinking.value = false
                _statusMessage.value = "Ready"
                return@launch
            }

            val shortcutContext = handleVoiceMacroOrClockShortcut(baseUserText)
            val screenAwarenessContext = if (
                ScreenAutomationController.isAutomationEnabled.value &&
                !ScreenAutomationController.emergencyStopped.value &&
                VoiceCommandRouter.isScreenQuery(baseUserText)
            ) {
                ScreenAutomationController.refreshSnapshot()
                if (bitmap == null && ScreenAutomationController.screenCaptureConsent.value) {
                    bitmap = captureScreenBitmapIfPermitted()
                }
                ScreenAutomationController.buildPromptContext()
            } else {
                null
            }
            val promptForGemini = buildString {
                append(baseUserText)
                if (!docText.isNullOrBlank()) {
                    append("\n\n[ATTACHED DOCUMENT ($docName):\n$docText\n]")
                }
                if (immediateExecStatus != null) {
                    append("\n\n[PRE_EXECUTED_UI_RESULT: $immediateExecStatus. Do NOT set intent=\"UI_ACTION\" again; confirm this outcome clearly in the user's language.]")
                }
                if (shortcutContext != null) {
                    append("\n\n[DEVICE AUTOMATION CONTEXT: $shortcutContext]")
                }
                if (screenAwarenessContext != null) {
                    append("\n\n[ACTIVE SCREEN CONTEXT:\n$screenAwarenessContext]")
                }
            }

            val localDetected = LanguageDetector.detectLanguage(baseUserText)
            if (baseUserText.isNotBlank()) {
                _detectedLanguage.value = localDetected.name
                _detectedLocaleTag.value = localDetected.localeTag
            }

            val routing = ModelRouter.selectModel(
                config = gConfig,
                prefs = prefs,
                userText = baseUserText,
                hasMediaOrDoc = bitmap != null || !docText.isNullOrBlank(),
                isLiveVoiceTurn = _liveCallActive.value
            )
            _lastRoutingDecision.value = routing

            val shouldStreamChatOnly = !_liveCallActive.value &&
                immediateCmd == null &&
                shortcutContext == null &&
                screenAwarenessContext == null &&
                !looksLikeDeviceOrAppIntent(baseUserText)

            if (shouldStreamChatOnly) {
                val streamBuilder = StringBuilder()
                val streamResult = runCatching {
                    val sysInst = buildString {
                        appendLine("You are Nehastyle AI, a flagship, warm, multilingual assistant created by Onik.")
                        appendLine(prefs.chatLanguage.promptDirective)
                        if (!prefs.privateNoMemoryMode && prefs.injectMemories && mems.isNotEmpty()) {
                            appendLine("Known User Memories:")
                            mems.forEach { appendLine("- [${it.category}] ${it.content}") }
                        }
                        if (history.isNotEmpty()) {
                            appendLine("Recent Context:")
                            history.takeLast(6).forEach { h ->
                                appendLine("${h.role}: ${h.chatText.take(300)}")
                            }
                        }
                    }
                    geminiClient.streamPlainResponse(
                        apiKey = gConfig.apiKey,
                        modelId = routing.modelId,
                        systemInstruction = sysInst,
                        prompt = promptForGemini,
                        bitmap = bitmap
                    ).collect { chunk ->
                        streamBuilder.append(chunk)
                        _streamingReplyText.value = streamBuilder.toString()
                    }
                }
                _streamingReplyText.value = null
                if (streamResult.isSuccess && streamBuilder.toString().isNotBlank()) {
                    _isThinking.value = false
                    val finalText = streamBuilder.toString().trim()
                    _lastAssistantReply.value = finalText
                    val assistantMsg = ChatMessageEntity(
                        id = if (isPrivate) System.currentTimeMillis() + 1 else 0L,
                        sessionId = sessionId,
                        role = "assistant",
                        chatText = finalText,
                        speechText = finalText,
                        intentSummary = "Streamed • ${routing.modelId.removePrefix("models/")}"
                    )
                    if (isPrivate) {
                        _privateSessionMessages.value = _privateSessionMessages.value + assistantMsg
                    } else {
                        repository.addMessage(assistantMsg)
                    }
                    if (speakResponse && !_isMuted.value) {
                        audioPlayback.speak(
                            text = finalText,
                            elevenLabsConfig = elConfig,
                            voiceLanguage = prefs.voiceLanguage,
                            allowDeviceFallback = prefs.useDeviceTtsFallback,
                            voiceSpeed = prefs.voiceSpeed,
                            voicePitch = prefs.voicePitch,
                            volume = prefs.voiceVolume,
                            detectedLocaleTag = _detectedLocaleTag.value
                        )
                    }
                    _statusMessage.value = "Ready"
                    return@launch
                }
            }

            val result = geminiClient.generateAssistantTurn(
                apiKey = gConfig.apiKey,
                modelId = routing.modelId,
                userText = promptForGemini,
                bitmap = bitmap,
                preferences = prefs,
                memories = mems,
                recentHistory = history,
                fallbackModels = routing.fallbackModels
            )

            _isThinking.value = false

            result.onSuccess { ai ->
                val activeModel = ai.usedModelId.ifBlank { routing.modelId.removePrefix("models/") }
                val usedFallback = !activeModel.equals(routing.modelId.removePrefix("models/"), ignoreCase = true)
                if (usedFallback) {
                    _lastRoutingDecision.value = routing.copy(
                        modelId = activeModel,
                        reason = "${routing.reason} (auto-fallback to $activeModel)"
                    )
                }

                _lastAssistantReply.value = ai.chatReply
                val resolvedLangName = ai.detectedLanguage?.takeIf { it.isNotBlank() } ?: localDetected.name
                _detectedLanguage.value = resolvedLangName
                val replyDetected = LanguageDetector.detectLanguage(ai.speechReply.ifBlank { ai.chatReply })
                _detectedLocaleTag.value = replyDetected.localeTag

                val actionSummary = handleAiIntent(ai)
                val routedTag = if (prefs.smartModelRoutingEnabled || usedFallback) {
                    if (usedFallback) "Model: $activeModel (fallback)" else "Model: $activeModel"
                } else null
                val assistantMsg = ChatMessageEntity(
                    id = if (isPrivate) System.currentTimeMillis() + 1 else 0L,
                    sessionId = sessionId,
                    role = "assistant",
                    chatText = ai.chatReply,
                    speechText = ai.speechReply,
                    intentType = ai.intent.takeIf { it != "NONE" },
                    intentSummary = listOfNotNull(actionSummary, routedTag)
                        .joinToString(" • ")
                        .takeIf { it.isNotBlank() }
                )

                if (isPrivate) {
                    _privateSessionMessages.value = _privateSessionMessages.value + assistantMsg
                } else {
                    repository.addMessage(assistantMsg)
                }

                if (!isPrivate && !ai.memoryContent.isNullOrBlank() && prefs.autoSaveMemories) {
                    _memorySuggestion.value = MemorySuggestion(
                        category = ai.memoryCategory ?: "FACT",
                        content = ai.memoryContent
                    )
                }

                if (speakResponse) {
                    _statusMessage.value = "Speaking..."
                    val effectiveElConfig = if (prefs.dataSaverMode && _deviceResources.value.meteredNetworkActive) {
                        elConfig.copy(apiKey = "")
                    } else {
                        elConfig
                    }
                    audioPlayback.speak(
                        text = ai.speechReply.ifBlank { ai.chatReply },
                        elevenLabsConfig = effectiveElConfig,
                        voiceLanguage = prefs.voiceLanguage,
                        allowDeviceFallback = prefs.useDeviceTtsFallback || prefs.dataSaverMode,
                        voiceSpeed = prefs.voiceSpeed,
                        voicePitch = prefs.voicePitch,
                        volume = prefs.voiceVolume,
                        detectedLocaleTag = _detectedLocaleTag.value,
                        onError = { msg -> _actionStatusBanner.value = msg },
                        onComplete = {
                            if (_liveCallActive.value && !_isMuted.value && prefs.continuousListening) {
                                _statusMessage.value = "Listening..."
                                startListeningCycle(delayMs = 180L)
                            } else {
                                _liveCallActive.value = false
                                _statusMessage.value = "Tap the Orb to talk"
                            }
                        }
                    )
                } else {
                    _statusMessage.value = "Ready"
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to get AI response."
                _errorMessage.value = msg
                _statusMessage.value = "Tap Orb to retry"
                _liveCallActive.value = false
            }
        }
    }

    private fun looksLikeDeviceOrAppIntent(text: String): Boolean {
        val lower = text.lowercase()
        val triggers = listOf(
            "open ", "launch ", "whatsapp", "call ", "dial ", "youtube", "music", "play ",
            "stock ", "ticker", "scroll ", "swipe ", "tap ", "click ", "timer", "alarm"
        )
        return triggers.any { lower.contains(it) }
    }

    fun replaySpeech(chatMsg: ChatMessageEntity) {
        viewModelScope.launch {
            val elConfig = settingsRepo.getElevenLabsSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val textToSpeak = chatMsg.speechText.ifBlank { chatMsg.chatText }
            val detected = LanguageDetector.detectLanguage(textToSpeak)
            audioPlayback.speak(
                text = textToSpeak,
                elevenLabsConfig = elConfig,
                voiceLanguage = prefs.voiceLanguage,
                allowDeviceFallback = prefs.useDeviceTtsFallback,
                voiceSpeed = prefs.voiceSpeed,
                voicePitch = prefs.voicePitch,
                volume = prefs.voiceVolume,
                detectedLocaleTag = detected.localeTag,
                onError = { _errorMessage.value = it }
            )
        }
    }

    fun pauseVoicePlayback() {
        audioPlayback.pauseSpeaking()
        _statusMessage.value = "Speech paused"
    }

    fun resumeVoicePlayback() {
        audioPlayback.resumeSpeaking()
        _statusMessage.value = "Speaking..."
    }

    private suspend fun handleAiIntent(ai: com.example.data.remote.AssistantAiResponse): String? {
        val ctx = getApplication<Application>()
        return when (ai.intent) {
            "OPEN_APP" -> {
                val appName = ai.targetApp.orEmpty()
                val res = DeviceAutomationHelper.openApp(ctx, appName)
                val status = res.getOrElse { it.localizedMessage ?: "Failed to open $appName" }
                _actionStatusBanner.value = status
                status
            }
            "WHATSAPP_MESSAGE" -> {
                val query = ai.contactQuery.orEmpty()
                val msg = ai.messageBody.orEmpty()
                val hasContacts = android.content.pm.PackageManager.PERMISSION_GRANTED ==
                    androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CONTACTS)
                val contacts = if (hasContacts && query.isNotBlank()) {
                    DeviceAutomationHelper.searchContacts(ctx, query)
                } else {
                    emptyList()
                }
                _pendingAction.value = PendingAction.WhatsAppConfirmation(
                    contactQuery = query,
                    matchedContacts = contacts,
                    selectedContact = contacts.firstOrNull(),
                    messageBody = msg,
                    missingContactsPermission = !hasContacts
                )
                "Prepared WhatsApp draft for ${contacts.firstOrNull()?.name ?: query}"
            }
            "PHONE_CALL" -> {
                val query = ai.contactQuery.orEmpty()
                val hasContacts = android.content.pm.PackageManager.PERMISSION_GRANTED ==
                    androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_CONTACTS)
                val contacts = if (hasContacts && query.isNotBlank()) {
                    DeviceAutomationHelper.searchContacts(ctx, query)
                } else {
                    emptyList()
                }
                _pendingAction.value = PendingAction.PhoneCallConfirmation(
                    contactQuery = query,
                    matchedContacts = contacts,
                    selectedContact = contacts.firstOrNull(),
                    missingContactsPermission = !hasContacts
                )
                "Ready to call ${contacts.firstOrNull()?.name ?: query}"
            }
            "YOUTUBE_MUSIC" -> {
                val action = ai.musicAction ?: "SEARCH"
                val res = DeviceAutomationHelper.controlYouTubeMusic(ctx, action, ai.musicQuery)
                val status = res.getOrElse { it.localizedMessage ?: "YouTube media error" }
                _actionStatusBanner.value = status
                status
            }
            "STOCK_LOOKUP" -> {
                val sym = ai.stockSymbol.orEmpty()
                if (sym.isNotBlank()) {
                    val quoteRes = stockClient.fetchQuote(sym)
                    quoteRes.fold(
                        onSuccess = { q ->
                            val summary = "${q.symbol}: ${q.currency} ${String.format("%.2f", q.currentPrice)} (${String.format("%+.2f", q.changePercent)}%)"
                            _actionStatusBanner.value = summary
                            summary
                        },
                        onFailure = { "Stock lookup: $sym" }
                    )
                } else null
            }
            "UI_ACTION" -> {
                val res = VoiceCommandRouter.executeUiAction(
                    context = ctx,
                    uiAction = ai.uiAction,
                    target = ai.uiTarget,
                    textInput = ai.uiTextInput
                )
                val status = res.getOrElse { it.localizedMessage ?: "UI action paused or unavailable" }
                _actionStatusBanner.value = status
                status
            }
            else -> null
        }
    }

    private suspend fun captureScreenBitmapIfPermitted(): Bitmap? {
        return suspendCancellableCoroutine { cont ->
            ScreenAutomationController.captureVisualScreenIfPermitted { res ->
                if (cont.isActive) {
                    cont.resume(res.getOrNull())
                }
            }
        }
    }

    private suspend fun handleVoiceMacroOrClockShortcut(userText: String): String? {
        val ctx = getApplication<Application>()
        val lower = userText.lowercase()

        // 1. Check saved voice macro trigger phrases
        val macros = runCatching {
            workspaceRepo.ensureDefaultsSeeded()
            workspaceRepo.getAllMacros()
        }.getOrDefault(emptyList())
        val matchedMacro = macros.firstOrNull {
            it.triggerPhrase.isNotBlank() && lower.contains(it.triggerPhrase.lowercase())
        }
        if (matchedMacro != null) {
            workspaceRepo.markMacroRun(matchedMacro)
            val macroRes = VoiceCommandRouter.runMacroSteps(
                context = ctx,
                macroName = matchedMacro.name,
                stepsText = matchedMacro.stepsText,
                onStepStatus = { stepMsg -> _actionStatusBanner.value = stepMsg }
            )
            val pendingReminders = runCatching { workspaceRepo.getPendingReminders() }.getOrDefault(emptyList())
            val remSummary = if (pendingReminders.isEmpty()) {
                "No pending smart reminders."
            } else {
                pendingReminders.take(5).joinToString("; ") { "${it.title} (${it.triggerType}: ${it.triggerValue})" }
            }
            val macroOutcome = macroRes.getOrElse { it.localizedMessage ?: "Macro steps partially paused" }
            _actionStatusBanner.value = macroOutcome
            return "Saved voice macro '${matchedMacro.name}' outcome: $macroOutcome. Steps: ${matchedMacro.stepsText.replace("\n", " | ")}. Pending reminders: $remSummary"
        }

        // 2. Voice timer command (e.g., "set timer for 10 minutes", "timer 45 seconds")
        if (lower.contains("timer")) {
            val match = Regex("""(\d+)\s*(hour|hours|hr|hrs|minute|minutes|min|mins|second|seconds|sec|secs)""").find(lower)
            if (match != null) {
                val amount = match.groupValues[1].toIntOrNull() ?: 0
                val unit = match.groupValues[2]
                val seconds = when {
                    unit.startsWith("h") -> amount * 3600
                    unit.startsWith("m") -> amount * 60
                    else -> amount
                }
                if (seconds > 0) {
                    val res = ProductivitySystemHelper.setTimer(ctx, seconds, "Nehastyle Voice Timer")
                    val status = res.getOrElse { it.localizedMessage ?: "Timer fallback" }
                    _actionStatusBanner.value = status
                    return status
                }
            }
        }

        // 3. Voice alarm command (e.g., "set alarm for 7:30 am", "alarm 06:45")
        if (lower.contains("alarm")) {
            val timeMatch = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""").find(lower)
            if (timeMatch != null) {
                var hour = timeMatch.groupValues[1].toIntOrNull() ?: return null
                val minute = timeMatch.groupValues[2].toIntOrNull() ?: 0
                val amPm = timeMatch.groupValues[3]
                if (amPm == "pm" && hour in 1..11) hour += 12
                if (amPm == "am" && hour == 12) hour = 0
                if (hour in 0..23 && minute in 0..59) {
                    val res = ProductivitySystemHelper.setAlarm(ctx, hour, minute, "Nehastyle Voice Alarm")
                    val status = res.getOrElse { it.localizedMessage ?: "Alarm fallback" }
                    _actionStatusBanner.value = status
                    return status
                }
            }
        }
        return null
    }

    fun selectWhatsAppContact(contact: ContactMatch) {
        val current = _pendingAction.value as? PendingAction.WhatsAppConfirmation ?: return
        _pendingAction.value = current.copy(selectedContact = contact)
    }

    fun updateWhatsAppMessage(newMessage: String) {
        val current = _pendingAction.value as? PendingAction.WhatsAppConfirmation ?: return
        _pendingAction.value = current.copy(messageBody = newMessage)
    }

    fun refreshContactsForPendingAction() {
        val ctx = getApplication<Application>()
        when (val current = _pendingAction.value) {
            is PendingAction.WhatsAppConfirmation -> {
                val contacts = DeviceAutomationHelper.searchContacts(ctx, current.contactQuery)
                _pendingAction.value = current.copy(
                    matchedContacts = contacts,
                    selectedContact = contacts.firstOrNull(),
                    missingContactsPermission = false
                )
            }
            is PendingAction.PhoneCallConfirmation -> {
                val contacts = DeviceAutomationHelper.searchContacts(ctx, current.contactQuery)
                _pendingAction.value = current.copy(
                    matchedContacts = contacts,
                    selectedContact = contacts.firstOrNull(),
                    missingContactsPermission = false
                )
            }
            null -> {}
        }
    }

    fun confirmWhatsAppSend() {
        val current = _pendingAction.value as? PendingAction.WhatsAppConfirmation ?: return
        val res = DeviceAutomationHelper.sendWhatsAppMessage(
            context = getApplication(),
            phoneNumber = current.selectedContact?.phoneNumber,
            message = current.messageBody
        )
        _pendingAction.value = null
        _actionStatusBanner.value = res.getOrElse { it.localizedMessage ?: "Failed to open WhatsApp" }
    }

    fun selectPhoneContact(contact: ContactMatch) {
        val current = _pendingAction.value as? PendingAction.PhoneCallConfirmation ?: return
        _pendingAction.value = current.copy(selectedContact = contact)
    }

    fun confirmPhoneCall(manualNumber: String? = null) {
        val current = _pendingAction.value as? PendingAction.PhoneCallConfirmation ?: return
        val number = manualNumber?.takeIf { it.isNotBlank() } ?: current.selectedContact?.phoneNumber.orEmpty()
        val res = DeviceAutomationHelper.initiatePhoneCall(getApplication(), number)
        _pendingAction.value = null
        _actionStatusBanner.value = res.getOrElse { it.localizedMessage ?: "Unable to start call" }
    }

    fun dismissPendingAction() {
        _pendingAction.value = null
    }

    fun acceptMemorySuggestion() {
        val suggestion = _memorySuggestion.value ?: return
        _memorySuggestion.value = null
        viewModelScope.launch {
            repository.saveMemory(suggestion.category, suggestion.content, "AI Conversation")
            _actionStatusBanner.value = "Saved to AI Memory"
        }
    }

    fun dismissMemorySuggestion() {
        _memorySuggestion.value = null
    }

    fun addManualMemory(category: String, content: String) {
        viewModelScope.launch {
            repository.saveMemory(category, content, "Manual Entry")
        }
    }

    fun updateMemory(memory: MemoryEntity, newContent: String, newCategory: String) {
        viewModelScope.launch {
            repository.updateMemory(memory, newContent, newCategory)
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
        }
    }

    fun createNewChatSession(title: String = "New Chat") {
        viewModelScope.launch {
            val created = repository.createSession(title)
            _activeSessionId.value = created.id
            _actionStatusBanner.value = "Started new chat: ${created.title}"
        }
    }

    fun selectChatSession(sessionId: String) {
        _activeSessionId.value = sessionId
    }

    fun renameChatSession(sessionId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameSession(sessionId, newTitle)
        }
    }

    fun togglePinChatSession(session: ChatSessionEntity) {
        viewModelScope.launch {
            repository.setSessionPinned(session.id, !session.isPinned)
        }
    }

    fun deleteChatSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = "default"
            }
        }
    }

    fun resendMessage(msg: ChatMessageEntity) {
        if (msg.chatText.isNotBlank()) {
            sendMessage(msg.chatText, speakResponse = true)
        }
    }

    fun togglePinMessage(msg: ChatMessageEntity) {
        viewModelScope.launch {
            if (preferences.value.privateNoMemoryMode) {
                _privateSessionMessages.value = _privateSessionMessages.value.map {
                    if (it.id == msg.id) it.copy(isPinned = !it.isPinned) else it
                }
            } else {
                repository.setMessagePinned(msg.id, !msg.isPinned)
            }
        }
    }

    fun deleteChatMessage(id: Long) {
        viewModelScope.launch {
            if (preferences.value.privateNoMemoryMode) {
                _privateSessionMessages.value = _privateSessionMessages.value.filterNot { it.id == id }
            } else {
                repository.deleteMessage(id)
            }
        }
    }

    fun clearChatHistory(keepPinned: Boolean = false) {
        viewModelScope.launch {
            if (preferences.value.privateNoMemoryMode) {
                _privateSessionMessages.value = if (keepPinned) {
                    _privateSessionMessages.value.filter { it.isPinned }
                } else {
                    emptyList()
                }
            } else {
                repository.clearChatHistory(keepPinned = keepPinned)
            }
        }
    }

    fun clearActiveSessionHistory(keepPinned: Boolean = false) {
        viewModelScope.launch {
            if (preferences.value.privateNoMemoryMode) {
                clearChatHistory(keepPinned)
            } else {
                repository.clearChatHistoryForSession(_activeSessionId.value, keepPinned = keepPinned)
            }
        }
    }

    fun setPersonality(personality: AssistantPersonality) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(personality = personality) }
        }
    }

    fun setPrimaryLanguage(language: PrimaryLanguage, speakFeedback: Boolean = false) {
        viewModelScope.launch {
            settingsRepo.updatePreferences {
                it.copy(
                    primaryLanguage = language,
                    chatLanguage = language.chatLanguage,
                    voiceLanguage = language.voiceLanguage,
                    autoDetectLanguage = language == PrimaryLanguage.AUTO
                )
            }
            _detectedLanguage.value = if (language == PrimaryLanguage.AUTO) "Auto-Detect" else language.englishLabel
            _detectedLocaleTag.value = language.speechLocale
            val copy = UiCopy.forLanguage(language)
            _statusMessage.value = copy.tapOrbPrompt
            _actionStatusBanner.value = "Voice language set to ${language.englishLabel}"
            if (speakFeedback && !_isMuted.value && !_isThinking.value) {
                val el = settingsRepo.getElevenLabsSnapshot()
                val prefs = settingsRepo.getPreferencesSnapshot()
                val spokenSample = when (language) {
                    PrimaryLanguage.BENGALI -> "হ্যালো! এখন থেকে আমি আপনার সাথে বাংলায় কথা বলবো।"
                    PrimaryLanguage.HINDI -> "नमस्ते! अब मैं आपसे हिन्दी में बात करूँगी।"
                    PrimaryLanguage.MALAY -> "Hai! Sekarang saya bersedia membantu dalam Bahasa Melayu."
                    PrimaryLanguage.ARABIC -> "مرحباً! أنا جاهزة لمساعدتك باللغة العربية."
                    PrimaryLanguage.ENGLISH -> "Voice language switched to English. I am ready to help."
                    PrimaryLanguage.AUTO -> "Auto-detect enabled. Speak in any language and I will reply naturally."
                }
                audioPlayback.speak(
                    text = spokenSample,
                    elevenLabsConfig = el,
                    voiceLanguage = language.voiceLanguage,
                    allowDeviceFallback = prefs.useDeviceTtsFallback,
                    voiceSpeed = prefs.voiceSpeed,
                    voicePitch = prefs.voicePitch,
                    detectedLocaleTag = language.speechLocale
                )
            }
        }
    }

    fun setLanguagePair(chatLang: ChatLanguage, voiceLang: VoiceLanguage) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(chatLanguage = chatLang, voiceLanguage = voiceLang) }
        }
    }

    fun setAutoSaveMemories(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(autoSaveMemories = enabled) }
        }
    }

    fun setInjectMemories(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(injectMemories = enabled) }
        }
    }

    fun setVoiceSpeed(speed: Float) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(voiceSpeed = speed.coerceIn(0.75f, 1.35f)) }
        }
    }

    fun setVoicePitch(pitch: Float) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(voicePitch = pitch.coerceIn(0.80f, 1.25f)) }
        }
    }

    fun setVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        audioPlayback.setLiveVolume(clamped)
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(voiceVolume = clamped) }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(themeMode = mode) }
        }
    }

    fun applyVoiceTonePreset(speed: Float, pitch: Float, presetLabel: String) {
        viewModelScope.launch {
            settingsRepo.updatePreferences {
                it.copy(
                    voiceSpeed = speed.coerceIn(0.75f, 1.35f),
                    voicePitch = pitch.coerceIn(0.80f, 1.25f)
                )
            }
            _actionStatusBanner.value = "Voice tone set to $presetLabel (${String.format("%.2fx", speed)})"
        }
    }

    fun setAutoDetectLanguage(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                setPrimaryLanguage(PrimaryLanguage.AUTO, speakFeedback = false)
            } else {
                val target = if (preferences.value.primaryLanguage == PrimaryLanguage.AUTO) {
                    PrimaryLanguage.ENGLISH
                } else {
                    preferences.value.primaryLanguage
                }
                setPrimaryLanguage(target, speakFeedback = false)
            }
        }
    }

    fun setContinuousListening(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(continuousListening = enabled) }
        }
    }

    fun setSmartModelRouting(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(smartModelRoutingEnabled = enabled) }
        }
    }

    fun setIncomingCallAssistantEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(incomingCallAssistantEnabled = enabled) }
        }
    }

    fun setIncomingCallVoiceConfirm(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.updatePreferences { it.copy(incomingCallVoiceConfirm = enabled) }
        }
    }

    fun triggerSimulatedIncomingCall(callerName: String = "Alex") {
        IncomingCallStateHolder.emitIncomingCall(
            IncomingCallEvent(
                callerName = callerName,
                maskedNumber = "•••• 9842",
                announcementText = "Incoming call from $callerName. Would you like to answer?",
                isSimulated = true
            )
        )
    }

    fun answerIncomingCall() {
        val res = IncomingCallStateHolder.answerCall(getApplication())
        _actionStatusBanner.value = res.getOrElse { it.localizedMessage ?: "Cannot answer call" }
    }

    fun declineIncomingCall() {
        val res = IncomingCallStateHolder.declineCall(getApplication())
        _actionStatusBanner.value = res.getOrElse { it.localizedMessage ?: "Call declined" }
    }

    private fun listenForIncomingCallConfirmation() {
        val ctx = getApplication<Application>()
        if (android.content.pm.PackageManager.PERMISSION_GRANTED !=
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO)
        ) {
            return
        }
        voiceRecognizer.startListening(
            languageTag = null,
            onResult = { spoken ->
                val lower = spoken.lowercase()
                when {
                    lower.contains("yes") || lower.contains("answer") || lower.contains("pick") ||
                        lower.contains("accept") || lower.contains("haan") || lower.contains("ha") -> {
                        answerIncomingCall()
                    }
                    lower.contains("no") || lower.contains("decline") || lower.contains("reject") ||
                        lower.contains("dismiss") || lower.contains("nahi") -> {
                        declineIncomingCall()
                    }
                }
            },
            onFailure = {}
        )
    }

    private suspend fun loadBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val resolver = getApplication<Application>().contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = max(info.size.width, info.size.height)
                    if (maxDim > 1280) {
                        val ratio = 1280f / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).roundToInt().coerceAtLeast(1),
                            (info.size.height * ratio).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sampleSize = 1
                val maxSide = max(bounds.outWidth, bounds.outHeight)
                while (maxSide / sampleSize > 1280) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            }
        } catch (_: Throwable) {
            _actionStatusBanner.value = "Selected image could not be loaded (missing or too large)."
            null
        }
    }

    override fun onCleared() {
        super.onCleared()
        listeningLaunchJob?.cancel()
        voiceRecognizer.stopListening()
        audioPlayback.release()
    }
}
