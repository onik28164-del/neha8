package com.example.automation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import java.net.URLEncoder

data class ContactMatch(
    val name: String,
    val phoneNumber: String
)

object DeviceAutomationHelper {
    private val supportedPackages = mapOf(
        "whatsapp" to "com.whatsapp",
        "youtube music" to "com.google.android.apps.youtube.music",
        "youtube" to "com.google.android.youtube",
        "facebook" to "com.facebook.katana",
        "instagram" to "com.instagram.android",
        "chrome" to "com.android.chrome",
        "browser" to "com.android.chrome",
        "gmail" to "com.google.android.gm",
        "email" to "com.google.android.gm",
        "maps" to "com.google.android.apps.maps",
        "spotify" to "com.spotify.music",
        "telegram" to "org.telegram.messenger",
        "messages" to "com.google.android.apps.messaging",
        "sms" to "com.google.android.apps.messaging",
        "clock" to "com.google.android.deskclock",
        "alarm" to "com.google.android.deskclock",
        "calendar" to "com.google.android.calendar",
        "calculator" to "com.google.android.calculator",
        "play store" to "com.android.vending"
    )

    fun supportedAppNames(): List<String> = listOf(
        "Settings", "YouTube", "WhatsApp", "Chrome", "Camera", "Maps", "Gmail", "Messages", "Spotify", "Instagram"
    )

    fun openApp(context: Context, rawTarget: String): Result<String> {
        val target = rawTarget.trim().lowercase()
        return try {
            when {
                target.contains("setting") -> {
                    val intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    Result.success("Opened Android Settings")
                }
                target.contains("camera") -> {
                    val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    Result.success("Opened Camera")
                }
                target.contains("gallery") || target.contains("photo") -> {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        type = "image/*"
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    Result.success("Opened Gallery")
                }
                target.contains("phone") || target.contains("dialer") -> {
                    val intent = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    Result.success("Opened Phone Dialer")
                }
                else -> {
                    val pkg = supportedPackages.entries.firstOrNull { target.contains(it.key) }?.value
                    if (pkg != null) {
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                        if (launchIntent != null) {
                            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launchIntent)
                            Result.success("Opened ${rawTarget.trim().replaceFirstChar { it.uppercase() }}")
                        } else {
                            Result.failure(IllegalStateException("${rawTarget.trim().replaceFirstChar { it.uppercase() }} is not installed on this device."))
                        }
                    } else {
                        Result.failure(IllegalStateException("App \"$rawTarget\" is not in the supported launcher list."))
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to open $rawTarget"))
        }
    }

    fun searchContacts(context: Context, query: String): List<ContactMatch> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return emptyList()
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return emptyList()
        val matches = mutableListOf<ContactMatch>()
        val seenNumbers = mutableSetOf<String>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%$cleanQuery%")

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && matches.size < 6) {
                val name = cursor.getString(nameIdx).orEmpty()
                val rawNum = cursor.getString(numIdx).orEmpty()
                val normalized = rawNum.replace("[^+0-9]".toRegex(), "")
                if (name.isNotBlank() && normalized.isNotBlank() && seenNumbers.add(normalized)) {
                    matches.add(ContactMatch(name = name, phoneNumber = rawNum))
                }
            }
        }
        return matches
    }

    fun sendWhatsAppMessage(context: Context, phoneNumber: String?, message: String): Result<String> {
        return try {
            val encodedMsg = URLEncoder.encode(message, "UTF-8")
            val digits = phoneNumber.orEmpty().replace("[^0-9]".toRegex(), "")
            val url = if (digits.isNotBlank()) {
                "https://api.whatsapp.com/send?phone=$digits&text=$encodedMsg"
            } else {
                "https://api.whatsapp.com/send?text=$encodedMsg"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (context.packageManager.getLaunchIntentForPackage("com.whatsapp") != null) {
                    setPackage("com.whatsapp")
                }
            }
            context.startActivity(intent)
            Result.success("Opened WhatsApp with prepared message")
        } catch (e: Exception) {
            Result.failure(IllegalStateException("WhatsApp could not be opened: ${e.localizedMessage}"))
        }
    }

    fun initiatePhoneCall(context: Context, phoneNumber: String): Result<String> {
        val clean = phoneNumber.replace("[^+*#0-9]".toRegex(), "")
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("No valid phone number selected."))
        }
        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        return try {
            val action = if (hasCallPermission) Intent.ACTION_CALL else Intent.ACTION_DIAL
            val intent = Intent(action, Uri.parse("tel:$clean")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(if (hasCallPermission) "Calling $phoneNumber" else "Opened dialer for $phoneNumber")
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Unable to initiate call: ${e.localizedMessage}"))
        }
    }

    fun controlYouTubeMusic(context: Context, action: String, query: String?): Result<String> {
        val upper = action.trim().uppercase()
        return try {
            when (upper) {
                "PLAY", "SEARCH" -> {
                    val searchTerm = query?.trim().orEmpty().ifBlank { "trending music" }
                    val encoded = URLEncoder.encode(searchTerm, "UTF-8")
                    val ytIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(ytIntent)
                    Result.success("Opened YouTube for \"$searchTerm\"")
                }
                "PAUSE" -> {
                    dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PAUSE)
                    Result.success("Sent Pause media command")
                }
                "RESUME" -> {
                    dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY)
                    Result.success("Sent Resume media command")
                }
                "NEXT" -> {
                    dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
                    Result.success("Skipped to Next track")
                }
                "STOP" -> {
                    dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_STOP)
                    Result.success("Stopped media playback")
                }
                else -> Result.failure(IllegalArgumentException("Unknown media command: $action"))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Media control error"))
        }
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}
