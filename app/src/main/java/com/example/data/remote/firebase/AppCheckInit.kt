package com.example.data.remote.firebase

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory initializes.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

enum class StudioAspectRatio(val label: String, val ratio: AspectRatio) {
    SQUARE_1_1("1:1 Square", AspectRatio.SQUARE_1x1),
    LANDSCAPE_16_9("16:9 Thumbnail", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT_9_16("9:16 Story", AspectRatio.PORTRAIT_9x16),
    CLASSIC_4_3("4:3 Post", AspectRatio.LANDSCAPE_4x3)
}

enum class ImageStudioModel(val modelId: String, val displayName: String) {
    NANO_BANANA_2_1("gemini-nano-banana-2.1", "Nano Banana 2.1 (Fast Default)"),
    NANO_BANANA_PRO("gemini-3-pro-image", "Gemini 3 Pro Image (Studio)"),
    NANO_BANANA_LITE("gemini-3.1-flash-lite-image", "Nano Banana 2 Lite (Ultra Fast)")
}

object FirebaseAiService {
    private const val AI_TAG = "FirebaseAiService"

    private val defaultTextModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    private val fastTextModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite")
    }

    private fun resolveModelName(requested: String): String {
        val clean = requested.removePrefix("models/").trim().lowercase()
        return when {
            clean.contains("argon") -> "gemini-4-argon"
            clean.contains("3.5-flash-lite") || clean.contains("lite") -> "gemini-3.5-flash-lite"
            clean.contains("3.8-flash") || clean.contains("flash") -> "gemini-3.8-flash"
            clean.contains("pro") -> "gemini-3.8-flash"
            else -> "gemini-3.8-flash"
        }
    }

    private fun textModelFor(modelName: String, systemInstructionText: String? = null): GenerativeModel {
        val resolved = resolveModelName(modelName)
        return if (systemInstructionText.isNullOrBlank()) {
            when (resolved) {
                "gemini-3.5-flash-lite" -> fastTextModel
                "gemini-3.8-flash" -> defaultTextModel
                else -> Firebase.ai.generativeModel(resolved)
            }
        } else {
            Firebase.ai.generativeModel(
                modelName = resolved,
                systemInstruction = content { text(systemInstructionText) }
            )
        }
    }

    fun streamTextResponse(
        prompt: String,
        systemInstruction: String? = null,
        modelName: String = "gemini-3.8-flash",
        image: Bitmap? = null
    ): Flow<String> = flow {
        val model = textModelFor(modelName, systemInstruction)
        val inputContent = content {
            if (image != null) image(image)
            text(prompt)
        }
        withTimeout(60_000L) {
            model.generateContentStream(inputContent).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) emit(text)
            }
        }
    }

    suspend fun generateText(
        prompt: String,
        systemInstruction: String? = null,
        modelName: String = "gemini-3.8-flash",
        bitmaps: List<Bitmap> = emptyList()
    ): Result<String> {
        return try {
            val model = textModelFor(modelName, systemInstruction)
            val response = withTimeout(60_000L) {
                if (bitmaps.isEmpty()) {
                    model.generateContent(prompt)
                } else {
                    model.generateContent(
                        content {
                            bitmaps.forEach { image(it) }
                            text(prompt)
                        }
                    )
                }
            }
            val text = response.text?.trim().orEmpty()
            if (text.isNotBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("Firebase AI returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Firebase AI generation timed out", e)
            Result.failure(IllegalStateException("AI request timed out after 60 seconds. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Firebase AI generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI generation failed."))
        }
    }

    suspend fun generateStructuredAssistantJson(
        systemInstruction: String,
        historyPairs: List<Pair<String, String>>,
        userPrompt: String,
        bitmap: Bitmap? = null,
        modelName: String = "gemini-3.8-flash"
    ): Result<String> {
        return try {
            val assistantSchema = Schema.obj(
                properties = mapOf(
                    "chat_reply" to Schema.string(description = "Text reply for chat UI."),
                    "speech_reply" to Schema.string(description = "Natural concise spoken reply."),
                    "detected_language" to Schema.string(nullable = true),
                    "intent" to Schema.enumeration(
                        listOf("NONE", "OPEN_APP", "WHATSAPP_MESSAGE", "PHONE_CALL", "YOUTUBE_MUSIC", "STOCK_LOOKUP", "UI_ACTION")
                    ),
                    "target_app" to Schema.string(nullable = true),
                    "contact_query" to Schema.string(nullable = true),
                    "message_body" to Schema.string(nullable = true),
                    "music_action" to Schema.string(nullable = true),
                    "music_query" to Schema.string(nullable = true),
                    "stock_symbol" to Schema.string(nullable = true),
                    "ui_action" to Schema.string(nullable = true),
                    "ui_target" to Schema.string(nullable = true),
                    "ui_text_input" to Schema.string(nullable = true),
                    "memory_category" to Schema.string(nullable = true),
                    "memory_content" to Schema.string(nullable = true)
                ),
                optionalProperties = listOf(
                    "detected_language", "target_app", "contact_query", "message_body",
                    "music_action", "music_query", "stock_symbol", "ui_action",
                    "ui_target", "ui_text_input", "memory_category", "memory_content"
                )
            )
            val model = Firebase.ai.generativeModel(
                modelName = resolveModelName(modelName),
                generationConfig = generationConfig {
                    temperature = 0.7f
                    responseMimeType = "application/json"
                    responseSchema = assistantSchema
                },
                systemInstruction = content { text(systemInstruction) }
            )
            val response = withTimeout(60_000L) {
                val chatHistory = historyPairs.takeLast(10).map { (role, msg) ->
                    content(if (role == "user") "user" else "model") { text(msg) }
                }
                val chat = model.startChat(history = chatHistory)
                chat.sendMessage(
                    content {
                        if (bitmap != null) image(bitmap)
                        text(userPrompt)
                    }
                )
            }
            val json = response.text?.trim().orEmpty()
            if (json.isNotBlank()) Result.success(json)
            else Result.failure(IllegalStateException("Firebase AI returned empty assistant payload."))
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Structured assistant call timed out", e)
            Result.failure(IllegalStateException("AI request timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Structured assistant call failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI assistant call failed."))
        }
    }

    suspend fun generateStructuredVerificationJson(
        systemInstruction: String,
        userPrompt: String,
        modelName: String = "gemini-3.8-flash"
    ): Result<String> {
        return try {
            val schema = Schema.obj(
                properties = mapOf(
                    "verdict" to Schema.enumeration(listOf("REAL", "LIKELY_FAKE", "UNVERIFIED")),
                    "confidence_label" to Schema.enumeration(listOf("High", "Medium", "Low")),
                    "detected_type" to Schema.string(),
                    "red_flags" to Schema.array(Schema.string()),
                    "positive_signals" to Schema.array(Schema.string()),
                    "reasoning" to Schema.string(),
                    "next_step" to Schema.string()
                )
            )
            val model = Firebase.ai.generativeModel(
                modelName = resolveModelName(modelName),
                generationConfig = generationConfig {
                    temperature = 0.2f
                    responseMimeType = "application/json"
                    responseSchema = schema
                },
                systemInstruction = content { text(systemInstruction) }
            )
            val response = withTimeout(45_000L) {
                model.generateContent(userPrompt)
            }
            val json = response.text?.trim().orEmpty()
            if (json.isNotBlank()) Result.success(json)
            else Result.failure(IllegalStateException("Verification returned empty output."))
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Verification timed out after 45 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Structured verification failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI verification failed."))
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        inputBitmap: Bitmap? = null,
        aspectRatio: StudioAspectRatio = StudioAspectRatio.SQUARE_1_1,
        modelChoice: ImageStudioModel = ImageStudioModel.NANO_BANANA_2_1
    ): Result<Bitmap> {
        return try {
            val config = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectRatio.ratio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
            val model = Firebase.ai.generativeModel(
                modelName = modelChoice.modelId,
                generationConfig = config
            )
            val response = withTimeout(60_000L) {
                if (inputBitmap != null) {
                    model.generateContent(
                        content {
                            image(inputBitmap)
                            text(prompt)
                        }
                    )
                } else {
                    model.generateContent(prompt)
                }
            }
            val bitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("No image was returned by ${modelChoice.displayName}."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Image generation timed out", e)
            Result.failure(IllegalStateException("Image generation timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Image generation failed", e)
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Image generation failed. Verify Blaze plan quota or App Check setup."
                )
            )
        }
    }
}
