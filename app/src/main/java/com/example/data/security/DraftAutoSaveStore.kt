package com.example.data.security

import android.content.Context

/**
 * Ultra-lightweight auto-save store for unsaved text drafts across screens so
 * unexpected closes, OS kills, or orientation changes never discard user typing.
 */
class DraftAutoSaveStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("nehastyle_autosave_drafts", Context.MODE_PRIVATE)

    fun readDraft(key: String): String {
        return runCatching { prefs.getString(key, "").orEmpty() }.getOrDefault("")
    }

    fun saveDraft(key: String, value: String) {
        runCatching {
            if (value.isEmpty()) {
                prefs.edit().remove(key).apply()
            } else {
                prefs.edit().putString(key, value.take(10_000)).apply()
            }
        }
    }

    fun clearDraft(key: String) {
        runCatching { prefs.edit().remove(key).apply() }
    }

    companion object {
        const val KEY_CHAT_INPUT = "draft_chat_input"
        const val KEY_VOICE_NOTE_TITLE = "draft_voice_note_title"
        const val KEY_VOICE_NOTE_BODY = "draft_voice_note_body"
        const val KEY_DOC_QUESTION = "draft_doc_question"
        const val KEY_WORKBENCH_CODE = "draft_workbench_code"
        const val KEY_CREATOR_TOPIC = "draft_creator_topic"
        const val KEY_HACKER_LAB_NOTES = "draft_hacker_lab_notes"
    }
}
