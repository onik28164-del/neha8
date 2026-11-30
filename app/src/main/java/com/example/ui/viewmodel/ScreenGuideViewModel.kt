package com.example.ui.viewmodel

import android.accessibilityservice.AccessibilityService
import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.AutomationLogEntry
import com.example.automation.DeviceAutomationHelper
import com.example.automation.ReplayableUiAction
import com.example.automation.ScreenAutomationController
import com.example.automation.ScreenContextSnapshot
import com.example.automation.ScrollDirection
import com.example.automation.VoiceCommandRouter
import com.example.data.local.AppDatabase
import com.example.data.local.VoiceMacroEntity
import com.example.data.local.WorkspaceRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.security.ApiSettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class ScreenGuideViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepo = ApiSettingsRepository(application)
    private val geminiClient = GeminiApiClient()
    private val db = AppDatabase.getInstance(application)
    private val workspaceRepo = WorkspaceRepository(
        db.voiceMacroDao(),
        db.smartReminderDao(),
        db.voiceNoteDao(),
        db.tradingJournalDao(),
        db.watchlistNoteDao(),
        db.promptTemplateDao()
    )

    val isServiceConnected: StateFlow<Boolean> = ScreenAutomationController.isServiceConnected
    val isAutomationEnabled: StateFlow<Boolean> = ScreenAutomationController.isAutomationEnabled
    val screenCaptureConsent: StateFlow<Boolean> = ScreenAutomationController.screenCaptureConsent
    val pointerOverlayEnabled: StateFlow<Boolean> = ScreenAutomationController.pointerOverlayEnabled
    val emergencyStopped: StateFlow<Boolean> = ScreenAutomationController.emergencyStopped
    val latestSnapshot: StateFlow<ScreenContextSnapshot> = ScreenAutomationController.latestSnapshot
    val latestScreenshotBitmap: StateFlow<Bitmap?> = ScreenAutomationController.latestScreenshotBitmap
    val liveStepStatus: StateFlow<String?> = ScreenAutomationController.liveStepStatus
    val actionLogs: StateFlow<List<AutomationLogEntry>> = ScreenAutomationController.actionLogs

    val macros: StateFlow<List<VoiceMacroEntity>> = workspaceRepo.macrosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _systemSettingEnabled = MutableStateFlow(
        ScreenAutomationController.isAccessibilityEnabledInSystem(application)
    )
    val systemSettingEnabled: StateFlow<Boolean> = _systemSettingEnabled.asStateFlow()

    private val _aiGuidance = MutableStateFlow("")
    val aiGuidance: StateFlow<String> = _aiGuidance.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { workspaceRepo.ensureDefaultsSeeded() }
        }
    }

    fun refreshSystemPermissionState() {
        _systemSettingEnabled.value = ScreenAutomationController.isAccessibilityEnabledInSystem(getApplication())
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun openAccessibilitySettings() {
        val res = ScreenAutomationController.openAccessibilitySettings(getApplication())
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Unable to open Accessibility Settings." }
    }

    fun setAutomationEnabled(enabled: Boolean) {
        val res = ScreenAutomationController.setAutomationEnabled(enabled)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Toggle failed." }
    }

    fun setScreenCaptureConsent(granted: Boolean) {
        ScreenAutomationController.setScreenCaptureConsent(granted)
        _statusBanner.value = if (granted) {
            "Screen Capture consent granted for visual analysis."
        } else {
            "Screen Capture consent revoked."
        }
    }

    fun setPointerOverlayEnabled(enabled: Boolean) {
        ScreenAutomationController.setPointerOverlayEnabled(enabled)
        _statusBanner.value = if (enabled) {
            "On-screen pointer highlighter enabled."
        } else {
            "On-screen pointer highlighter hidden."
        }
    }

    fun triggerEmergencyStop() {
        ScreenAutomationController.emergencyStop()
        _statusBanner.value = "STOP ALL ACTIONS activated. All automated UI, pointer, and keyboard tasks halted."
    }

    fun refreshSnapshot() {
        val res = ScreenAutomationController.refreshSnapshot()
        _statusBanner.value = res.fold(
            onSuccess = { "Captured ${it.elements.size} UI elements from ${it.packageName}." },
            onFailure = { it.localizedMessage ?: "Unable to capture active screen." }
        )
    }

    fun captureVisualScreen() {
        ScreenAutomationController.captureVisualScreenIfPermitted { res ->
            _statusBanner.value = res.fold(
                onSuccess = { bmp -> "Visual screen captured (${bmp.width}x${bmp.height})." },
                onFailure = { it.localizedMessage ?: "Visual screen capture failed." }
            )
        }
    }

    fun tapByLabel(label: String) {
        val res = ScreenAutomationController.tapElementByText(label)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Tap failed." }
    }

    fun tapCoordinates(x: Float, y: Float) {
        val res = ScreenAutomationController.tapAt(x, y)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Coordinate tap failed." }
    }

    fun scrollDirection(direction: ScrollDirection) {
        val res = ScreenAutomationController.scrollDirection(direction)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Scroll failed." }
    }

    fun swipeDirection(direction: ScrollDirection) {
        val res = ScreenAutomationController.swipeDirection(direction)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Swipe failed." }
    }

    fun inputText(text: String) {
        val res = ScreenAutomationController.inputText(text)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Text input failed." }
    }

    fun pasteFromClipboard() {
        val res = ScreenAutomationController.pasteFromClipboard(getApplication())
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Clipboard paste failed." }
    }

    fun submitKeyboardEnter() {
        val res = ScreenAutomationController.submitImeEnter()
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Keyboard submit failed." }
    }

    fun navigateBack() {
        val res = ScreenAutomationController.performGlobalNavigation(
            AccessibilityService.GLOBAL_ACTION_BACK,
            "Back"
        )
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Back navigation failed." }
    }

    fun navigateHome() {
        val res = ScreenAutomationController.performGlobalNavigation(
            AccessibilityService.GLOBAL_ACTION_HOME,
            "Home"
        )
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Home navigation failed." }
    }

    fun navigateRecents() {
        val res = ScreenAutomationController.performGlobalNavigation(
            AccessibilityService.GLOBAL_ACTION_RECENTS,
            "Recents / Switch App"
        )
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Recents navigation failed." }
    }

    fun openOrSwitchApp(appTarget: String) {
        val res = DeviceAutomationHelper.openApp(getApplication(), appTarget)
        res.onSuccess { msg ->
            ScreenAutomationController.setLiveStepStatus(msg)
            ScreenAutomationController.recordExternalActionLog(
                action = "Open App",
                detail = msg,
                success = true,
                replayAction = ReplayableUiAction.OpenApp(appTarget)
            )
            _statusBanner.value = msg
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "Unable to open $appTarget"
            ScreenAutomationController.recordExternalActionLog(
                action = "Open App Failed",
                detail = msg,
                success = false,
                replayAction = ReplayableUiAction.OpenApp(appTarget)
            )
            _statusBanner.value = msg
        }
    }

    fun runGuidedWorkflow(appTarget: String, optionalTapLabel: String, scrollAfterOpen: Boolean) {
        viewModelScope.launch {
            if (appTarget.isNotBlank()) {
                openOrSwitchApp(appTarget)
                delay(1100)
                if (ScreenAutomationController.emergencyStopped.value || !ScreenAutomationController.isAutomationEnabled.value) {
                    _statusBanner.value = "Workflow stopped after launching $appTarget."
                    return@launch
                }
                ScreenAutomationController.refreshSnapshot()
            }
            if (optionalTapLabel.isNotBlank()) {
                val tapRes = ScreenAutomationController.tapElementByText(optionalTapLabel)
                _statusBanner.value = tapRes.getOrElse { it.localizedMessage ?: "Guided tap failed." }
                delay(500)
            }
            if (scrollAfterOpen && !ScreenAutomationController.emergencyStopped.value) {
                val scrollRes = ScreenAutomationController.scrollDirection(ScrollDirection.DOWN)
                _statusBanner.value = scrollRes.getOrElse { it.localizedMessage ?: "Guided scroll failed." }
            }
        }
    }

    fun saveNewMacro(name: String, triggerPhrase: String, stepsText: String) {
        val cleanName = name.trim()
        val cleanSteps = stepsText.trim()
        if (cleanName.isBlank() || cleanSteps.isBlank()) {
            _statusBanner.value = "Enter both a macro name and at least one step."
            return
        }
        viewModelScope.launch {
            workspaceRepo.saveMacro(
                name = cleanName,
                triggerPhrase = triggerPhrase.trim().ifBlank { cleanName.lowercase() },
                stepsText = cleanSteps
            )
            _statusBanner.value = "Saved quick macro \"$cleanName\"."
        }
    }

    fun runSavedMacro(macro: VoiceMacroEntity) {
        viewModelScope.launch {
            workspaceRepo.markMacroRun(macro)
            val res = VoiceCommandRouter.runMacroSteps(
                context = getApplication(),
                macroName = macro.name,
                stepsText = macro.stepsText,
                onStepStatus = { status -> _statusBanner.value = status }
            )
            _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Macro execution failed." }
        }
    }

    fun deleteMacro(id: Long) {
        viewModelScope.launch {
            workspaceRepo.deleteMacro(id)
            _statusBanner.value = "Macro deleted."
        }
    }

    fun replayLogEntry(entry: AutomationLogEntry) {
        val res = ScreenAutomationController.replayLogEntry(getApplication(), entry)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Replay failed." }
    }

    fun clearLogs() {
        ScreenAutomationController.clearLogs()
        _statusBanner.value = "Cleared action & event log."
    }

    fun askAiAboutScreen(userQuestion: String) {
        runScreenContextHelper(
            modeLabel = "Custom Screen Query",
            promptInstruction = userQuestion.ifBlank {
                "Summarize what is currently on my screen and suggest helpful next actions."
            }
        )
    }

    fun runScreenContextHelper(modeLabel: String, promptInstruction: String) {
        viewModelScope.launch {
            _isAnalyzing.value = true
            ScreenAutomationController.setLiveStepStatus("Running $modeLabel on active screen...")
            ScreenAutomationController.refreshSnapshot()
            val capturedBitmap = captureBitmapIfReady()
            val screenContext = ScreenAutomationController.buildPromptContext()
            val gConfig = settingsRepo.getGeminiSnapshot()
            val prompt = buildString {
                appendLine("Screen Context:")
                appendLine(screenContext)
                appendLine()
                append("Request ($modeLabel): ")
                append(promptInstruction)
            }
            val res = geminiClient.generatePlainAnalysis(
                apiKey = gConfig.apiKey,
                modelId = gConfig.modelId,
                systemInstruction = "You are Nehastyle Live Screen Context Helper. Provide clear, concise, actionable guidance in English based on the visible Android screen elements and optional screenshot.",
                prompt = prompt,
                bitmap = capturedBitmap
            )
            res.onSuccess { out ->
                _aiGuidance.value = out
                ScreenAutomationController.setLiveStepStatus("$modeLabel complete")
                ScreenAutomationController.recordExternalActionLog("Screen Context ($modeLabel)", "Generated guidance from active screen.", success = true)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Screen analysis failed."
                _aiGuidance.value = msg
                ScreenAutomationController.setLiveStepStatus(msg)
                ScreenAutomationController.recordExternalActionLog("Screen Context Failed", msg, success = false)
            }
            _isAnalyzing.value = false
        }
    }

    private suspend fun captureBitmapIfReady(): Bitmap? {
        if (!ScreenAutomationController.screenCaptureConsent.value ||
            !ScreenAutomationController.isAutomationEnabled.value ||
            ScreenAutomationController.emergencyStopped.value
        ) {
            return null
        }
        return suspendCancellableCoroutine { cont ->
            ScreenAutomationController.captureVisualScreenIfPermitted { result ->
                if (cont.isActive) {
                    cont.resume(result.getOrNull())
                }
            }
        }
    }
}
