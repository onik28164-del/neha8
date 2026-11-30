package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.ModelRouter
import com.example.automation.TruthVerificationHelper
import com.example.automation.VerificationCategory
import com.example.automation.VerificationVerdict
import com.example.data.local.AppDatabase
import com.example.data.local.VerificationCheckEntity
import com.example.data.local.WorkspaceRepository
import com.example.data.remote.GeminiApiClient
import com.example.data.security.ApiSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VerificationReportUi(
    val inputContent: String,
    val category: String,
    val verdict: VerificationVerdict,
    val confidenceLabel: String,
    val detectedType: String,
    val redFlags: List<String>,
    val positiveSignals: List<String>,
    val reasoning: String,
    val nextStep: String,
    val disclaimer: String,
    val usedAiVerification: Boolean,
    val modelLabel: String
)

class VerificationViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val workspaceRepo = WorkspaceRepository(
        macroDao = db.voiceMacroDao(),
        reminderDao = db.smartReminderDao(),
        voiceNoteDao = db.voiceNoteDao(),
        journalDao = db.tradingJournalDao(),
        watchlistDao = db.watchlistNoteDao(),
        templateDao = db.promptTemplateDao(),
        verificationDao = db.verificationCheckDao()
    )
    private val settingsRepo = ApiSettingsRepository(application)
    private val geminiClient = GeminiApiClient()

    val savedChecks: StateFlow<List<VerificationCheckEntity>> = workspaceRepo.verificationChecksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _selectedCategory = MutableStateFlow(VerificationCategory.AUTO)
    val selectedCategory: StateFlow<VerificationCategory> = _selectedCategory.asStateFlow()

    private val _checkLiveUrlReachability = MutableStateFlow(true)
    val checkLiveUrlReachability: StateFlow<Boolean> = _checkLiveUrlReachability.asStateFlow()

    private val _isVerifying = MutableStateFlow(false)
    val isVerifying: StateFlow<Boolean> = _isVerifying.asStateFlow()

    private val _activeReport = MutableStateFlow<VerificationReportUi?>(null)
    val activeReport: StateFlow<VerificationReportUi?> = _activeReport.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun updateInputText(value: String) {
        _inputText.value = value
    }

    fun selectCategory(category: VerificationCategory) {
        _selectedCategory.value = category
    }

    fun setCheckLiveUrlReachability(enabled: Boolean) {
        _checkLiveUrlReachability.value = enabled
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun loadSample(sampleText: String, category: VerificationCategory) {
        _inputText.value = sampleText
        _selectedCategory.value = category
        _errorMessage.value = null
    }

    fun runVerification() {
        val raw = _inputText.value.trim()
        if (raw.isBlank()) {
            _errorMessage.value = "Enter a claim, link, message, offer, or key/source to check."
            return
        }

        viewModelScope.launch {
            _isVerifying.value = true
            _errorMessage.value = null

            val category = _selectedCategory.value
            val probeSummary = if (_checkLiveUrlReachability.value) {
                TruthVerificationHelper.probePrimaryUrlIfPresent(raw)
            } else {
                null
            }
            val local = TruthVerificationHelper.analyzeLocalSignals(raw, category, probeSummary)

            val gConfig = settingsRepo.getGeminiSnapshot()
            val prefs = settingsRepo.getPreferencesSnapshot()

            val routing = ModelRouter.selectModel(
                config = gConfig,
                prefs = prefs,
                userText = raw,
                hasMediaOrDoc = false,
                isLiveVoiceTurn = false
            )
            val aiRes = geminiClient.verifyClaimOrSource(
                apiKey = gConfig.apiKey,
                modelId = routing.modelId,
                inputContent = raw,
                categoryLabel = local.inferredCategory.label,
                localSignalSummary = local.summaryText,
                replyLanguageHint = prefs.chatLanguage.label,
                fallbackModels = routing.fallbackModels
            )
            val report: VerificationReportUi = aiRes.fold(
                onSuccess = { ai ->
                    val mergedRedFlags = (local.redFlags + ai.redFlags).distinct()
                    val mergedPositives = (local.positiveSignals + ai.positiveSignals).distinct()
                    VerificationReportUi(
                        inputContent = raw,
                        category = local.inferredCategory.label,
                        verdict = VerificationVerdict.fromCode(ai.verdict),
                        confidenceLabel = ai.confidenceLabel.ifBlank { "Medium" },
                        detectedType = ai.detectedType.ifBlank { local.inferredCategory.label },
                        redFlags = mergedRedFlags,
                        positiveSignals = mergedPositives,
                        reasoning = ai.reasoning.ifBlank {
                            "Reviewed local structural patterns and AI authenticity signals."
                        },
                        nextStep = ai.nextStep.ifBlank {
                            "Cross-check directly with an official source before acting."
                        },
                        disclaimer = TruthVerificationHelper.VERIFICATION_DISCLAIMER,
                        usedAiVerification = true,
                        modelLabel = ai.usedModelId.ifBlank { routing.modelId }
                    )
                },
                onFailure = { err ->
                    _errorMessage.value =
                        "AI deep verification could not complete (${err.localizedMessage ?: "error"}). Showing local signal check."
                    buildLocalOnlyReport(raw, local)
                }
            )

            _activeReport.value = report
            workspaceRepo.saveVerificationCheck(
                VerificationCheckEntity(
                    inputContent = report.inputContent,
                    category = report.category,
                    verdict = report.verdict.code,
                    confidenceLabel = report.confidenceLabel,
                    detectedType = report.detectedType,
                    redFlagsText = report.redFlags.joinToString("\n"),
                    positiveSignalsText = report.positiveSignals.joinToString("\n"),
                    reasoning = report.reasoning,
                    nextStep = report.nextStep,
                    disclaimer = report.disclaimer
                )
            )
            _isVerifying.value = false
        }
    }

    private fun buildLocalOnlyReport(
        raw: String,
        local: com.example.automation.LocalSignalInspection
    ): VerificationReportUi {
        val verdict = when {
            local.redFlags.size >= 2 ||
                local.redFlags.any {
                    it.contains("scam", ignoreCase = true) ||
                        it.contains("phishing", ignoreCase = true) ||
                        it.contains("placeholder", ignoreCase = true)
                } -> VerificationVerdict.LIKELY_FAKE
            else -> VerificationVerdict.UNVERIFIED
        }
        val confidence = if (verdict == VerificationVerdict.LIKELY_FAKE) "Medium" else "Low"
        val reasoning = buildString {
            append("Local heuristic scan inspected syntax, domain structure, and risk phrases for this ")
            append(local.inferredCategory.label.lowercase())
            append(". ")
            if (local.redFlags.isNotEmpty()) {
                append("It spotted ${local.redFlags.size} warning signal(s). ")
            } else {
                append("No obvious local red flags were detected, but external truth verification requires AI or official lookup.")
            }
        }
        return VerificationReportUi(
            inputContent = raw,
            category = local.inferredCategory.label,
            verdict = verdict,
            confidenceLabel = confidence,
            detectedType = "${local.inferredCategory.label} (Local Scan)",
            redFlags = local.redFlags,
            positiveSignals = local.positiveSignals,
            reasoning = reasoning,
            nextStep = "Add a Gemini API key in Settings for AI reasoning, and confirm via an official website or trusted contact.",
            disclaimer = TruthVerificationHelper.VERIFICATION_DISCLAIMER,
            usedAiVerification = false,
            modelLabel = "Local Heuristic Engine"
        )
    }

    fun selectHistoryItem(entity: VerificationCheckEntity) {
        _inputText.value = entity.inputContent
        _activeReport.value = VerificationReportUi(
            inputContent = entity.inputContent,
            category = entity.category,
            verdict = VerificationVerdict.fromCode(entity.verdict),
            confidenceLabel = entity.confidenceLabel,
            detectedType = entity.detectedType,
            redFlags = entity.redFlagsText.lines().filter { it.isNotBlank() },
            positiveSignals = entity.positiveSignalsText.lines().filter { it.isNotBlank() },
            reasoning = entity.reasoning,
            nextStep = entity.nextStep,
            disclaimer = entity.disclaimer,
            usedAiVerification = !entity.detectedType.contains("Local Scan"),
            modelLabel = "Saved Check"
        )
        _errorMessage.value = null
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            workspaceRepo.deleteVerificationCheck(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            workspaceRepo.clearVerificationChecks()
            _statusBanner.value = "Verification history cleared"
        }
    }
}
