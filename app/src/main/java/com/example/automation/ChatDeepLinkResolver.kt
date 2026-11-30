package com.example.automation

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.local.ChatMessageEntity
import java.net.URLEncoder

enum class DeepLinkKind {
    WHATSAPP,
    YOUTUBE,
    YOUTUBE_MUSIC,
    INSTAGRAM,
    FACEBOOK,
    SETTINGS,
    CAMERA,
    GALLERY,
    PHONE_CALL
}

data class ChatDeepLinkAction(
    val id: String,
    val label: String,
    val subtitle: String,
    val deepLinkUri: String,
    val fallbackWebUrl: String? = null,
    val targetPackage: String? = null,
    val kind: DeepLinkKind
)

object ChatDeepLinkResolver {
    fun resolveForMessage(message: ChatMessageEntity): List<ChatDeepLinkAction> {
        return resolveForText(
            text = message.chatText,
            intentType = message.intentType,
            intentSummary = message.intentSummary
        )
    }

    fun resolveForText(
        text: String,
        intentType: String? = null,
        intentSummary: String? = null
    ): List<ChatDeepLinkAction> {
        val combined = listOfNotNull(text, intentSummary).joinToString(" ").trim()
        val lower = combined.lowercase()
        val results = mutableListOf<ChatDeepLinkAction>()

        val isLaunchPhrase = intentType == "OPEN_APP" ||
            listOf("open ", "launch ", "start ", "kholo", "chalu", "খোলো", "চালু").any { lower.contains(it) }

        // 1. WhatsApp Deep Link
        if (intentType == "WHATSAPP_MESSAGE" || lower.contains("whatsapp")) {
            val extractedMsg = extractWhatsAppBody(text)
            if (extractedMsg != null) {
                val encoded = URLEncoder.encode(extractedMsg, "UTF-8")
                results.add(
                    ChatDeepLinkAction(
                        id = "whatsapp_send",
                        label = "WhatsApp Action",
                        subtitle = "api.whatsapp.com/send",
                        deepLinkUri = "https://api.whatsapp.com/send?text=$encoded",
                        fallbackWebUrl = "https://api.whatsapp.com/send?text=$encoded",
                        targetPackage = "com.whatsapp",
                        kind = DeepLinkKind.WHATSAPP
                    )
                )
            } else {
                results.add(
                    ChatDeepLinkAction(
                        id = "whatsapp_open",
                        label = "Open WhatsApp",
                        subtitle = "whatsapp://app",
                        deepLinkUri = "https://api.whatsapp.com",
                        fallbackWebUrl = "https://web.whatsapp.com",
                        targetPackage = "com.whatsapp",
                        kind = DeepLinkKind.WHATSAPP
                    )
                )
            }
        }

        // 2. YouTube Music Deep Link
        if (lower.contains("youtube music") || lower.contains("yt music")) {
            val query = extractSearchQuery(text)
            val encoded = query?.let { URLEncoder.encode(it, "UTF-8") }
            val url = if (encoded != null) {
                "https://music.youtube.com/search?q=$encoded"
            } else {
                "https://music.youtube.com"
            }
            results.add(
                ChatDeepLinkAction(
                    id = "youtube_music",
                    label = if (query != null) "Play on YT Music" else "Open YT Music",
                    subtitle = if (query != null) "music.youtube.com/search" else "music.youtube.com",
                    deepLinkUri = url,
                    fallbackWebUrl = url,
                    targetPackage = "com.google.android.apps.youtube.music",
                    kind = DeepLinkKind.YOUTUBE_MUSIC
                )
            )
        } else if (intentType == "YOUTUBE_MUSIC" || lower.contains("youtube")) {
            val query = extractSearchQuery(text)
            val encoded = query?.let { URLEncoder.encode(it, "UTF-8") }
            val url = if (encoded != null) {
                "https://www.youtube.com/results?search_query=$encoded"
            } else {
                "https://www.youtube.com"
            }
            results.add(
                ChatDeepLinkAction(
                    id = "youtube",
                    label = if (query != null) "Watch on YouTube" else "Open YouTube",
                    subtitle = if (query != null) "youtube.com/results" else "youtube.com",
                    deepLinkUri = url,
                    fallbackWebUrl = url,
                    targetPackage = "com.google.android.youtube",
                    kind = DeepLinkKind.YOUTUBE
                )
            )
        }

        // 3. Instagram Deep Link
        if (lower.contains("instagram")) {
            results.add(
                ChatDeepLinkAction(
                    id = "instagram",
                    label = "Open Instagram",
                    subtitle = "instagram.com",
                    deepLinkUri = "https://www.instagram.com",
                    fallbackWebUrl = "https://www.instagram.com",
                    targetPackage = "com.instagram.android",
                    kind = DeepLinkKind.INSTAGRAM
                )
            )
        }

        // 4. Facebook Deep Link
        if (lower.contains("facebook")) {
            results.add(
                ChatDeepLinkAction(
                    id = "facebook",
                    label = "Open Facebook",
                    subtitle = "facebook.com",
                    deepLinkUri = "https://www.facebook.com",
                    fallbackWebUrl = "https://www.facebook.com",
                    targetPackage = "com.facebook.katana",
                    kind = DeepLinkKind.FACEBOOK
                )
            )
        }

        // 5. Phone Call / Dialer Deep Link
        if (intentType == "PHONE_CALL" ||
            (lower.contains("call") && (lower.contains("karo") || lower.contains("phone") || lower.contains("dial") || lower.contains("কল")))
        ) {
            results.add(
                ChatDeepLinkAction(
                    id = "phone_dialer",
                    label = "Open Dialer",
                    subtitle = "tel:",
                    deepLinkUri = "tel:",
                    kind = DeepLinkKind.PHONE_CALL
                )
            )
        }

        // 6. System Settings / Camera / Gallery Deep Links
        if (isLaunchPhrase && lower.contains("setting")) {
            results.add(
                ChatDeepLinkAction(
                    id = "android_settings",
                    label = "Open Settings",
                    subtitle = "android.settings",
                    deepLinkUri = "android.settings.SETTINGS",
                    kind = DeepLinkKind.SETTINGS
                )
            )
        }
        if (isLaunchPhrase && lower.contains("camera")) {
            results.add(
                ChatDeepLinkAction(
                    id = "android_camera",
                    label = "Open Camera",
                    subtitle = "camera://capture",
                    deepLinkUri = "camera",
                    kind = DeepLinkKind.CAMERA
                )
            )
        }
        if (isLaunchPhrase && (lower.contains("gallery") || lower.contains("photos"))) {
            results.add(
                ChatDeepLinkAction(
                    id = "android_gallery",
                    label = "Open Gallery",
                    subtitle = "gallery://media",
                    deepLinkUri = "gallery",
                    kind = DeepLinkKind.GALLERY
                )
            )
        }

        return results.distinctBy { it.kind }
    }

    fun launchDeepLink(context: Context, action: ChatDeepLinkAction): Result<String> {
        return try {
            when (action.kind) {
                DeepLinkKind.SETTINGS -> DeviceAutomationHelper.openApp(context, "settings")
                DeepLinkKind.CAMERA -> DeviceAutomationHelper.openApp(context, "camera")
                DeepLinkKind.GALLERY -> DeviceAutomationHelper.openApp(context, "gallery")
                DeepLinkKind.PHONE_CALL -> {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse(action.deepLinkUri)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    Result.success("Opened Phone Dialer")
                }
                DeepLinkKind.WHATSAPP,
                DeepLinkKind.YOUTUBE,
                DeepLinkKind.YOUTUBE_MUSIC,
                DeepLinkKind.INSTAGRAM,
                DeepLinkKind.FACEBOOK -> {
                    val pkg = action.targetPackage
                    val isPlainAppOpen = action.id == "whatsapp_open" ||
                        action.id == "instagram" ||
                        action.id == "facebook" ||
                        (action.id == "youtube" && action.deepLinkUri == "https://www.youtube.com") ||
                        (action.id == "youtube_music" && action.deepLinkUri == "https://music.youtube.com")

                    if (isPlainAppOpen && pkg != null) {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchIntent)
                            return Result.success("Opened ${action.label.removePrefix("Open ")}")
                        }
                    }

                    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(action.deepLinkUri)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (pkg != null && context.packageManager.getLaunchIntentForPackage(pkg) != null) {
                            setPackage(pkg)
                        }
                    }
                    try {
                        context.startActivity(viewIntent)
                        Result.success("Opened ${action.label}")
                    } catch (_: Exception) {
                        val fallbackUrl = action.fallbackWebUrl ?: action.deepLinkUri
                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(browserIntent)
                        Result.success("Opened ${action.label} in browser")
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to open ${action.label}"))
        }
    }

    private fun extractWhatsAppBody(text: String): String? {
        val patterns = listOf(
            Regex("""(?i)\bki\s+(.+)$"""),
            Regex("""(?i)\bthat\s+(.+)$"""),
            Regex("""(?i)\bsaying\s+(.+)$"""),
            Regex("""(?i)\bmessage\s*[:\-]\s*(.+)$""")
        )
        for (regex in patterns) {
            val match = regex.find(text)?.groupValues?.getOrNull(1)?.trim()
            if (!match.isNullOrBlank()) return match
        }
        return null
    }

    private fun extractSearchQuery(text: String): String? {
        val cleaned = text
            .replace(Regex("""(?i)\b(play|search|watch|open|launch|on youtube music|on youtube|youtube music|youtube|songs?|music|video)\b"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned.takeIf { it.length >= 2 }
    }
}
