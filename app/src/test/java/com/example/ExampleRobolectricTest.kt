package com.example

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.firestore.AppThemeMode
import com.example.data.security.ApiSettingsRepository
import com.example.ui.components.FormattedMessageText
import com.example.ui.screens.ModulesHubScreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NehastyleTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun readStringFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Nehastyle AI", appName)
    }

    @Test
    fun apiSettingsRepository_persistsThemeVolumeAndFlags() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ApiSettingsRepository(context)
        repo.updatePreferences { prefs ->
            prefs.copy(
                themeMode = AppThemeMode.LIGHT,
                voiceVolume = 0.65f,
                notificationsEnabled = false,
                smartKeyboardHelperEnabled = false,
                autoSaveMemories = false,
                injectMemories = false
            )
        }
        val saved = repo.getPreferencesSnapshot()
        assertEquals(AppThemeMode.LIGHT, saved.themeMode)
        assertEquals(0.65f, saved.voiceVolume, 0.01f)
        assertFalse(saved.notificationsEnabled)
        assertFalse(saved.smartKeyboardHelperEnabled)
        assertFalse(saved.autoSaveMemories)
        assertFalse(saved.injectMemories)
    }

    @Test
    fun modulesHub_showsStudiosAndHidesAdminForStandardUser() {
        composeRule.setContent {
            NehastyleTheme(themeMode = AppThemeMode.DARK) {
                ModulesHubScreen(
                    onOpenStockMarket = {},
                    onOpenCyberSecurity = {},
                    onOpenPhotoVision = {},
                    onOpenCallAndDevice = {},
                    onOpenSmartRoutines = {},
                    onOpenProductivityNotes = {},
                    onOpenTradingTools = {},
                    onOpenWorkbench = {},
                    onOpenApiSettings = {},
                    isAdmin = false
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("module_image_studio").assertIsDisplayed()
        composeRule.onNodeWithTag("module_video_studio").assertIsDisplayed()
        composeRule.onNodeWithTag("module_coding_studio").assertIsDisplayed()
        composeRule.onNodeWithTag("module_text_helper").assertIsDisplayed()
        composeRule.onNodeWithTag("module_admin_panel").assertDoesNotExist()
    }

    @Test
    fun modulesHub_showsAdminTileForAdminUser() {
        composeRule.setContent {
            NehastyleTheme(themeMode = AppThemeMode.LIGHT) {
                ModulesHubScreen(
                    onOpenStockMarket = {},
                    onOpenCyberSecurity = {},
                    onOpenPhotoVision = {},
                    onOpenCallAndDevice = {},
                    onOpenSmartRoutines = {},
                    onOpenProductivityNotes = {},
                    onOpenTradingTools = {},
                    onOpenWorkbench = {},
                    onOpenApiSettings = {},
                    isAdmin = true
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("module_admin_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("module_image_studio").assertIsDisplayed()
    }

    @Test
    fun nehastyleTheme_switchesDarkAndLightPaletteFlags() {
        var observedDark: Boolean? = null
        composeRule.setContent {
            NehastyleTheme(themeMode = AppThemeMode.LIGHT) {
                observedDark = LocalIsDarkTheme.current
                FormattedMessageText(text = "**Nehastyle AI** `ready` — বাংলা & English")
                Text("ThemeCheck")
            }
        }
        composeRule.waitForIdle()
        assertEquals(false, observedDark)
    }

    @Test
    fun nehastyleTheme_darkModeSetsTrueFlag() {
        var observedDark: Boolean? = null
        composeRule.setContent {
            NehastyleTheme(themeMode = AppThemeMode.DARK) {
                observedDark = LocalIsDarkTheme.current
                Text("DarkThemeCheck")
            }
        }
        composeRule.waitForIdle()
        assertTrue(observedDark == true)
    }
}
