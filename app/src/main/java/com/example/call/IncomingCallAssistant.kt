package com.example.call

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.security.ApiSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class IncomingCallEvent(
    val callerName: String,
    val maskedNumber: String,
    val announcementText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSimulated: Boolean = false
)

object IncomingCallStateHolder {
    private val _activeCall = MutableStateFlow<IncomingCallEvent?>(null)
    val activeCall: StateFlow<IncomingCallEvent?> = _activeCall.asStateFlow()

    fun emitIncomingCall(event: IncomingCallEvent) {
        _activeCall.value = event
    }

    fun clear() {
        _activeCall.value = null
    }

    fun answerCall(context: Context): Result<String> {
        val current = _activeCall.value
        if (current?.isSimulated == true) {
            clear()
            return Result.success("Simulated incoming call from ${current.callerName} answered.")
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return Result.failure(IllegalStateException("Programmatic answering requires Android 8.0+."))
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) != PackageManager.PERMISSION_GRANTED) {
            return Result.failure(IllegalStateException("ANSWER_PHONE_CALLS permission is required."))
        }
        return try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            @Suppress("DEPRECATION")
            telecom.acceptRingingCall()
            clear()
            Result.success("Call answered.")
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Device restricted automatic call answer."))
        }
    }

    fun declineCall(context: Context): Result<String> {
        val current = _activeCall.value
        if (current?.isSimulated == true) {
            clear()
            return Result.success("Call from ${current.callerName} left unanswered/declined.")
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            clear()
            return Result.failure(IllegalStateException("Programmatic call decline requires Android 9.0+."))
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) != PackageManager.PERMISSION_GRANTED) {
            clear()
            return Result.failure(IllegalStateException("ANSWER_PHONE_CALLS permission is required."))
        }
        return try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            @Suppress("DEPRECATION")
            telecom.endCall()
            clear()
            Result.success("Call declined.")
        } catch (e: Exception) {
            clear()
            Result.failure(IllegalStateException(e.localizedMessage ?: "Could not decline call programmatically."))
        }
    }
}

class IncomingCallReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)

        if (state == TelephonyManager.EXTRA_STATE_IDLE || state == TelephonyManager.EXTRA_STATE_OFFHOOK) {
            IncomingCallStateHolder.clear()
            return
        }

        if (state != TelephonyManager.EXTRA_STATE_RINGING) return

        @Suppress("DEPRECATION")
        val rawNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER).orEmpty()

        val pendingResult = goAsync()
        scope.launch {
            try {
                val repo = ApiSettingsRepository(context.applicationContext)
                val prefs = repo.getPreferencesSnapshot()
                if (!prefs.incomingCallAssistantEnabled) return@launch

                val callerName = resolveCallerName(context, rawNumber)
                val masked = if (rawNumber.length >= 4) "•••• ${rawNumber.takeLast(4)}" else "Unknown number"
                val announcement = "Incoming call from $callerName. Would you like to answer?"

                IncomingCallStateHolder.emitIncomingCall(
                    IncomingCallEvent(
                        callerName = callerName,
                        maskedNumber = masked,
                        announcementText = announcement,
                        isSimulated = false
                    )
                )
                postNotification(context, callerName, announcement)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun resolveCallerName(context: Context, number: String): String {
        if (number.isBlank()) return "Unknown Caller"
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return "Caller ($number)"
        }
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "Unknown Caller"
        } catch (_: Exception) {
            "Unknown Caller"
        }
    }

    private fun postNotification(context: Context, callerName: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "nehastyle_incoming_call"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Incoming Call Assistant",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Announces incoming callers when privacy opt-in is enabled"
            }
            nm.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Incoming Call: $callerName")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(7001, notification)
    }
}
