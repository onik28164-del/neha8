package com.example.data.remote.firestore

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    USER,
    ADMIN,
    OWNER;

    companion object {
        fun safeParse(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: USER
    }
}

enum class AccountStatus {
    ACTIVE,
    SUSPENDED;

    companion object {
        fun safeParse(raw: String?): AccountStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM;

    companion object {
        fun safeParse(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DARK
    }
}

enum class TodoPriority {
    LOW,
    MEDIUM,
    HIGH;

    companion object {
        fun safeParse(raw: String?): TodoPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class StudioType {
    IMAGE,
    VIDEO,
    CODE,
    TEXT;

    companion object {
        fun safeParse(raw: String?): StudioType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CODE
    }
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = "USER",
    val status: String = "ACTIVE",
    val preferredTheme: String = "DARK",
    val preferredLanguage: String = "Auto-Detect",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("displayName", displayName.take(100).ifBlank { "Nehastyle User" })
        put("email", email.take(200))
        photoUrl?.takeIf { it.isNotBlank() }?.let { put("photoUrl", it.take(500)) }
        put("role", UserRole.safeParse(role).name)
        put("status", AccountStatus.safeParse(status).name)
        put("preferredTheme", AppThemeMode.safeParse(preferredTheme).name)
        put("preferredLanguage", preferredLanguage.take(40).ifBlank { "Auto-Detect" })
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CloudMemory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "FACT",
    val content: String = "",
    val source: String = "Chat",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "category" to normalizeCategory(category),
        "content" to content.trim().take(2000),
        "source" to source.trim().take(100).ifBlank { "Chat" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        private val allowedCategories = setOf("PREFERENCE", "FACT", "PERSON", "GOAL", "NOTE")
        fun normalizeCategory(raw: String): String =
            raw.trim().uppercase().takeIf { it in allowedCategories } ?: "FACT"
    }
}

@Keep
@IgnoreExtraProperties
data class CloudTodoTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String? = null,
    val priority: String = "MEDIUM",
    val dueLabel: String? = null,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("title", title.trim().take(200))
        notes?.trim()?.takeIf { it.isNotBlank() }?.let { put("notes", it.take(1000)) }
        put("priority", TodoPriority.safeParse(priority).name)
        dueLabel?.trim()?.takeIf { it.isNotBlank() }?.let { put("dueLabel", it.take(64)) }
        put("completed", completed)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CloudWorkflow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val triggerPhrase: String = "",
    val triggerType: String = "VOICE", // VOICE | SCHEDULE | APP_EVENT | MANUAL
    val actionSteps: String = "",
    val enabled: Boolean = true,
    val requireConfirmation: Boolean = true,
    val runCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "name" to name.trim().take(120).ifBlank { "Workflow" },
        "triggerPhrase" to triggerPhrase.trim().take(200).ifBlank { "Manual trigger" },
        "triggerType" to normalizeTriggerType(triggerType),
        "actionSteps" to actionSteps.trim().take(2000).ifBlank { "Run action" },
        "enabled" to enabled,
        "requireConfirmation" to requireConfirmation,
        "runCount" to runCount.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        private val allowedTypes = setOf("VOICE", "SCHEDULE", "APP_EVENT", "MANUAL")
        fun normalizeTriggerType(raw: String): String =
            raw.trim().uppercase().takeIf { it in allowedTypes } ?: "VOICE"
    }
}

@Keep
@IgnoreExtraProperties
data class CloudStudioHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studioType: String = "CODE",
    val prompt: String = "",
    val resultSummary: String = "",
    val modelUsed: String = "gemini-3.8-flash",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "studioType" to StudioType.safeParse(studioType).name,
        "prompt" to prompt.trim().take(4000).ifBlank { "Studio generation" },
        "resultSummary" to resultSummary.trim().take(8000),
        "modelUsed" to modelUsed.trim().take(120).ifBlank { "gemini-3.8-flash" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudBackupSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val memoriesCount: Long = 0L,
    val todosCount: Long = 0L,
    val workflowsCount: Long = 0L,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "label" to label.trim().take(120).ifBlank { "Cloud Snapshot" },
        "memoriesCount" to memoriesCount.coerceAtLeast(0L),
        "todosCount" to todosCount.coerceAtLeast(0L),
        "workflowsCount" to workflowsCount.coerceAtLeast(0L),
        "summary" to summary.trim().take(1000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PlatformSystemConfig(
    @DocumentId val id: String = "platform_flags",
    val updatedBy: String = "",
    val defaultAiModel: String = "gemini-3.8-flash",
    val defaultVoiceName: String = "Rachel (Female)",
    val imageStudioEnabled: Boolean = true,
    val videoStudioEnabled: Boolean = true,
    val codingStudioEnabled: Boolean = true,
    val voiceStudioEnabled: Boolean = true,
    val deviceControlEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val emergencyStopped: Boolean = false,
    val maxRequestsPerMinute: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "updatedBy" to updatedBy.take(128).ifBlank { "system" },
        "defaultAiModel" to defaultAiModel.take(120).ifBlank { "gemini-3.8-flash" },
        "defaultVoiceName" to defaultVoiceName.take(120).ifBlank { "Rachel (Female)" },
        "imageStudioEnabled" to imageStudioEnabled,
        "videoStudioEnabled" to videoStudioEnabled,
        "codingStudioEnabled" to codingStudioEnabled,
        "voiceStudioEnabled" to voiceStudioEnabled,
        "deviceControlEnabled" to deviceControlEnabled,
        "maintenanceMode" to maintenanceMode,
        "emergencyStopped" to emergencyStopped,
        "maxRequestsPerMinute" to maxRequestsPerMinute.coerceIn(1L, 1000L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudAuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorEmail: String = "",
    val eventType: String = "AI_USAGE",
    val severity: String = "INFO",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "actorEmail" to actorEmail.take(200).ifBlank { "user@nehastyle.app" },
        "eventType" to normalizeEventType(eventType),
        "severity" to normalizeSeverity(severity),
        "details" to details.trim().take(2000).ifBlank { "Event logged" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        private val allowedTypes = setOf("AUTH", "ADMIN", "AI_USAGE", "AUTOMATION", "ERROR", "SECURITY", "BACKUP")
        private val allowedSeverity = setOf("INFO", "WARN", "ERROR", "CRITICAL")
        fun normalizeEventType(raw: String): String =
            raw.trim().uppercase().takeIf { it in allowedTypes } ?: "AI_USAGE"
        fun normalizeSeverity(raw: String): String =
            raw.trim().uppercase().takeIf { it in allowedSeverity } ?: "INFO"
    }
}
