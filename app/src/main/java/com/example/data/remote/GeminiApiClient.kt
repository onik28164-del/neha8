package com.example.data.remote

import android.graphics.Bitmap
import android.util.Base64
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.data.security.AssistantPreferences
import kotlinx.coroutines.Dispatchers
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
    val memoryContent: String? = null
)

class GeminiApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(apiKey: String, modelId: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().ifBlank { "gemini-2.5-flash" }
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter your Gemini API key."))
        }
        try {
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$cleanModel")
                .addHeader("x-goog-api-key", cleanKey)
                .get()
                .build()
            NetworkResilience.executeGetWithRetry(client, request).use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val json = JSONObject(body)
                    val displayName = json.optString("displayName", cleanModel)
                    Result.success("Connected ($displayName)")
                } else {
                    val msg = parseErrorMessage(body, response.code)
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
        recentHistory: List<ChatMessageEntity>
    ): Result<AssistantAiResponse> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().ifBlank { "gemini-2.5-flash" }
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Gemini API key is missing. Open API Settings to add and save your Gemini API key.")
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

            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent")
                .addHeader("x-goog-api-key", cleanKey)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseErrorMessage(body, response.code)))
                }
                val root = JSONObject(body)
                val candidates = root.optJSONArray("candidates")
                    ?: return@withContext Result.failure(IllegalStateException("Gemini returned no candidates."))
                if (candidates.length() == 0) {
                    return@withContext Result.failure(IllegalStateException("Gemini returned an empty response."))
                }
                val text = candidates.getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                val parsed = JSONObject(text)
                Result.success(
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
                        memoryContent = parsed.optNullableString("memory_content")
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "Gemini")))
        }
    }

    suspend fun generatePlainAnalysis(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        prompt: String,
        bitmap: Bitmap? = null,
        bitmaps: List<Bitmap> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.trim().ifBlank { "gemini-2.5-flash" }
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Gemini API key is missing. Configure it in API Settings.")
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

            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent")
                .addHeader("x-goog-api-key", cleanKey)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseErrorMessage(body, response.code)))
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
                    return@withContext Result.failure(IllegalStateException("Gemini returned an empty response. Try rephrasing."))
                }
                Result.success(text.trim())
            }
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

    private fun parseErrorMessage(body: String, code: Int): String {
        return try {
            val json = JSONObject(body)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: "Gemini HTTP $code error"
        } catch (_: Exception) {
            "Gemini HTTP $code error"
        }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val v = optString(key, "").trim()
        return if (v.isBlank() || v == "null") null else v
    }
}
