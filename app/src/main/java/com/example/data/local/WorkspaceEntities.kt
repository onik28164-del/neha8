package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "voice_macros")
data class VoiceMacroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerPhrase: String,
    val stepsText: String, // newline-separated workflow steps
    val lastRunAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "smart_reminders")
data class SmartReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val triggerType: String, // TIME | LOCATION | ACTIVITY
    val triggerValue: String, // e.g., "08:30 AM", "Office", "Workout"
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int = 250,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "voice_notes")
data class VoiceNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val rawTranscript: String,
    val structuredSummary: String,
    val actionItems: String, // newline-separated action items
    val tags: String = "General",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trading_journal")
data class TradingJournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val setupNotes: String,
    val mistakes: String = "",
    val emotionTag: String = "Disciplined", // Disciplined | Calm | FOMO | Hesitant | Overconfident
    val riskPercent: Double = 1.0,
    val plannedRr: Double = 2.0,
    val aiReflection: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watchlist_notes")
data class WatchlistNoteEntity(
    @PrimaryKey val symbol: String,
    val note: String,
    val targetPriceUsd: Double? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "prompt_templates")
data class PromptTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // Creator | Coding | Debug | Productivity
    val templateBody: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "verification_checks")
data class VerificationCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inputContent: String,
    val category: String, // Auto | Claim | Link / URL | Message / Offer | Key / Source
    val verdict: String, // REAL | LIKELY_FAKE | UNVERIFIED
    val confidenceLabel: String, // High | Medium | Low
    val detectedType: String,
    val redFlagsText: String, // newline-separated
    val positiveSignalsText: String, // newline-separated
    val reasoning: String,
    val nextStep: String,
    val disclaimer: String,
    val checkedAt: Long = System.currentTimeMillis()
)
