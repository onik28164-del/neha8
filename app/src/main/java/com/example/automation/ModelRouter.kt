package com.example.automation

import com.example.data.security.AssistantPreferences
import com.example.data.security.GeminiConfig

enum class ModelRouteTier(val label: String) {
    FAST_REALTIME("Fast Voice / Quick Command"),
    REASONING_VISION("Deep Reasoning / Vision"),
    MANUAL_FIXED("Fixed Configured Model")
}

data class ModelRoutingDecision(
    val modelId: String,
    val tier: ModelRouteTier,
    val reason: String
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
        "play ", "pause", "next", "stop", "hi", "hello", "namaste", "hello",
        "what time", "translate"
    )

    fun selectModel(
        config: GeminiConfig,
        prefs: AssistantPreferences,
        userText: String,
        hasMediaOrDoc: Boolean,
        isLiveVoiceTurn: Boolean
    ): ModelRoutingDecision {
        val defaultModel = config.modelId.trim().ifBlank { "gemini-2.5-flash" }
        if (!prefs.smartModelRoutingEnabled) {
            return ModelRoutingDecision(
                modelId = defaultModel,
                tier = ModelRouteTier.MANUAL_FIXED,
                reason = "Smart Routing disabled — using configured model"
            )
        }

        val fastModel = prefs.fastModelId.trim().ifBlank { "gemini-2.5-flash-lite" }
        val reasoningModel = prefs.reasoningModelId.trim().ifBlank { "gemini-2.5-pro" }
        val lower = userText.trim().lowercase()

        if (hasMediaOrDoc) {
            return ModelRoutingDecision(
                modelId = reasoningModel,
                tier = ModelRouteTier.REASONING_VISION,
                reason = "Multimodal / document Q&A routed to high-accuracy model"
            )
        }

        val needsDeepReasoning = userText.length > 180 ||
            userText.contains("```") ||
            heavyKeywords.any { lower.contains(it) }

        if (needsDeepReasoning && !prefs.dataSaverMode) {
            return ModelRoutingDecision(
                modelId = reasoningModel,
                tier = ModelRouteTier.REASONING_VISION,
                reason = "Complex reasoning / coding task routed to $reasoningModel"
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
                }
            )
        }

        return ModelRoutingDecision(
            modelId = defaultModel,
            tier = ModelRouteTier.REASONING_VISION,
            reason = "Standard query routed to $defaultModel"
        )
    }
}
