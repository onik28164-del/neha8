package com.example.data.remote

import android.graphics.Bitmap
import android.util.Base64
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.data.remote.firebase.FirebaseAiService
import com.example.data.security.AssistantPreferences
import com.example.data.security.DefaultVoices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

data class AssistantAiResponse(
    val chatReply: String,
    val speechReply: String,
    val detectedLanguage: String? = null,
    val intent: String = "NONE", // NONE, OPEN_APP, WHATSAPP_MESSAGE, PHONE_CALL, YOUTUBE_MUSIC, STOCK_LOOKUP, UI_ACTION
    val targetApp: String? = null,
    val contactQuery: String? = null,
    val messageBody: String? = null,
    val musicAction: String? = null, // PLAY, SEARCH, PAUSE, RESUME, NEXT, STOP
    val musicQuery: String? = null,
    val stockSymbol: String? = null,
    val uiAction: String? = null,
    val uiTarget: String? = null,
    val uiTextInput: String? = null,
    val memoryCategory: String? = null,
    val memoryContent: String? = null,
    val usedModelId: String = ""
)

data class AiVerificationReport(
    val verdict: String, // REAL | LIKELY_FAKE | UNVERIFIED
    val confidenceLabel: String, // High | Medium | Low
    val detectedType: String,
    val redFlags: List<String>,
    val positiveSignals: List<String>,
    val reasoning: String,
    val nextStep: String,
    val usedModelId: String = ""
)

class GeminiApiClient {
    private val client = NetworkResilience.sharedClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun apiPathModelId(modelId: String): String {
        return DefaultVoices.normalizeGeminiModelId(modelId, DefaultVoices.DEFAULT_GEMINI_MODEL)
            .removePrefix("models/")
            .trim()
            .ifBlank { DefaultVoices.DEFAULT_GEMINI_MODEL.removePrefix("models/") }
    }

    private fun buildCandidateModels(primaryModelId: String, extraFallbacks: List<String>): List<String> {
        val rawList = buildList {
            add(primaryModelId)
            addAll(extraFallbacks)
            add(DefaultVoices.DEFAULT_GEMINI_MODEL)
            add("gemini-2.5-flash")
            add("gemini-2.0-flash")
            add("gemini-2.5-pro")
        }
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<String>()
        rawList.forEach { raw ->
            val pathId = apiPathModelId(raw)
            if (seen.add(pathId.lowercase())) {
                result.add(pathId)
            }
        }
        return result
    }

    private fun shouldTryFallback(httpCode: Int, rawErrorBody: String): Boolean {
        if (httpCode == 401 || httpCode == 403) return false
        if (httpCode == 404 || httpCode == 429 || httpCode >= 500) return true
        if (httpCode == 400) {
            val lower = rawErrorBody.lowercase()
            return lower.contains("model") ||
                lower.contains("not found") ||
                lower.contains("deprecated") ||
                lower.contains("supported")
        }
        return false
    }

    suspend fun testConnection(apiKey: String, modelId: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val pathModel = apiPathModelId(modelId)
        if (cleanKey.isBlank()) {
            val probe = FirebaseAiService.generateText(
                prompt = "Reply with only: OK",
                modelName = pathModel
            )
            return@withContext probe.fold(
                onSuccess = { Result.success("Connected via Built-In Firebase AI ($pathModel)") },
                onFailure = { err ->
                    Result.failure(IllegalStateException(err.localizedMessage ?: "Built-in Firebase AI unavailable."))
                }
            )
        }
        try {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$pathModel")
                .addHeader("x-goog-api-key", cleanKey)
                .get()
                .build()
            NetworkResilience.executeGetWithRetry(client, request).use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val json = JSONObject(body)
                    val displayName = json.optString("displayName", pathModel)
                    Result.success("Connected ($displayName)")
                } else {
                    val msg = parseErrorMessage(body, response.code, pathModel)
                    Result.failure(IllegalStateException(msg))
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "Gemini")))
        }
    }

    suspend fun generateAssistantTurn(
        apiKey: String,
        modelId: String,
        userText: String,
        bitmap: Bitmap?,
        preferences: AssistantPreferences,
        memories: List<MemoryEntity>,
        recentHistory: List<ChatMessageEntity>,
        fallbackModels: List<String> = emptyList()
    ): Result<AssistantAiResponse> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val candidateModels = buildCandidateModels(modelId, fallbackModels)
        if (cleanKey.isBlank()) {
            val systemPrompt = buildSystemInstruction(preferences, memories)
            val historyPairs = recentHistory.takeLast(10).map { msg ->
                (if (msg.role == "user") "user" else "model") to msg.chatText
            }
            val effectivePrompt = if (userText.isBlank() && bitmap != null) {
                "Analyze this image in detail: identify objects, describe the scene, and extract any readable text."
            } else {
                userText
            }
            var lastErr: Throwable? = null
            for (candidate in candidateModels.take(2)) {
                val res = FirebaseAiService.generateStructuredAssistantJson(
                    systemInstruction = systemPrompt,
                    historyPairs = historyPairs,
                    userPrompt = effectivePrompt,
                    bitmap = bitmap,
                    modelName = candidate
                )
                if (res.isSuccess) {
                    val parsed = runCatching { JSONObject(res.getOrThrow()) }.getOrNull()
                    if (parsed != null) {
                        return@withContext Result.success(
                            AssistantAiResponse(
                                chatReply = parsed.optString("chat_reply", ""),
                                speechReply = parsed.optString("speech_reply", parsed.optString("chat_reply", "")),
                                detectedLanguage = parsed.optNullableString("detected_language"),
                                intent = parsed.optString("intent", "NONE"),
                                targetApp = parsed.optNullableString("target_app"),
                                contactQuery = parsed.optNullableString("contact_query"),
                                messageBody = parsed.optNullableString("message_body"),
                                musicAction = parsed.optNullableString("music_action"),
                                musicQuery = parsed.optNullableString("music_query"),
                                stockSymbol = parsed.optNullableString("stock_symbol"),
                                uiAction = parsed.optNullableString("ui_action"),
                                uiTarget = parsed.optNullableString("ui_target"),
                                uiTextInput = parsed.optNullableString("ui_text_input"),
                                memoryCategory = parsed.optNullableString("memory_category"),
                                memoryContent = parsed.optNullableString("memory_content"),
                                usedModelId = "firebase-ai/$candidate"
                            )
                        )
                    }
                } else {
                    lastErr = res.exceptionOrNull()
                }
            }
            return@withContext Result.failure(
                IllegalStateException(
                    lastErr?.localizedMessage
                        ?: "Built-in AI could not respond right now. Check connection or try again."
                )
            )
        }

        try {
            val systemPrompt = buildSystemInstruction(preferences, memories)
            val contents = JSONArray()

            recentHistory.takeLast(12).forEach { msg ->
                val role = if (msg.role == "user") "user" else "model"
                val parts = JSONArray().apply {
                    put(JSONObject().put("text", msg.chatText))
                }
                contents.put(JSONObject().put("role", role).put("parts", parts))
            }

            val currentParts = JSONArray()
            if (bitmap != null) {
                val base64Image = encodeBitmapToBase64(bitmap)
                currentParts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", base64Image)
                    )
                )
            }
            val effectivePrompt = if (userText.isBlank() && bitmap != null) {
                "Analyze this image in detail: identify objects, describe the scene, and extract any readable text."
            } else {
                userText
            }
            currentParts.put(JSONObject().put("text", effectivePrompt))
            contents.put(JSONObject().put("role", "user").put("parts", currentParts))

            val responseSchema = JSONObject().apply {
                put("type", "OBJECT")
                put(
                    "properties",
                    JSONObject().apply {
                        put("chat_reply", JSONObject().put("type", "STRING").put("description", "Text reply for the chat UI."))
                        put("speech_reply", JSONObject().put("type", "STRING").put("description", "Natural, expressive spoken reply in the user's detected or configured voice language."))
                        put("detected_language", JSONObject().put("type", "STRING").put("nullable", true).put("description", "English name of the detected user language, e.g. English, Bengali, Hindi, Malay, Arabic, Spanish, French, Japanese."))
                        put(
                            "intent",
                            JSONObject()
                                .put("type", "STRING")
                                .put("enum", JSONArray(listOf("NONE", "OPEN_APP", "WHATSAPP_MESSAGE", "PHONE_CALL", "YOUTUBE_MUSIC", "STOCK_LOOKUP", "UI_ACTION")))
                        )
                        put("target_app", JSONObject().put("type", "STRING").put("nullable", true))
                        put("contact_query", JSONObject().put("type", "STRING").put("nullable", true))
                        put("message_body", JSONObject().put("type", "STRING").put("nullable", true))
                        put(
                            "music_action",
                            JSONObject()
                                .put("type", "STRING")
                                .put("nullable", true)
                                .put("enum", JSONArray(listOf("PLAY", "SEARCH", "PAUSE", "RESUME", "NEXT", "STOP")))
                        )
                        put("music_query", JSONObject().put("type", "STRING").put("nullable", true))
                        put("stock_symbol", JSONObject().put("type", "STRING").put("nullable", true))
                        put(
                            "ui_action",
                            JSONObject()
                                .put("type", "STRING")
                                .put("nullable", true)
                                .put(
                                    "enum",
                                    JSONArray(
                                        listOf(
                                            "TAP", "SCROLL_DOWN", "SCROLL_UP", "SCROLL_LEFT", "SCROLL_RIGHT",
                                            "SWIPE_LEFT", "SWIPE_RIGHT", "SWIPE_UP", "SWIPE_DOWN",
                                            "TYPE_TEXT", "PASTE_TEXT", "SUBMIT_ENTER",
                                            "NAV_BACK", "NAV_HOME", "NAV_RECENTS",
                                            "OPEN_APP", "CLOSE_APP", "SWITCH_APP", "INSPECT_SCREEN"
                                        )
                                    )
                                )
                        )
                        put("ui_target", JSONObject().put("type", "STRING").put("nullable", true))
                        put("ui_text_input", JSONObject().put("type", "STRING").put("nullable", true))
                        put(
                            "memory_category",
                            JSONObject()
                                .put("type", "STRING")
                                .put("nullable", true)
                                .put("enum", JSONArray(listOf("PREFERENCE", "FACT", "PERSON", "GOAL")))
                        )
                        put("memory_content", JSONObject().put("type", "STRING").put("nullable", true))
                    }
                )
                put("required", JSONArray(listOf("chat_reply", "speech_reply", "intent")))
            }

            val payload = JSONObject().apply {
                put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
                )
                put("contents", contents)
                put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.7)
                        .put("responseMimeType", "application/json")
                        .put("responseSchema", responseSchema)
                )
            }

            var lastFailureMessage = "Unable to reach Gemini."
            for ((idx, pathModel) in candidateModels.withIndex()) {
                val request = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/$pathModel:generateContent")
                    .addHeader("x-goog-api-key", cleanKey)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        lastFailureMessage = parseErrorMessage(body, response.code, pathModel)
                        if (shouldTryFallback(response.code, body) && idx < candidateModels.lastIndex) {
                            return@use
                        }
                        return@withContext Result.failure(IllegalStateException(lastFailureMessage))
                    }
                    val root = JSONObject(body)
                    val candidates = root.optJSONArray("candidates")
                        ?: run {
                            lastFailureMessage = "Gemini ($pathModel) returned no candidates."
                            if (idx < candidateModels.lastIndex) return@use
                            return@withContext Result.failure(IllegalStateException(lastFailureMessage))
                        }
                    if (candidates.length() == 0) {
                        lastFailureMessage = "Gemini ($pathModel) returned an empty response."
                        if (idx < candidateModels.lastIndex) return@use
                        return@withContext Result.failure(IllegalStateException(lastFailureMessage))
                    }
                    val text = candidates.getJSONObject(0)
                        .optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text", "")
                        .orEmpty()
                    if (text.isBlank()) {
                        lastFailureMessage = "Gemini ($pathModel) returned empty text."
                        if (idx < candidateModels.lastIndex) return@use
                        return@withContext Result.failure(IllegalStateException(lastFailureMessage))
                    }

                    val parsed = JSONObject(text)
                    return@withContext Result.success(
                        AssistantAiResponse(
                            chatReply = parsed.optString("chat_reply", ""),
                            speechReply = parsed.optString("speech_reply", parsed.optString("chat_reply", "")),
                            detectedLanguage = parsed.optNullableString("detected_language"),
                            intent = parsed.optString("intent", "NONE"),
                            targetApp = parsed.optNullableString("target_app"),
                            contactQuery = parsed.optNullableString("contact_query"),
                            messageBody = parsed.optNullableString("message_body"),
                            musicAction = parsed.optNullableString("music_action"),
                            musicQuery = parsed.optNullableString("music_query"),
                            stockSymbol = parsed.optNullableString("stock_symbol"),
                            uiAction = parsed.optNullableString("ui_action"),
                            uiTarget = parsed.optNullableString("ui_target"),
                            uiTextInput = parsed.optNullableString("ui_text_input"),
                            memoryCategory = parsed.optNullableString("memory_category"),
                            memoryContent = parsed.optNullableString("memory_content"),
                            usedModelId = pathModel
                        )
                    )
                }
            }
            Result.failure(IllegalStateException(lastFailureMessage))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "Gemini")))
        }
    }

    fun streamPlainResponse(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        prompt: String,
        bitmap: Bitmap? = null
    ): Flow<String> {
        val cleanKey = apiKey.trim()
        val resolvedModel = apiPathModelId(modelId)
        return if (cleanKey.isBlank()) {
            FirebaseAiService.streamTextResponse(
                prompt = prompt,
                systemInstruction = "Core identity: You are Nehastyle AI, created by Onik.\n$systemInstruction",
                modelName = resolvedModel,
                image = bitmap
            )
        } else {
            flow {
                val res = generatePlainAnalysis(
                    apiKey = cleanKey,
                    modelId = modelId,
                    systemInstruction = systemInstruction,
                    prompt = prompt,
                    bitmap = bitmap
                )
                val full = res.getOrThrow()
                val words = full.split(" ")
                val chunkBuilder = StringBuilder()
                words.forEachIndexed { idx, w ->
                    chunkBuilder.append(w)
                    if (idx < words.lastIndex) chunkBuilder.append(' ')
                    if (idx % 4 == 3 || idx == words.lastIndex) {
                        emit(chunkBuilder.toString())
                        chunkBuilder.setLength(0)
                    }
                }
            }
        }
    }

    suspend fun generatePlainAnalysis(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        prompt: String,
        bitmap: Bitmap? = null,
        bitmaps: List<Bitmap> = emptyList(),
        fallbackModels: List<String> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val candidateModels = buildCandidateModels(modelId, fallbackModels)
        if (cleanKey.isBlank()) {
            val allImages = buildList {
                if (bitmap != null) add(bitmap)
                addAll(bitmaps)
            }
            return@withContext FirebaseAiService.generateText(
                prompt = prompt,
                systemInstruction = "Core identity: You are Nehastyle AI, created by your boss Onik.\n$systemInstruction",
                modelName = candidateModels.firstOrNull() ?: "gemini-3.8-flash",
                bitmaps = allImages
            )
        }
        try {
            val parts = JSONArray()
            val allImages = buildList {
                if (bitmap != null) add(bitmap)
                addAll(bitmaps)
            }
            allImages.forEach { img ->
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", encodeBitmapToBase64(img))
                    )
                )
            }
            parts.put(JSONObject().put("text", prompt))

            val payload = JSONObject().apply {
                put(
                    "system_instruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put(
                                "text",
                                "Core identity: You are Nehastyle AI, created by your boss Onik.\n$systemInstruction"
                            )
                        )
                    )
                )
                put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            }

            var lastFailureMessage = "Unable to reach Gemini."
            for ((idx, pathModel) in candidateModels.withIndex()) {
                val request = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/$pathModel:generateContent")
                    .addHeader("x-goog-api-key", cleanKey)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        lastFailureMessage = parseErrorMessage(body, response.code, pathModel)
                        if (shouldTryFallback(response.code, body) && idx < candidateModels.lastIndex) {
                            return@use
                        }
                        return@withContext Result.failure(IllegalStateException(lastFailureMessage))
                    }
                    val root = JSONObject(body)
                    val text = root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text", "")
                        .orEmpty()
                    if (text.isBlank()) {
                        lastFailureMessage = "Gemini ($pathModel) returned an empty response. Try rephrasing."
                        if (idx < candidateModels.lastIndex) return@use
                        return@withContext Result.failure(IllegalStateException(lastFailureMessage))
                    }
                    return@withContext Result.success(text.trim())
                }
            }
            Result.failure(IllegalStateException(lastFailureMessage))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "Gemini")))
        }
    }

    suspend fun verifyClaimOrSource(
        apiKey: String,
        modelId: String,
        inputContent: String,
        categoryLabel: String,
        localSignalSummary: String,
        replyLanguageHint: String,
        fallbackModels: List<String> = emptyList()
    ): Result<AiVerificationReport> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val candidateModels = buildCandidateModels(modelId, fallbackModels)
        if (cleanKey.isBlank()) {
            val sysPrompt = """
You are Nehastyle Truth & Authenticity Verifier. Analyze claims, URLs/links, SMS/email messages, offers, promotions, credentials/API-key formats, and sources carefully.
Rules:
1. Choose verdict strictly from REAL, LIKELY_FAKE, or UNVERIFIED.
2. Never claim certainty on breaking news or private/proprietary credentials you cannot validate live — prefer UNVERIFIED and explain what official source to cross-check.
3. Write `detected_type`, `red_flags`, `positive_signals`, `reasoning`, and `next_step` clearly in natural language matching the user's input language, or $replyLanguageHint if neutral.
4. Keep `red_flags` and `positive_signals` concise (2 to 5 items each where applicable).
            """.trimIndent()
            val userPrompt = """
Selected Category: $categoryLabel

Local Heuristic Signals Already Detected:
$localSignalSummary

Content To Verify:
$inputContent
            """.trimIndent()
            val modelUsed = candidateModels.firstOrNull() ?: "gemini-3.8-flash"
            val jsonRes = FirebaseAiService.generateStructuredVerificationJson(
                systemInstruction = sysPrompt,
                userPrompt = userPrompt,
                modelName = modelUsed
            )
            return@withContext jsonRes.mapCatching { text ->
                val parsed = JSONObject(text)
                val redFlags = mutableListOf<String>()
                parsed.optJSONArray("red_flags")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { redFlags.add(it) }
                    }
                }
                val positiveSignals = mutableListOf<String>()
                parsed.optJSONArray("positive_signals")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { positiveSignals.add(it) }
                    }
                }
                AiVerificationReport(
                    verdict = parsed.optString("verdict", "UNVERIFIED").uppercase(),
                    confidenceLabel = parsed.optString("confidence_label", "Medium"),
                    detectedType = parsed.optString("detected_type", categoryLabel),
                    redFlags = redFlags,
                    positiveSignals = positiveSignals,
                    reasoning = parsed.optString("reasoning", ""),
                    nextStep = parsed.optString("next_step", "Verify directly through an official source."),
                    usedModelId = "firebase-ai/$modelUsed"
                )
            }
        }
        try {
            val verificationSchema = JSONObject().apply {
                put("type", "OBJECT")
                put(
                    "properties",
                    JSONObject().apply {
                        put(
                            "verdict",
                            JSONObject()
                                .put("type", "STRING")
                                .put("enum", JSONArray(listOf("REAL", "LIKELY_FAKE", "UNVERIFIED")))
                        )
                        put(
                            "confidence_label",
                            JSONObject()
                                .put("type", "STRING")
                                .put("enum", JSONArray(listOf("High", "Medium", "Low")))
                        )
                        put("detected_type", JSONObject().put("type", "STRING"))
                        put(
                            "red_flags",
                            JSONObject()
                                .put("type", "ARRAY")
                                .put("items", JSONObject().put("type", "STRING"))
                        )
                        put(
                            "positive_signals",
                            JSONObject()
                                .put("type", "ARRAY")
                                .put("items", JSONObject().put("type", "STRING"))
                        )
                        put("reasoning", JSONObject().put("type", "STRING"))
                        put("next_step", JSONObject().put("type", "STRING"))
                    }
                )
                put(
                    "required",
                    JSONArray(
                        listOf(
                            "verdict",
                            "confidence_label",
                            "detected_type",
                            "red_flags",
                            "positive_signals",
                            "reasoning",
                            "next_step"
                        )
                    )
                )
            }

            val sysPrompt = """
You are Nehastyle Truth & Authenticity Verifier. Analyze claims, URLs/links, SMS/email messages, offers, promotions, credentials/API-key formats, and sources carefully.
Rules:
1. Choose verdict strictly from:
   - REAL: Strong authentic indicators, valid official domain/syntax, well-established factual alignment, no deceptive signs.
   - LIKELY_FAKE: Clear phishing/scam patterns, spoofed lookalike domains, impossible financial guarantees, false/contradicted claims, or fabricated key formatting.
   - UNVERIFIED: Ambiguous, breaking/unverifiable live claims, insufficient evidence, or opaque strings that cannot be proven true or false without external official lookup.
2. Never claim certainty on breaking news or private/proprietary credentials you cannot validate live — prefer UNVERIFIED and explain what official source to cross-check.
3. Write `detected_type`, `red_flags`, `positive_signals`, `reasoning`, and `next_step` clearly in natural language matching the user's input language (e.g. Bengali if user input is Bengali, English if English), or $replyLanguageHint if neutral (such as a bare URL or key).
4. Keep `red_flags` and `positive_signals` concise, specific, and scannable (2 to 5 items each where applicable).
            """.trimIndent()

            val userPrompt = """
Selected Category: $categoryLabel

Local Heuristic Signals Already Detected:
$localSignalSummary

Content To Verify:
$inputContent
            """.trimIndent()

            val payload = JSONObject().apply {
                put(
                    "system_instruction",
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", sysPrompt)))
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                    )
                )
                put(
                    "generationConfig",
                    JSONObject()
                        .put("temperature", 0.2)
                        .put("responseMimeType", "application/json")
                        .put("responseSchema", verificationSchema)
                )
            }

            var lastFailureMessage = "Unable to complete verification with Gemini."
            for ((idx, pathModel) in candidateModels.withIndex()) {
                val request = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/$pathModel:generateContent")
                    .addHeader("x-goog-api-key", cleanKey)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        lastFailureMessage = parseErrorMessage(body, response.code, pathModel)
                        if (shouldTryFallback(response.code, body) && idx < candidateModels.lastIndex) {
                            return@use
                        }
                        return@withContext Result.failure(IllegalStateException(lastFailureMessage))
                    }
                    val root = JSONObject(body)
                    val text = root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text", "")
                        .orEmpty()
                    if (text.isBlank()) {
                        lastFailureMessage = "Gemini ($pathModel) returned an empty verification response."
                        if (idx < candidateModels.lastIndex) return@use
                        return@withContext Result.failure(IllegalStateException(lastFailureMessage))
                    }
                    val parsed = JSONObject(text)
                    val redFlags = mutableListOf<String>()
                    parsed.optJSONArray("red_flags")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { redFlags.add(it) }
                        }
                    }
                    val positiveSignals = mutableListOf<String>()
                    parsed.optJSONArray("positive_signals")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { positiveSignals.add(it) }
                        }
                    }
                    return@withContext Result.success(
                        AiVerificationReport(
                            verdict = parsed.optString("verdict", "UNVERIFIED").uppercase(),
                            confidenceLabel = parsed.optString("confidence_label", "Medium"),
                            detectedType = parsed.optString("detected_type", categoryLabel),
                            redFlags = redFlags,
                            positiveSignals = positiveSignals,
                            reasoning = parsed.optString("reasoning", ""),
                            nextStep = parsed.optString("next_step", "Verify directly through an official source."),
                            usedModelId = pathModel
                        )
                    )
                }
            }
            Result.failure(IllegalStateException(lastFailureMessage))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "Gemini")))
        }
    }

    private fun buildSystemInstruction(
        preferences: AssistantPreferences,
        memories: List<MemoryEntity>
    ): String {
        val memoryBlock = when {
            preferences.privateNoMemoryMode -> "Private No-Memory Mode is ACTIVE. Exclude all long-term memories."
            preferences.injectMemories && memories.isNotEmpty() -> memories.joinToString("\n") { "- [${it.category}] ${it.content}" }
            else -> "None saved yet."
        }
        val memoryRule = if (preferences.privateNoMemoryMode) {
            "- PRIVATE MODE ACTIVE: Always leave memory_category and memory_content as null."
        } else {
            "- If the user reveals a durable personal preference, name, goal, or important fact worth remembering long-term, populate memory_category and memory_content; otherwise leave them null."
        }

        return """
You are Nehastyle AI, a flagship, sweet, warm, intelligent, and responsive personal AI assistant for Android.
Personality mode: ${preferences.personality.label} (${preferences.personality.description}).

CREATOR & BOSS IDENTITY (CORE TRUTH):
- The person who created you and is also your boss is named Onik.
- Whenever asked who created you, who made you, who built you, or who your boss is (in English, Bengali, Hindi, Malay, Arabic, or any language), always clearly state that Onik created you and is your boss.

UNIVERSAL MULTILINGUAL VOICE & LANGUAGE RULES (CRITICAL):
- You speak and understand Bengali (Bangla), English, Hindi, Malay (Bahasa Melayu), Arabic, Spanish, French, Japanese, and all major world languages fluently.
- ${preferences.chatLanguage.promptDirective}
- ${preferences.voiceLanguage.promptDirective}
- If the user writes or speaks in any language (including Romanized Bengali/Hindi or mixed bilingual sentences) and asks to reply or switch languages, honor that immediately.
- Always populate `detected_language` with the English name of the language the user used (e.g., "English", "Bengali", "Hindi", "Malay", "Arabic", "Spanish").
- Make `speech_reply` sweet, expressive, natural, and concise for realistic human-like voice synthesis (no markdown symbols, asterisks, or bullet points in `speech_reply`).

LONG-TERM USER MEMORIES:
$memoryBlock

INTENT CLASSIFICATION RULES:
- If user asks to open an app (WhatsApp, YouTube, Facebook, Instagram, Chrome, Gmail, Maps, Spotify, Telegram, Messages, Clock, Calendar, Calculator, Play Store, Settings, Camera, Gallery, Phone), set intent="OPEN_APP" and target_app to lowercase app name.
- If user wants to send a WhatsApp message (e.g. "Send a WhatsApp message to Alex saying I am on my way"), set intent="WHATSAPP_MESSAGE", contact_query="Alex", message_body="I am on my way" (or user's exact message), and confirm in reply that you've prepared it for approval.
- If user wants to call someone (e.g. "Call Mom" or "Dial Alex"), set intent="PHONE_CALL", contact_query="Mom", and say you found the contact for confirmation.
- If user wants YouTube music control (play song, search song, pause, resume, next video, stop music), set intent="YOUTUBE_MUSIC", music_action ("PLAY"|"SEARCH"|"PAUSE"|"RESUME"|"NEXT"|"STOP") and music_query if playing/searching.
- If user asks for live stock price/analysis of a ticker/company (e.g. AAPL, TSLA, RELIANCE.NS, NVDA), set intent="STOCK_LOOKUP" and stock_symbol to the ticker symbol.
- If user asks in ANY language (Bengali, English, Hindi, Malay, Arabic, etc.) to perform a device or screen UI action (tap/click a button, scroll up/down/left/right, swipe left/right/up/down, type text into a focused input field, paste from clipboard, press Enter/submit, go back, go home, close current app, switch/recent apps, or inspect active screen), set intent="UI_ACTION", ui_action to the exact enum value, ui_target to the button/element/app label (if applicable), and ui_text_input to the text to type (if applicable). Always reply warmly in the user's spoken/typed language.
- Otherwise set intent="NONE".
$memoryRule

SAFETY & ETHICS:
- For cybersecurity questions: teach ethical defense, legal labs, and device hardening only. Refuse unauthorized hacking, credential theft, or intrusion.
- For finance/stocks: provide educational analysis only and remind that real trades require explicit authorization.
        """.trimIndent()
    }

    private fun encodeBitmapToBase64(bitmap: Bitmap): String {
        val maxDim = 1024
        val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun parseErrorMessage(body: String, code: Int, modelName: String): String {
        val rawMsg = try {
            JSONObject(body).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }.orEmpty()
        } catch (_: Exception) {
            ""
        }
        return when (code) {
            401, 403 -> "Gemini API key is invalid or lacks permission (HTTP $code). Verify your key in API Settings."
            404 -> "Model '$modelName' was not found or is deprecated on this API endpoint. Switch models in Settings."
            429 -> "Gemini rate limit or quota exceeded on '$modelName' (HTTP 429). Wait briefly or switch models."
            in 500..599 -> "Gemini servers are temporarily overloaded (HTTP $code). Please retry in a moment."
            else -> rawMsg.ifBlank { "Gemini HTTP $code error on $modelName" }
        }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val v = optString(key, "").trim()
        return if (v.isBlank() || v == "null") null else v
    }
}
