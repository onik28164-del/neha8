package com.example.automation

import android.app.KeyguardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings

data class SecurityCheckItem(
    val title: String,
    val status: String,
    val isHealthy: Boolean,
    val recommendation: String
)

object DeviceSecurityAuditor {
    fun runAudit(context: Context): List<SecurityCheckItem> {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceSecure = keyguard?.isDeviceSecure ?: false

        val adbEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(activeNetwork)
        val hasVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH
        } else {
            "Legacy"
        }

        return listOf(
            SecurityCheckItem(
                title = "Screen Lock & Biometric Guard",
                status = if (isDeviceSecure) "Protected (PIN/Pattern/Biometric active)" else "Unprotected",
                isHealthy = isDeviceSecure,
                recommendation = if (isDeviceSecure) {
                    "Device lock screen encryption is active."
                } else {
                    "Enable a PIN, pattern, or biometric lock in Android Security Settings."
                }
            ),
            SecurityCheckItem(
                title = "USB Debugging (ADB) Exposure",
                status = if (adbEnabled) "Enabled" else "Disabled",
                isHealthy = !adbEnabled,
                recommendation = if (adbEnabled) {
                    "Disable USB Debugging when not actively developing to prevent physical juice-jacking risks."
                } else {
                    "ADB debugging is turned off."
                }
            ),
            SecurityCheckItem(
                title = "Android OS & Security Patch",
                status = "Android ${Build.VERSION.RELEASE} (Patch: $securityPatch)",
                isHealthy = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                recommendation = "Keep system security updates current to mitigate known CVEs."
            ),
            SecurityCheckItem(
                title = "Network & VPN Tunnel",
                status = when {
                    hasVpn -> "Encrypted VPN Active"
                    hasInternet -> "Standard Network (No VPN)"
                    else -> "Offline"
                },
                isHealthy = hasVpn || !hasInternet,
                recommendation = if (hasVpn) {
                    "Traffic is routed through an active VPN interface."
                } else {
                    "Consider using a trusted VPN when connected to public Wi-Fi hotspots."
                }
            )
        )
    }
}
