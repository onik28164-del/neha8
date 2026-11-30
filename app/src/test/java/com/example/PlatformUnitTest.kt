package com.example

import com.example.data.remote.firestore.AccountStatus
import com.example.data.remote.firestore.AiRateLimiter
import com.example.data.remote.firestore.AppThemeMode
import com.example.data.remote.firestore.CloudBackupSnapshot
import com.example.data.remote.firestore.CloudMemory
import com.example.data.remote.firestore.CloudStudioHistory
import com.example.data.remote.firestore.CloudTodoTask
import com.example.data.remote.firestore.CloudUserProfile
import com.example.data.remote.firestore.CloudWorkflow
import com.example.data.remote.firestore.GoogleAuthManager
import com.example.data.remote.firestore.PlatformSystemConfig
import com.example.data.remote.firestore.StudioType
import com.example.data.remote.firestore.TodoPriority
import com.example.data.remote.firestore.UserRole
import com.example.data.security.DefaultVoices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformUnitTest {

    @Test
    fun normalizeGeminiModelId_upgradesDeprecatedAndDefaults() {
        assertEquals(
            DefaultVoices.DEFAULT_GEMINI_MODEL,
            DefaultVoices.normalizeGeminiModelId(null)
        )
        assertEquals(
            DefaultVoices.DEFAULT_GEMINI_MODEL,
            DefaultVoices.normalizeGeminiModelId("  ")
        )
        assertEquals(
            DefaultVoices.DEFAULT_GEMINI_MODEL,
            DefaultVoices.normalizeGeminiModelId("models/gemini-2.5-flash-lite")
        )
        assertEquals(
            DefaultVoices.DEFAULT_GEMINI_MODEL,
            DefaultVoices.normalizeGeminiModelId("gemini-2.5-flash-lite")
        )
        assertEquals(
            "gemini-2.5-pro",
            DefaultVoices.normalizeGeminiModelId("gemini-2.5-pro")
        )
    }

    @Test
    fun defaultVoices_containsMaleAndFemalePresets() {
        assertTrue(DefaultVoices.presets.any { it.gender.equals("Male", ignoreCase = true) })
        assertTrue(DefaultVoices.presets.any { it.gender.equals("Female", ignoreCase = true) })
    }

    @Test
    fun googleAuthManager_enforcesVerifiedOwnerEmail() {
        assertTrue(GoogleAuthManager.isOwnerEmail("onik28164@gmail.com", isVerified = true))
        assertTrue(GoogleAuthManager.isOwnerEmail("ONIK28164@GMAIL.COM", isVerified = true))
        assertFalse(GoogleAuthManager.isOwnerEmail("onik28164@gmail.com", isVerified = false))
        assertFalse(GoogleAuthManager.isOwnerEmail("someone.else@gmail.com", isVerified = true))
        assertFalse(GoogleAuthManager.isOwnerEmail(null, isVerified = true))
    }

    @Test
    fun firestoreEnums_safeParseFallbacks() {
        assertEquals(UserRole.OWNER, UserRole.safeParse("owner"))
        assertEquals(UserRole.ADMIN, UserRole.safeParse("ADMIN"))
        assertEquals(UserRole.USER, UserRole.safeParse("unknown"))

        assertEquals(AccountStatus.SUSPENDED, AccountStatus.safeParse("suspended"))
        assertEquals(AccountStatus.ACTIVE, AccountStatus.safeParse(null))

        assertEquals(AppThemeMode.LIGHT, AppThemeMode.safeParse("light"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.safeParse("SYSTEM"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.safeParse("invalid"))

        assertEquals(TodoPriority.HIGH, TodoPriority.safeParse("high"))
        assertEquals(TodoPriority.MEDIUM, TodoPriority.safeParse("other"))

        assertEquals(StudioType.VIDEO, StudioType.safeParse("video"))
        assertEquals(StudioType.CODE, StudioType.safeParse("unknown"))
    }

    @Test
    fun firestoreModels_produceRulesCompliantMaps() {
        val wfMap = CloudWorkflow(
            userId = "u1",
            name = "   ",
            triggerPhrase = "",
            triggerType = "unknown",
            actionSteps = "  "
        ).toCreateMap()
        assertEquals("Workflow", wfMap["name"])
        assertEquals("Manual trigger", wfMap["triggerPhrase"])
        assertEquals("VOICE", wfMap["triggerType"])
        assertEquals("Run action", wfMap["actionSteps"])

        val memMap = CloudMemory(
            userId = "u1",
            category = "invalid",
            content = "Likes morning summaries",
            source = ""
        ).toCreateMap()
        assertEquals("FACT", memMap["category"])
        assertEquals("Chat", memMap["source"])

        val todoMap = CloudTodoTask(
            userId = "u1",
            title = "Ship update",
            notes = "   ",
            priority = "high",
            dueLabel = ""
        ).toCreateMap()
        assertFalse(todoMap.containsKey("notes"))
        assertFalse(todoMap.containsKey("dueLabel"))
        assertEquals("HIGH", todoMap["priority"])

        val backupMap = CloudBackupSnapshot(
            userId = "u1",
            label = " ",
            memoriesCount = -2,
            todosCount = 3,
            workflowsCount = 1
        ).toCreateMap()
        assertEquals("Cloud Snapshot", backupMap["label"])
        assertEquals(0L, backupMap["memoriesCount"])

        val studioMap = CloudStudioHistory(
            userId = "u1",
            studioType = "IMAGE",
            prompt = "",
            modelUsed = ""
        ).toCreateMap()
        assertEquals("Studio generation", studioMap["prompt"])
        assertEquals("gemini-3.8-flash", studioMap["modelUsed"])

        val profileMap = CloudUserProfile(
            userId = "u1",
            displayName = "",
            email = "u1@example.com",
            preferredTheme = "LIGHT",
            preferredLanguage = ""
        ).toCreateMap()
        assertEquals("Nehastyle User", profileMap["displayName"])
        assertEquals("LIGHT", profileMap["preferredTheme"])
        assertEquals("Auto-Detect", profileMap["preferredLanguage"])

        val sysMap = PlatformSystemConfig(maxRequestsPerMinute = 99999L).toCreateMap()
        assertEquals(1000L, sysMap["maxRequestsPerMinute"])
    }

    @Test
    fun aiRateLimiter_enforcesPerMinuteLimit() {
        assertTrue(AiRateLimiter.checkAndRecord(2))
        assertTrue(AiRateLimiter.checkAndRecord(2))
        assertFalse(AiRateLimiter.checkAndRecord(2))
        assertTrue(AiRateLimiter.checkAndRecord(10))
    }
}
