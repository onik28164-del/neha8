package com.example.automation

import com.example.data.security.AssistantPreferences
import com.example.data.security.DefaultVoices
import com.example.data.security.GeminiConfig

enum class ModelRouteTier(val label: String) {
    FAST_REALTIME("Fast Voice / Quick Command"),
    REASONING_VISION("Deep Reasoning / Vision"),
    MANUAL_FIXED("Fixed Configured Model")
}

data class ModelRoutingDecision(
    val modelId: String,
    val tier: ModelRouteTier,
    val reason: String,
    val fallbackModels: List<String> = emptyList()
)

object ModelRouter {
    private val heavyKeywords = listOf(
        "analyze", "analysis", "code", "debug", "stacktrace", "exception", "crash",
        "document", "pdf", "architecture", "refactor", "security", "vulnerability",
        "audit", "portfolio", "risk", "valuation", "compare", "strategy", "script",
        "summarize", "explain in detail", "research", "sql", "kotlin", "compose"
    )

    private val quickVoiceKeywords = listOf(
        "open ", "launch ", "call ", "whatsapp", "timer", "alarm", "remind",
        "play ", "pause", "next", "stop", "hi", "hello", "namaste",
        "what time", "translate"
    )

    fun selectModel(
        config: GeminiConfig,
        prefs: AssistantPreferences,
        userText: String,
        hasMediaOrDoc: Boolean,
        isLiveVoiceTurn: Boolean
    ): ModelRoutingDecision {
        val defaultModel = DefaultVoices.normalizeGeminiModelId(
            config.modelId,
            DefaultVoices.DEFAULT_GEMINI_MODEL
        )
        val fastModel = DefaultVoices.normalizeGeminiModelId(
            prefs.fastModelId,
            DefaultVoices.DEFAULT_FAST_GEMINI_MODEL
        )
        val reasoningModel = DefaultVoices.normalizeGeminiModelId(
            prefs.reasoningModelId,
            DefaultVoices.DEFAULT_REASONING_GEMINI_MODEL
        )

        if (!prefs.smartModelRoutingEnabled) {
            return ModelRoutingDecision(
                modelId = defaultModel,
                tier = ModelRouteTier.MANUAL_FIXED,
                reason = "Using configured model $defaultModel",
                fallbackModels = buildFallbackChain(defaultModel, fastModel, reasoningModel)
            )
        }

        val lower = userText.trim().lowercase()

        if (hasMediaOrDoc) {
            return ModelRoutingDecision(
                modelId = reasoningModel,
                tier = ModelRouteTier.REASONING_VISION,
                reason = "Multimodal / document Q&A routed to $reasoningModel",
                fallbackModels = buildFallbackChain(reasoningModel, defaultModel, fastModel)
            )
        }

        val needsDeepReasoning = userText.length > 180 ||
            userText.contains("```") ||
            heavyKeywords.any { lower.contains(it) }

        if (needsDeepReasoning && !prefs.dataSaverMode) {
            return ModelRoutingDecision(
                modelId = reasoningModel,
                tier = ModelRouteTier.REASONING_VISION,
                reason = "Complex reasoning / coding task routed to $reasoningModel",
                fallbackModels = buildFallbackChain(reasoningModel, defaultModel, fastModel)
            )
        }

        if (isLiveVoiceTurn || quickVoiceKeywords.any { lower.contains(it) } || userText.length <= 120) {
            return ModelRoutingDecision(
                modelId = fastModel,
                tier = ModelRouteTier.FAST_REALTIME,
                reason = if (isLiveVoiceTurn) {
                    "Low-latency voice turn routed to $fastModel"
                } else {
                    "Quick command routed to fast model $fastModel"
                },
                fallbackModels = buildFallbackChain(fastModel, defaultModel, reasoningModel)
            )
        }

        return ModelRoutingDecision(
            modelId = defaultModel,
            tier = ModelRouteTier.REASONING_VISION,
            reason = "Standard query routed to $defaultModel",
            fallbackModels = buildFallbackChain(defaultModel, fastModel, reasoningModel)
        )
    }

    fun buildFallbackChain(vararg preferred: String): List<String> {
        val candidates = listOf(
            *preferred,
            DefaultVoices.DEFAULT_GEMINI_MODEL,
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-2.5-pro"
        )
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        candidates.forEach { raw ->
            val norm = DefaultVoices.normalizeGeminiModelId(raw, DefaultVoices.DEFAULT_GEMINI_MODEL)
            val key = norm.removePrefix("models/").lowercase()
            if (key.isNotBlank() && seen.add(key)) {
                result.add(norm)
            }
        }
        return result.drop(1)
    }
}

