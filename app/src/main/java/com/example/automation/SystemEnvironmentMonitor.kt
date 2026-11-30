package com.example.automation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.PowerManager
import android.provider.AlarmClock
import androidx.core.content.ContextCompat

data class CapabilityStatus(
    val id: String,
    val title: String,
    val available: Boolean,
    val detail: String,
    val fallbackNote: String,
    val statusBadge: String = if (available) "Granted" else "Permission needed",
    val requiredPermissions: List<String> = emptyList(),
    val supportsAppSettings: Boolean = false
)

data class DeviceResourceSnapshot(
    val osBatterySaverActive: Boolean,
    val meteredNetworkActive: Boolean
)

object SystemEnvironmentMonitor {
    fun readResourceSnapshot(context: Context): DeviceResourceSnapshot {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val osBatterySaver = powerManager?.isPowerSaveMode == true
        val metered = connectivityManager?.isActiveNetworkMetered == true
        return DeviceResourceSnapshot(
            osBatterySaverActive = osBatterySaver,
            meteredNetworkActive = metered
        )
    }

    fun inspectCapabilities(context: Context): List<CapabilityStatus> {
        fun hasPerm(perm: String): Boolean =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        val hasMic = hasPerm(Manifest.permission.RECORD_AUDIO)
        val hasFineLoc = hasPerm(Manifest.permission.ACCESS_FINE_LOCATION)
        val hasCoarseLoc = hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)
        val hasLocation = hasFineLoc || hasCoarseLoc
        val hasCalendar = hasPerm(Manifest.permission.READ_CALENDAR)
        val hasContacts = hasPerm(Manifest.permission.READ_CONTACTS)
        val hasCallPhone = hasPerm(Manifest.permission.CALL_PHONE)

        val hasClockApp = Intent(AlarmClock.ACTION_SET_ALARM).resolveActivity(context.packageManager) != null
        val hasWhatsApp = context.packageManager.getLaunchIntentForPackage("com.whatsapp") != null
        val hasYouTube = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube") != null

        val missingCallPerms = buildList {
            if (!hasContacts) add(Manifest.permission.READ_CONTACTS)
            if (!hasCallPhone) add(Manifest.permission.CALL_PHONE)
        }

        return listOf(
            CapabilityStatus(
                id = "cap_mic",
                title = "Microphone Voice & Live Call",
                available = hasMic,
                statusBadge = if (hasMic) "Granted" else "Permission needed",
                detail = if (hasMic) "Audio capture enabled for live voice & dictation" else "Microphone permission is currently disabled",
                fallbackNote = "Fallback: Use text chat input & keyboard dictation.",
                requiredPermissions = if (hasMic) emptyList() else listOf(Manifest.permission.RECORD_AUDIO),
                supportsAppSettings = !hasMic
            ),
            CapabilityStatus(
                id = "cap_location",
                title = "Foreground Location Reminders",
                available = hasLocation,
                statusBadge = if (hasLocation) "Granted" else "Permission needed",
                detail = when {
                    hasFineLoc -> "Fine GPS location access granted"
                    hasCoarseLoc -> "Approximate location access granted"
                    else -> "Location access has not been granted"
                },
                fallbackNote = "Fallback: Time-based or manual check-in reminders.",
                requiredPermissions = if (hasLocation) emptyList() else listOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                supportsAppSettings = !hasLocation
            ),
            CapabilityStatus(
                id = "cap_calendar",
                title = "Calendar Conflict Detection",
                available = hasCalendar,
                statusBadge = if (hasCalendar) "Granted" else "Permission needed",
                detail = if (hasCalendar) "Calendar read access active for schedule checks" else "Calendar read permission is required",
                fallbackNote = "Fallback: Checks local app reminders & opens system Calendar insert.",
                requiredPermissions = if (hasCalendar) emptyList() else listOf(Manifest.permission.READ_CALENDAR),
                supportsAppSettings = !hasCalendar
            ),
            CapabilityStatus(
                id = "cap_calls",
                title = "Phone Call & Contacts",
                available = hasContacts && hasCallPhone,
                statusBadge = if (hasContacts && hasCallPhone) "Granted" else "Permission needed",
                detail = buildString {
                    append(if (hasContacts) "Contacts granted" else "Contacts needed")
                    append(" • ")
                    append(if (hasCallPhone) "Direct call granted" else "Dialer fallback active")
                },
                fallbackNote = "OS Restriction: Silent call recording is blocked on Android; auto-answer requires Android 8+ Answer Phone permission.",
                requiredPermissions = missingCallPerms,
                supportsAppSettings = missingCallPerms.isNotEmpty()
            ),
            CapabilityStatus(
                id = "cap_clock",
                title = "System Clock",
                available = hasClockApp,
                statusBadge = if (hasClockApp) "Available" else "Not found",
                detail = if (hasClockApp) "System alarm & timer app detected" else "No system Clock handler found",
                fallbackNote = "Fallback: Saves an in-app timed reminder when no Clock app handles alarms.",
                supportsAppSettings = !hasClockApp
            ),
            CapabilityStatus(
                id = "cap_third_party",
                title = "Third-Party Apps",
                available = hasWhatsApp || hasYouTube,
                statusBadge = if (hasWhatsApp && hasYouTube) "Installed" else if (hasWhatsApp || hasYouTube) "Partial" else "Web fallback",
                detail = "WhatsApp: ${if (hasWhatsApp) "Installed" else "Web fallback"} • YouTube: ${if (hasYouTube) "Installed" else "Web fallback"}",
                fallbackNote = "Fallback: Automatically opens secure HTTPS deep links in browser if an app is not installed."
            ),
            CapabilityStatus(
                id = "cap_android_os",
                title = "Android OS Restrictions",
                available = true,
                statusBadge = "API ${Build.VERSION.SDK_INT}",
                detail = "Running Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                fallbackNote = "Clipboard access is user-triggered on Android 13+; background location is disabled for privacy.",
                supportsAppSettings = true
            )
        )
    }
}
