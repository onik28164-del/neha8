package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.CalendarConflictResult
import com.example.automation.DocumentContentSnapshot
import com.example.automation.LocationSnapshot
import com.example.automation.ModelRouter
import com.example.automation.ProductivitySystemHelper
import com.example.data.local.AppDatabase
import com.example.data.local.AssistantRepository
import com.example.data.local.PromptTemplateEntity
import com.example.data.local.SmartReminderEntity
import com.example.data.local.TradingJournalEntity
import com.example.data.local.VoiceMacroEntity
import com.example.data.local.VoiceNoteEntity
import com.example.data.local.WatchlistNoteEntity
import com.example.data.local.WorkspaceRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.StockMarketClient
import com.example.data.security.ApiSettingsRepository
import com.example.voice.AudioPlaybackManager
import com.example.voice.VoiceRecognitionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

enum class ClipboardActionKind(val label: String) {
    SUMMARIZE("Summarize"),
    TRANSLATE("Translate"),
    EXPLAIN("Explain"),
    SAVE_MEMORY("Save to Memory")
}

data class FxConversionResult(
    val pairSymbol: String,
    val rate: Double,
    val convertedAmount: Double
)

class WorkspaceViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val assistantRepo = AssistantRepository(db.memoryDao(), db.chatMessageDao(), db.tradingDao())
    private val workspaceRepo = WorkspaceRepository(
        db.voiceMacroDao(),
        db.smartReminderDao(),
        db.voiceNoteDao(),
        db.tradingJournalDao(),
        db.watchlistNoteDao(),
        db.promptTemplateDao()
    )
    private val settingsRepo = ApiSettingsRepository(application)
    private val geminiClient = GeminiApiClient()
    private val stockClient = StockMarketClient()
    val audioPlayer = AudioPlaybackManager(application)
    val voiceRecognizer = VoiceRecognitionManager(application)

    val macros: StateFlow<List<VoiceMacroEntity>> = workspaceRepo.macrosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<SmartReminderEntity>> = workspaceRepo.remindersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceNotes: StateFlow<List<VoiceNoteEntity>> = workspaceRepo.voiceNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tradingJournal: StateFlow<List<TradingJournalEntity>> = workspaceRepo.tradingJournalFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchlistNotes: StateFlow<List<WatchlistNoteEntity>> = workspaceRepo.watchlistNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val promptTemplates: StateFlow<List<PromptTemplateEntity>> = workspaceRepo.promptTemplatesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Smart Routines & Clipboard state
    private val _macroOutput = MutableStateFlow("")
    val macroOutput: StateFlow<String> = _macroOutput.asStateFlow()

    private val _isRunningMacro = MutableStateFlow(false)
    val isRunningMacro: StateFlow<Boolean> = _isRunningMacro.asStateFlow()

    private val _clipboardResult = MutableStateFlow("")
    val clipboardResult: StateFlow<String> = _clipboardResult.asStateFlow()

    private val _isProcessingClipboard = MutableStateFlow(false)
    val isProcessingClipboard: StateFlow<Boolean> = _isProcessingClipboard.asStateFlow()

    private val _currentLocation = MutableStateFlow<LocationSnapshot?>(null)
    val currentLocation: StateFlow<LocationSnapshot?> = _currentLocation.asStateFlow()

    private val _routineStatusBanner = MutableStateFlow<String?>(null)
    val routineStatusBanner: StateFlow<String?> = _routineStatusBanner.asStateFlow()

    // Productivity: Document Q&A & Calendar Conflict state
    private val _loadedDocument = MutableStateFlow<DocumentContentSnapshot?>(null)
    val loadedDocument: StateFlow<DocumentContentSnapshot?> = _loadedDocument.asStateFlow()

    private val _documentAnswer = MutableStateFlow("")
    val documentAnswer: StateFlow<String> = _documentAnswer.asStateFlow()

    private val _isProcessingDocument = MutableStateFlow(false)
    val isProcessingDocument: StateFlow<Boolean> = _isProcessingDocument.asStateFlow()

    private val _isStructuringNote = MutableStateFlow(false)
    val isStructuringNote: StateFlow<Boolean> = _isStructuringNote.asStateFlow()

    private val _calendarConflicts = MutableStateFlow<CalendarConflictResult?>(null)
    val calendarConflicts: StateFlow<CalendarConflictResult?> = _calendarConflicts.asStateFlow()

    // Trading Tools state
    private val _fxResult = MutableStateFlow<FxConversionResult?>(null)
    val fxResult: StateFlow<FxConversionResult?> = _fxResult.asStateFlow()

    private val _isLoadingFx = MutableStateFlow(false)
    val isLoadingFx: StateFlow<Boolean> = _isLoadingFx.asStateFlow()

    private val _isAnalyzingJournal = MutableStateFlow(false)
    val isAnalyzingJournal: StateFlow<Boolean> = _isAnalyzingJournal.asStateFlow()

    // Creator & Dev Workbench state
    private val _creatorOutput = MutableStateFlow("")
    val creatorOutput: StateFlow<String> = _creatorOutput.asStateFlow()

    private val _isGeneratingCreator = MutableStateFlow(false)
    val isGeneratingCreator: StateFlow<Boolean> = _isGeneratingCreator.asStateFlow()

    private val _debugScreenshotUri = MutableStateFlow<Uri?>(null)
    val debugScreenshotUri: StateFlow<Uri?> = _debugScreenshotUri.asStateFlow()

    private val _debugOutput = MutableStateFlow("")
    val debugOutput: StateFlow<String> = _debugOutput.asStateFlow()

    private val _isDebuggingCode = MutableStateFlow(false)
    val isDebuggingCode: StateFlow<Boolean> = _isDebuggingCode.asStateFlow()

    private val _workbenchBanner = MutableStateFlow<String?>(null)
    val workbenchBanner: StateFlow<String?> = _workbenchBanner.asStateFlow()

    init {
        viewModelScope.launch {
            workspaceRepo.ensureDefaultsSeeded()
        }
    }

    fun clearRoutineBanner() { _routineStatusBanner.value = null }
    fun clearWorkbenchBanner() { _workbenchBanner.value = null }

    // --- 14. Smart Routines & Automation ---

    fun createMacro(name: String, triggerPhrase: String, stepsText: String) {
        if (name.isBlank() || stepsText.isBlank()) return
        viewModelScope.launch {
            workspaceRepo.saveMacro(name, triggerPhrase.ifBlank { name }, stepsText)
            _routineStatusBanner.value = "Saved voice macro: $name"
        }
    }

    fun deleteMacro(id: Long) {
        viewModelScope.launch { workspaceRepo.deleteMacro(id) }
    }

    fun runMacro(macro: VoiceMacroEntity, speakBrief: Boolean = true) {
        viewModelScope.launch {
            _isRunningMacro.value = true
            workspaceRepo.markMacroRun(macro)

            val pending = workspaceRepo.getPendingReminders()
            val remindersText = if (pending.isEmpty()) {
                "No pending reminders."
            } else {
                pending.joinToString("\n") { "- ${it.title} [${it.triggerType}: ${it.triggerValue}]" }
            }

            val gConfig = settingsRepo.getGeminiSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val routing = ModelRouter.selectModel(gConfig, prefs, macro.stepsText, hasMediaOrDoc = false, isLiveVoiceTurn = false)

            val prompt = """
Execute this multi-step routine macro for the user cleanly and concisely:
Macro Name: ${macro.name}
Steps:
${macro.stepsText}

Active User Reminders Context:
$remindersText

Provide a crisp step-by-step brief covering each item in ${prefs.chatLanguage.label}.
            """.trimIndent()

            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = routing.modelId,
                systemInstruction = "You are Nehastyle Routine Engine. Produce a structured, encouraging multi-step brief.",
                prompt = prompt
            )

            val output = res.getOrElse {
                "Macro '${macro.name}' local checklist (${it.localizedMessage ?: "Offline"}):\n" +
                    macro.stepsText.lines().mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n") +
                    "\n\nReminders:\n$remindersText"
            }
            _macroOutput.value = output
            _isRunningMacro.value = false

            if (speakBrief && res.isSuccess) {
                val elConfig = settingsRepo.getElevenLabsSnapshot()
                audioPlayer.speak(
                    text = output.take(700),
                    elevenLabsConfig = if (prefs.dataSaverMode) elConfig.copy(apiKey = "") else elConfig,
                    voiceLanguage = prefs.voiceLanguage,
                    allowDeviceFallback = prefs.useDeviceTtsFallback || prefs.dataSaverMode
                )
            }
        }
    }

    fun captureCurrentLocation() {
        val ctx = getApplication<Application>()
        val res = ProductivitySystemHelper.getLastKnownLocation(ctx)
        res.fold(
            onSuccess = { snap ->
                _currentLocation.value = snap
                val nearby = reminders.value.filter { rem ->
                    !rem.isCompleted && rem.latitude != null && rem.longitude != null &&
                        ProductivitySystemHelper.distanceMeters(snap.latitude, snap.longitude, rem.latitude, rem.longitude) <= rem.radiusMeters
                }
                _routineStatusBanner.value = if (nearby.isNotEmpty()) {
                    "Location fix (${snap.provider}): ${nearby.size} nearby reminder(s) triggered!"
                } else {
                    "Location captured (${String.format("%.4f", snap.latitude)}, ${String.format("%.4f", snap.longitude)})"
                }
            },
            onFailure = { err ->
                _routineStatusBanner.value = err.localizedMessage ?: "Location unavailable — using time/activity fallback."
            }
        )
    }

    fun addSmartReminder(title: String, triggerType: String, triggerValue: String, attachCurrentLocation: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val loc = if (attachCurrentLocation && triggerType == "LOCATION") _currentLocation.value else null
            workspaceRepo.addReminder(
                title = title,
                triggerType = triggerType,
                triggerValue = triggerValue.ifBlank { triggerType },
                latitude = loc?.latitude,
                longitude = loc?.longitude
            )
            _routineStatusBanner.value = "Reminder added ($triggerType)"
        }
    }

    fun toggleReminder(reminder: SmartReminderEntity) {
        viewModelScope.launch { workspaceRepo.toggleReminderComplete(reminder) }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { workspaceRepo.deleteReminder(id) }
    }

    fun runClipboardAction(rawInput: String, action: ClipboardActionKind) {
        val clean = rawInput.trim()
        if (clean.isBlank()) {
            _routineStatusBanner.value = "Paste or read clipboard text first."
            return
        }
        viewModelScope.launch {
            if (action == ClipboardActionKind.SAVE_MEMORY) {
                val prefs = settingsRepo.getPreferencesSnapshot()
                if (prefs.privateNoMemoryMode) {
                    _routineStatusBanner.value = "Private No-Memory Mode is active — disable it to save to long-term memory."
                } else {
                    assistantRepo.saveMemory("FACT", clean.take(400), source = "Clipboard")
                    _clipboardResult.value = "Saved to long-term AI Memory."
                }
                return@launch
            }

            _isProcessingClipboard.value = true
            val gConfig = settingsRepo.getGeminiSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val routing = ModelRouter.selectModel(gConfig, prefs, clean, hasMediaOrDoc = false, isLiveVoiceTurn = false)
            val taskInstruction = when (action) {
                ClipboardActionKind.SUMMARIZE -> "Summarize the key takeaways in 3-5 crisp bullet points."
                ClipboardActionKind.TRANSLATE -> "Translate naturally into ${prefs.primaryLanguage.englishLabel} (${prefs.primaryLanguage.nativeLabel})."
                ClipboardActionKind.EXPLAIN -> "Explain clearly in simple terms, including what any links or technical terms mean."
                ClipboardActionKind.SAVE_MEMORY -> ""
            }
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = routing.modelId,
                systemInstruction = "You are Nehastyle Clipboard & Screen Context Assistant. Respond in ${prefs.chatLanguage.label}.",
                prompt = "$taskInstruction\n\nContent:\n$clean"
            )
            _clipboardResult.value = res.getOrElse { it.localizedMessage ?: "Clipboard AI action failed." }
            _isProcessingClipboard.value = false
        }
    }

    // --- 15. Productivity, Notes & Document Q&A ---

    fun structureAndSaveVoiceNote(rawText: String, tags: String) {
        val clean = rawText.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _isStructuringNote.value = true
            val gConfig = settingsRepo.getGeminiSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val routing = ModelRouter.selectModel(gConfig, prefs, clean, hasMediaOrDoc = false, isLiveVoiceTurn = false)

            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = routing.modelId,
                systemInstruction = """
Convert the user's raw voice note into strict JSON with keys:
"title" (max 6 words), "summary" (2-3 sentences), "actions" (array of crisp action item strings).
Return JSON only without markdown fences.
                """.trimIndent(),
                prompt = clean
            )

            var title = clean.take(36)
            var summary = clean
            var actions = ""

            res.onSuccess { rawJson ->
                runCatching {
                    val trimmedJson = rawJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                    val obj = JSONObject(trimmedJson)
                    title = obj.optString("title", title).ifBlank { title }
                    summary = obj.optString("summary", clean).ifBlank { clean }
                    val arr = obj.optJSONArray("actions")
                    if (arr != null) {
                        val items = mutableListOf<String>()
                        for (i in 0 until arr.length()) {
                            val item = arr.optString(i).trim()
                            if (item.isNotBlank()) items.add(item)
                        }
                        actions = items.joinToString("\n")
                    }
                }
            }

            workspaceRepo.saveVoiceNote(title, clean, summary, actions, tags)
            _isStructuringNote.value = false
            _routineStatusBanner.value = "Structured voice note saved!"
        }
    }

    fun deleteVoiceNote(id: Long) {
        viewModelScope.launch { workspaceRepo.deleteVoiceNote(id) }
    }

    fun loadDocumentUri(uri: Uri) {
        viewModelScope.launch {
            _isProcessingDocument.value = true
            _documentAnswer.value = ""
            val res = ProductivitySystemHelper.extractDocumentContext(getApplication(), uri)
            res.fold(
                onSuccess = { _loadedDocument.value = it },
                onFailure = { _documentAnswer.value = it.localizedMessage ?: "Could not load file." }
            )
            _isProcessingDocument.value = false
        }
    }

    fun askDocumentQuestion(question: String) {
        val doc = _loadedDocument.value ?: return
        val q = question.trim().ifBlank { "Summarize the key points, dates, and action items from this document." }
        viewModelScope.launch {
            _isProcessingDocument.value = true
            val gConfig = settingsRepo.getGeminiSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val routing = ModelRouter.selectModel(
                config = gConfig,
                prefs = prefs,
                userText = q,
                hasMediaOrDoc = true,
                isLiveVoiceTurn = false
            )
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = routing.modelId,
                systemInstruction = "You are Nehastyle Document & PDF Analyst. Answer strictly from the provided document content in ${prefs.chatLanguage.label}.",
                prompt = "Document: ${doc.displayName}\n\nExtracted Text/Info:\n${doc.extractedText}\n\nQuestion:\n$q",
                bitmaps = doc.previewBitmaps
            )
            _documentAnswer.value = res.getOrElse { it.localizedMessage ?: "Document Q&A failed." }
            _isProcessingDocument.value = false
        }
    }

    fun checkCalendarConflictsForWindow(title: String, startMillis: Long, endMillis: Long) {
        val res = ProductivitySystemHelper.checkCalendarConflicts(
            context = getApplication(),
            startMillis = startMillis,
            endMillis = endMillis,
            localReminders = reminders.value,
            proposedLabel = title
        )
        _calendarConflicts.value = res
    }

    // --- 16. Trading Journal, FX & Watchlist Notes ---

    fun saveJournalEntry(
        symbol: String,
        setupNotes: String,
        mistakes: String,
        emotionTag: String,
        riskPercent: Double,
        plannedRr: Double,
        runAiSelfReview: Boolean
    ) {
        if (symbol.isBlank() && setupNotes.isBlank()) return
        viewModelScope.launch {
            var reflection = ""
            if (runAiSelfReview) {
                _isAnalyzingJournal.value = true
                val gConfig = settingsRepo.getGeminiSnapshot()
                val prefs = settingsRepo.getPreferencesSnapshot()
                val routing = ModelRouter.selectModel(gConfig, prefs, setupNotes, hasMediaOrDoc = false, isLiveVoiceTurn = false)
                val res = geminiClient.generatePlainAnalysis(
                    apiKey = gConfig.apiKey,
                    modelId = routing.modelId,
                    systemInstruction = "You are a disciplined trading psychology coach. Give brief, objective self-review feedback on process, risk management, and emotional discipline. Never give buy/sell financial advice.",
                    prompt = "Symbol: $symbol\nEmotion: $emotionTag\nRisk%: $riskPercent\nPlanned R:R: $plannedRr\nSetup: $setupNotes\nMistakes: $mistakes"
                )
                reflection = res.getOrElse { "" }
                _isAnalyzingJournal.value = false
            }
            workspaceRepo.saveJournalEntry(
                TradingJournalEntity(
                    symbol = symbol.trim().uppercase().ifBlank { "GENERAL" },
                    setupNotes = setupNotes.trim(),
                    mistakes = mistakes.trim(),
                    emotionTag = emotionTag,
                    riskPercent = riskPercent,
                    plannedRr = plannedRr,
                    aiReflection = reflection
                )
            )
        }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch { workspaceRepo.deleteJournalEntry(id) }
    }

    fun convertCurrency(amount: Double, fromCode: String, toCode: String) {
        val cleanFrom = fromCode.trim().uppercase()
        val cleanTo = toCode.trim().uppercase()
        if (cleanFrom == cleanTo) {
            _fxResult.value = FxConversionResult("$cleanFrom/$cleanTo", 1.0, amount)
            return
        }
        viewModelScope.launch {
            _isLoadingFx.value = true
            val pair = "${cleanFrom}${cleanTo}=X"
            val res = stockClient.fetchQuote(pair)
            res.onSuccess { q ->
                _fxResult.value = FxConversionResult(
                    pairSymbol = "$cleanFrom → $cleanTo",
                    rate = q.currentPrice,
                    convertedAmount = amount * q.currentPrice
                )
            }.onFailure { err ->
                _routineStatusBanner.value = err.localizedMessage ?: "FX rate unavailable for $pair"
            }
            _isLoadingFx.value = false
        }
    }

    fun saveWatchlistNote(symbol: String, note: String, targetPrice: Double?) {
        if (symbol.isBlank()) return
        viewModelScope.launch {
            workspaceRepo.saveWatchlistNote(symbol, note, targetPrice)
        }
    }

    fun deleteWatchlistNote(symbol: String) {
        viewModelScope.launch { workspaceRepo.deleteWatchlistNote(symbol) }
    }

    // --- 17. Creator & Developer Workbench ---

    fun generateCreatorPackage(topic: String, format: String, tone: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _isGeneratingCreator.value = true
            val gConfig = settingsRepo.getGeminiSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val routing = ModelRouter.selectModel(gConfig, prefs, "script $topic", hasMediaOrDoc = false, isLiveVoiceTurn = false)
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = routing.modelId,
                systemInstruction = "You are Nehastyle Creator Studio AI. Write high-retention hooks, crisp titles, full scripts, and social captions with relevant hashtags in ${prefs.chatLanguage.label}.",
                prompt = """
Format: $format
Tone: $tone
Topic: $topic

Output clearly structured sections:
1. 3 Pattern-Interrupt Hooks
2. 3 Click-Worthy Titles
3. Complete Script (Beat-by-Beat)
4. Social Caption & Hashtags
                """.trimIndent()
            )
            _creatorOutput.value = res.getOrElse { it.localizedMessage ?: "Creator generation failed." }
            _isGeneratingCreator.value = false
        }
    }

    fun setDebugScreenshotUri(uri: Uri?) {
        _debugScreenshotUri.value = uri
    }

    fun debugCodeOrScreenshot(codeOrErrorLog: String) {
        val text = codeOrErrorLog.trim()
        val imgUri = _debugScreenshotUri.value
        if (text.isBlank() && imgUri == null) return
        viewModelScope.launch {
            _isDebuggingCode.value = true
            val gConfig = settingsRepo.getGeminiSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()
            val bmp = imgUri?.let { loadBitmap(it) }
            val routing = ModelRouter.selectModel(gConfig, prefs, "debug code $text", hasMediaOrDoc = bmp != null, isLiveVoiceTurn = false)

            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = routing.modelId,
                systemInstruction = "You are Nehastyle Principal Software & Debug Engineer. Diagnose root causes accurately and provide clean, minimal production fixes.",
                prompt = text.ifBlank { "Analyze the attached error screenshot and provide the root cause and fix." },
                bitmap = bmp
            )
            _debugOutput.value = res.getOrElse { it.localizedMessage ?: "Debug analysis failed." }
            _isDebuggingCode.value = false
        }
    }

    fun savePromptTemplate(title: String, category: String, body: String) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            workspaceRepo.saveTemplate(title, category, body)
            _workbenchBanner.value = "Saved template: $title"
        }
    }

    fun deletePromptTemplate(id: Long) {
        viewModelScope.launch { workspaceRepo.deleteTemplate(id) }
    }

    private suspend fun loadBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val resolver = getApplication<Application>().contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > 1280) {
                        val ratio = 1280f / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(resolver, uri)
            }
        } catch (_: Throwable) {
            _workbenchBanner.value = "Selected screenshot could not be loaded (missing or too large)."
            null
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
        voiceRecognizer.stopListening()
    }
}
