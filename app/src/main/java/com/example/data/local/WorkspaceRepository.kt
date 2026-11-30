package com.example.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class WorkspaceRepository(
    private val macroDao: VoiceMacroDao,
    private val reminderDao: SmartReminderDao,
    private val voiceNoteDao: VoiceNoteDao,
    private val journalDao: TradingJournalDao,
    private val watchlistDao: WatchlistNoteDao,
    private val templateDao: PromptTemplateDao,
    private val verificationDao: VerificationCheckDao? = null
) {
    val macrosFlow: Flow<List<VoiceMacroEntity>> = macroDao.observeAll()
    val remindersFlow: Flow<List<SmartReminderEntity>> = reminderDao.observeAll()
    val voiceNotesFlow: Flow<List<VoiceNoteEntity>> = voiceNoteDao.observeAll()
    val tradingJournalFlow: Flow<List<TradingJournalEntity>> = journalDao.observeAll()
    val watchlistNotesFlow: Flow<List<WatchlistNoteEntity>> = watchlistDao.observeAll()
    val promptTemplatesFlow: Flow<List<PromptTemplateEntity>> = templateDao.observeAll()
    val verificationChecksFlow: Flow<List<VerificationCheckEntity>> =
        verificationDao?.observeAll() ?: emptyFlow()

    suspend fun ensureDefaultsSeeded() {
        if (macroDao.getAll().isEmpty()) {
            macroDao.insert(
                VoiceMacroEntity(
                    name = "Morning Brief",
                    triggerPhrase = "morning brief",
                    stepsText = "Check today's active reminders\nReview watchlist focus tickers\nPlay energetic focus music on YouTube"
                )
            )
            macroDao.insert(
                VoiceMacroEntity(
                    name = "Focus Coding Mode",
                    triggerPhrase = "focus mode",
                    stepsText = "Enable Private No-Memory check\nSet 25-minute Pomodoro timer\nSummarize pending action items"
                )
            )
        }
        if (templateDao.count() == 0) {
            templateDao.insert(
                PromptTemplateEntity(
                    title = "Viral Reel / Short Script",
                    category = "Creator",
                    templateBody = "Write a 45-second high-retention short script on [TOPIC] with a 3-second pattern-interrupt hook, 3 crisp value beats, and a strong CTA."
                )
            )
            templateDao.insert(
                PromptTemplateEntity(
                    title = "Android Crash Stacktrace Fix",
                    category = "Debug",
                    templateBody = "Analyze this Android/Kotlin stacktrace, pinpoint the exact root cause, explain why it happens, and provide the minimal clean Jetpack Compose/Kotlin fix."
                )
            )
            templateDao.insert(
                PromptTemplateEntity(
                    title = "PR & Architecture Review",
                    category = "Coding",
                    templateBody = "Review this code snippet for edge cases, concurrency leaks, memory pressure, and readability improvements."
                )
            )
        }
    }

    suspend fun getAllMacros(): List<VoiceMacroEntity> = macroDao.getAll()
    suspend fun getPendingReminders(): List<SmartReminderEntity> = reminderDao.getPending()

    suspend fun saveMacro(name: String, triggerPhrase: String, stepsText: String) {
        macroDao.insert(
            VoiceMacroEntity(
                name = name.trim(),
                triggerPhrase = triggerPhrase.trim().lowercase(),
                stepsText = stepsText.trim()
            )
        )
    }

    suspend fun markMacroRun(macro: VoiceMacroEntity) {
        macroDao.update(macro.copy(lastRunAt = System.currentTimeMillis()))
    }

    suspend fun deleteMacro(id: Long) = macroDao.deleteById(id)

    suspend fun addReminder(
        title: String,
        triggerType: String,
        triggerValue: String,
        latitude: Double? = null,
        longitude: Double? = null
    ) {
        reminderDao.insert(
            SmartReminderEntity(
                title = title.trim(),
                triggerType = triggerType,
                triggerValue = triggerValue.trim(),
                latitude = latitude,
                longitude = longitude
            )
        )
    }

    suspend fun toggleReminderComplete(reminder: SmartReminderEntity) {
        reminderDao.update(reminder.copy(isCompleted = !reminder.isCompleted))
    }

    suspend fun deleteReminder(id: Long) = reminderDao.deleteById(id)

    suspend fun saveVoiceNote(
        title: String,
        rawTranscript: String,
        structuredSummary: String,
        actionItems: String,
        tags: String
    ) {
        voiceNoteDao.insert(
            VoiceNoteEntity(
                title = title.trim().ifBlank { "Voice Note" },
                rawTranscript = rawTranscript.trim(),
                structuredSummary = structuredSummary.trim(),
                actionItems = actionItems.trim(),
                tags = tags.trim().ifBlank { "General" }
            )
        )
    }

    suspend fun deleteVoiceNote(id: Long) = voiceNoteDao.deleteById(id)

    suspend fun saveJournalEntry(entry: TradingJournalEntity) {
        journalDao.insert(entry)
    }

    suspend fun updateJournalEntry(entry: TradingJournalEntity) {
        journalDao.update(entry)
    }

    suspend fun deleteJournalEntry(id: Long) = journalDao.deleteById(id)

    suspend fun saveWatchlistNote(symbol: String, note: String, targetPriceUsd: Double?) {
        watchlistDao.upsert(
            WatchlistNoteEntity(
                symbol = symbol.trim().uppercase(),
                note = note.trim(),
                targetPriceUsd = targetPriceUsd
            )
        )
    }

    suspend fun deleteWatchlistNote(symbol: String) = watchlistDao.deleteBySymbol(symbol)

    suspend fun saveTemplate(title: String, category: String, templateBody: String) {
        templateDao.insert(
            PromptTemplateEntity(
                title = title.trim(),
                category = category.trim().ifBlank { "Creator" },
                templateBody = templateBody.trim()
            )
        )
    }

    suspend fun deleteTemplate(id: Long) = templateDao.deleteById(id)

    suspend fun saveVerificationCheck(entity: VerificationCheckEntity): Long {
        return verificationDao?.insert(entity) ?: 0L
    }

    suspend fun deleteVerificationCheck(id: Long) {
        verificationDao?.deleteById(id)
    }

    suspend fun clearVerificationChecks() {
        verificationDao?.clearAll()
    }
}
