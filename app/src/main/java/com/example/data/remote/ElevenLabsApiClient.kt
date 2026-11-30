package com.example.data.remote

import com.example.data.security.ElevenLabsVoicePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class ElevenLabsApiClient {
    private val client = NetworkResilience.sharedClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter your ElevenLabs API key."))
        }
        try {
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/user")
                .addHeader("xi-api-key", cleanKey)
                .get()
                .build()
            NetworkResilience.executeGetWithRetry(client, request).use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val json = JSONObject(body)
                    val sub = json.optJSONObject("subscription")
                    val tier = sub?.optString("tier", "active") ?: "active"
                    val used = sub?.optInt("character_count", 0) ?: 0
                    val limit = sub?.optInt("character_limit", 0) ?: 0
                    Result.success("Connected ($tier • $used/$limit chars)")
                } else {
                    Result.failure(IllegalStateException(parseError(body, response.code)))
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "ElevenLabs")))
        }
    }

    suspend fun fetchVoices(apiKey: String): Result<List<ElevenLabsVoicePreset>> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter ElevenLabs API key to fetch voices."))
        }
        try {
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices")
                .addHeader("xi-api-key", cleanKey)
                .get()
                .build()
            NetworkResilience.executeGetWithRetry(client, request).use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(parseError(body, response.code)))
                }
                val voicesJson = JSONObject(body).optJSONArray("voices")
                val fetched = mutableListOf<ElevenLabsVoicePreset>()
                if (voicesJson != null) {
                    for (i in 0 until voicesJson.length()) {
                        val v = voicesJson.getJSONObject(i)
                        val id = v.optString("voice_id", "")
                        val name = v.optString("name", "Voice")
                        val category = v.optString("category", "premade")
                        val labels = v.optJSONObject("labels")
                        val rawGender = labels?.optString("gender", "")?.trim().orEmpty()
                        val gender = when {
                            rawGender.equals("male", ignoreCase = true) -> "Male"
                            rawGender.equals("female", ignoreCase = true) -> "Female"
                            else -> "Neutral"
                        }
                        val accentOrDesc = listOfNotNull(
                            labels?.optString("accent", "")?.takeIf { it.isNotBlank() },
                            labels?.optString("description", "")?.takeIf { it.isNotBlank() },
                            labels?.optString("use_case", "")?.takeIf { it.isNotBlank() }
                        ).joinToString(", ").ifBlank { category.replaceFirstChar { it.uppercase() } }
                        if (id.isNotBlank()) {
                            fetched.add(
                                ElevenLabsVoicePreset(
                                    voiceId = id,
                                    displayName = "$name ($gender • $category)",
                                    category = category,
                                    gender = gender,
                                    styleTag = accentOrDesc
                                )
                            )
                        }
                    }
                }
                val merged = (com.example.data.security.DefaultVoices.presets + fetched)
                    .distinctBy { it.voiceId }
                Result.success(merged)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "ElevenLabs")))
        }
    }

    suspend fun synthesizeToFile(
        apiKey: String,
        voiceId: String,
        modelId: String,
        text: String,
        outputFile: File,
        speed: Float = 1.0f
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanVoice = voiceId.trim().ifBlank { "21m00Tcm4TlvDq8ikWAM" }
        val cleanModel = modelId.trim().ifBlank { "eleven_multilingual_v2" }
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("ElevenLabs API key is not configured."))
        }
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Nothing to speak."))
        }
        try {
            val payload = JSONObject().apply {
                put("text", text.take(2500))
                put("model_id", cleanModel)
                put(
                    "voice_settings",
                    JSONObject()
                        .put("stability", 0.45)
                        .put("similarity_boost", 0.80)
                        .put("style", 0.25)
                        .put("use_speaker_boost", true)
                        .put("speed", speed.coerceIn(0.7f, 1.2f).toDouble())
                )
            }

            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/$cleanVoice")
                .addHeader("xi-api-key", cleanKey)
                .addHeader("Accept", "audio/mpeg")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty()
                    return@withContext Result.failure(IllegalStateException(parseError(err, response.code)))
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("Empty audio stream from ElevenLabs."))
                outputFile.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    outputFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                Result.success(outputFile)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "ElevenLabs")))
        }
    }

    private fun parseError(body: String, code: Int): String {
        val rawDetail = try {
            val json = JSONObject(body)
            val detail = json.opt("detail")
            when (detail) {
                is JSONObject -> detail.optString("message", "")
                is String -> detail
                else -> ""
            }
        } catch (_: Exception) {
            ""
        }
        return when (code) {
            401, 403 -> "ElevenLabs API key is invalid or unauthorized (HTTP $code). Verify your key in Settings."
            404 -> "Selected ElevenLabs Voice ID or model was not found (HTTP 404). Choose another voice preset."
            429 -> "ElevenLabs character quota or rate limit reached (HTTP 429). Try Device TTS fallback or check quota."
            in 500..599 -> "ElevenLabs service is temporarily busy (HTTP $code). Try again or enable Device TTS fallback."
            else -> rawDetail.takeIf { it.isNotBlank() } ?: "ElevenLabs HTTP $code error"
        }
    }
}
