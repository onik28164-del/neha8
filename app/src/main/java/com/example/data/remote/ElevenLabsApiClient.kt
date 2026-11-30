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
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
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
                val list = mutableListOf<ElevenLabsVoicePreset>()
                if (voicesJson != null) {
                    for (i in 0 until voicesJson.length()) {
                        val v = voicesJson.getJSONObject(i)
                        val id = v.optString("voice_id", "")
                        val name = v.optString("name", "Voice")
                        val category = v.optString("category", "premade")
                        if (id.isNotBlank()) {
                            list.add(ElevenLabsVoicePreset(id, "$name ($category)", category))
                        }
                    }
                }
                Result.success(list)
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
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty audio stream from ElevenLabs."))
                outputFile.parentFile?.mkdirs()
                outputFile.writeBytes(bytes)
                Result.success(outputFile)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "ElevenLabs")))
        }
    }

    private fun parseError(body: String, code: Int): String {
        return try {
            val json = JSONObject(body)
            val detail = json.opt("detail")
            when (detail) {
                is JSONObject -> detail.optString("message", "ElevenLabs HTTP $code error")
                is String -> detail
                else -> "ElevenLabs HTTP $code error"
            }
        } catch (_: Exception) {
            "ElevenLabs HTTP $code error"
        }
    }
}
