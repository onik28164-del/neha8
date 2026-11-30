package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import com.example.ui.theme.Apps
import com.example.ui.theme.Code
import com.example.ui.theme.GraphicEq
import com.example.ui.theme.Key
import com.example.ui.theme.Lightbulb
import com.example.ui.theme.Memory
import androidx.compose.material.icons.filled.PlayArrow
import com.example.ui.theme.Psychology
import com.example.ui.theme.RecordVoiceOver
import com.example.ui.theme.Save
import com.example.ui.theme.Security
import com.example.ui.theme.Verified
import com.example.ui.theme.Visibility
import com.example.ui.theme.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import com.example.ui.theme.ExpandLess
import com.example.ui.theme.ExpandMore
import com.example.ui.theme.Hub
import com.example.ui.theme.Language
import com.example.ui.theme.Link
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.security.ChatLanguage
import com.example.data.security.DefaultVoices
import com.example.data.security.VoiceLanguage
import com.example.ui.components.ApiDirectoryLinksCard
import com.example.ui.components.ApiExternalLinkPill
import com.example.ui.components.InlineApiLinkRow
import com.example.ui.components.LanguageSettings
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.components.OfficialApiLinks
import com.example.ui.components.PrivacyRoutingAndSystemCard
import kotlinx.coroutines.launch
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicDeepNavy
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.data.security.AssistantPreferences
import com.example.ui.components.AccountAndSecuritySettingsCard
import com.example.ui.components.AppearanceSmartTypingAndNotificationsCard
import com.example.ui.components.StorageBackupMemoryAndAboutCard
import com.example.ui.viewmodel.PlatformViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiSettingsScreen(
    viewModel: SettingsViewModel,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onOpenHackerPage: () -> Unit = {},
    onOpenScreenGuide: () -> Unit = {},
    platformVm: PlatformViewModel? = null,
    onOpenAdminPanel: () -> Unit = {},
    onOpenTextHelper: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val userProfile = platformVm?.userProfile?.collectAsStateWithLifecycle()?.value
    val backups = platformVm?.backups?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val auditLogs = platformVm?.auditLogs?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val cloudMemories = platformVm?.cloudMemories?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val isAdmin = platformVm?.isCurrentUserAdmin() == true
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val onLinkError: (String) -> Unit = { err ->
        coroutineScope.launch { snackbarHostState.showSnackbar(err) }
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = All, 1 = Language, 2 = APIs, 3 = System, 4 = Account
    var showElevenLabsKey by remember { mutableStateOf(false) }
    var showVoiceId by remember { mutableStateOf(true) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showAdvancedLanguage by remember { mutableStateOf(false) }

    var voiceMenuExpanded by remember { mutableStateOf(false) }
    var elevenLabsModelMenuExpanded by remember { mutableStateOf(false) }
    var geminiModelMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WallpaperScreenScrim)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                NehastyleBrandHeader(
                    subtitle = "Settings & APIs",
                    showBackButton = showBackButton,
                    onBackClick = onBack,
                    showApiSettingsButton = false
                )

                // High-contrast Segmented Navigation Bar: All / Language / APIs / System
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CosmicDeepNavy.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("All", "Voice", "APIs", "System", "Account").forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Surface(
                                onClick = { selectedTab = idx },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) RosePrimary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_tab_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) Color.White else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // At-a-Glance Status Strip + Direct Hacker Page Pill (FlowRow avoids crowding)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsQuickStatusChip(
                        label = prefs.primaryLanguage.englishLabel,
                        isOk = true,
                        onClick = { selectedTab = 1 }
                    )
                    SettingsQuickStatusChip(
                        label = if (state.geminiConnected) "Gemini Ready" else "Gemini Key",
                        isOk = state.geminiConnected,
                        onClick = { selectedTab = 2 }
                    )
                    SettingsQuickStatusChip(
                        label = if (state.elevenLabsConnected) "Voice Ready" else "Voice Key",
                        isOk = state.elevenLabsConnected,
                        onClick = { selectedTab = 2 }
                    )
                    Surface(
                        onClick = onOpenHackerPage,
                        shape = RoundedCornerShape(12.dp),
                        color = RosePrimary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_hacker_quick_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Code,
                                contentDescription = "Open Hacker Page",
                                tint = CoralAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Hacker",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CoralAccent,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Account & Security Overview (All or Account tab)
                if (selectedTab == 0 || selectedTab == 4) {
                    SettingsSectionHeader(
                        icon = Icons.Filled.Security,
                        title = "Account, Profile & Admin",
                        subtitle = "Google identity, role access, export & sign out"
                    )
                    AccountAndSecuritySettingsCard(
                        userProfile = userProfile,
                        isAdmin = isAdmin,
                        auditLogsCount = auditLogs.size,
                        onOpenAdminPanel = onOpenAdminPanel,
                        onExportJson = { platformVm?.buildFullDataExportJson() ?: "{}" },
                        onSignOut = onSignOut,
                        onNotice = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } }
                    )
                }

                // Quick Controls Strip (All tab) for Model, Voice Profile, and Language
                if (selectedTab == 0) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CosmicCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_quick_controls_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Quick Controls",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MintSoft
                            )

                            Text(
                                text = "Gemini Model",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DefaultVoices.geminiModelOptions.take(3).forEach { opt ->
                                    val selected = state.geminiModelId.equals(opt.modelId, ignoreCase = true) ||
                                        state.geminiModelId.removePrefix("models/").equals(opt.modelId.removePrefix("models/"), ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.selectGeminiModel(opt.modelId) },
                                        label = {
                                            Text(
                                                text = "${opt.title} (${opt.tierLabel})",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("quick_model_${opt.modelId}")
                                    )
                                }
                            }

                            Text(
                                text = "Voice Profile & Language",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val isMaleSelected = state.availableVoices.firstOrNull {
                                    it.voiceId == state.elevenLabsVoiceId
                                }?.gender.equals("Male", ignoreCase = true) ||
                                    state.elevenLabsVoiceName.contains("Male", ignoreCase = true)

                                FilterChip(
                                    selected = isMaleSelected,
                                    onClick = { viewModel.selectQuickVoiceProfile(male = true) },
                                    label = { Text("Male Voice (Calm)") },
                                    modifier = Modifier.testTag("quick_voice_male")
                                )
                                FilterChip(
                                    selected = !isMaleSelected,
                                    onClick = { viewModel.selectQuickVoiceProfile(male = false) },
                                    label = { Text("Female Voice (Warm)") },
                                    modifier = Modifier.testTag("quick_voice_female")
                                )

                                listOf(
                                    com.example.data.security.PrimaryLanguage.AUTO to "Auto",
                                    com.example.data.security.PrimaryLanguage.ENGLISH to "English",
                                    com.example.data.security.PrimaryLanguage.BENGALI to "Bengali",
                                    com.example.data.security.PrimaryLanguage.HINDI to "Hindi"
                                ).forEach { (lang, shortLabel) ->
                                    FilterChip(
                                        selected = prefs.primaryLanguage == lang,
                                        onClick = { viewModel.selectPrimaryLanguage(lang, speakConfirmation = false) },
                                        label = { Text(shortLabel) },
                                        modifier = Modifier.testTag("quick_lang_${lang.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // 0. VOICE & LANGUAGE SECTION
                if (selectedTab == 0 || selectedTab == 1) {
                    SettingsSectionHeader(
                        icon = Icons.Filled.Language,
                        title = "Voice & Language",
                        subtitle = "Multilingual voice auto-detect, speed, pitch & wake controls"
                    )
                    LanguageSettings(
                        selectedLanguage = prefs.primaryLanguage,
                        onSelectLanguage = { lang -> viewModel.selectPrimaryLanguage(lang, speakConfirmation = true) },
                        onPreviewVoice = { viewModel.selectPrimaryLanguage(prefs.primaryLanguage, speakConfirmation = true) }
                    )

                    // Voice & Wake-Up Customization Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CosmicCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_wakeup_customization_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Voice & Wake-Up Customization",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Tune speech speed, vocal pitch & hands-free voice flow",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        viewModel.updateVoiceSpeed(1.0f)
                                        viewModel.updateVoicePitch(1.0f)
                                    }
                                ) {
                                    Text("Reset", color = CoralAccent)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-Detect Spoken Language",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Automatically match Bengali, English, Hindi, Malay, Arabic & all languages",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Switch(
                                    checked = prefs.autoDetectLanguage || prefs.primaryLanguage == com.example.data.security.PrimaryLanguage.AUTO,
                                    onCheckedChange = viewModel::setAutoDetectLanguage,
                                    modifier = Modifier.testTag("switch_auto_detect_language")
                                )
                            }

                            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

                            Text(
                                text = "Voice Tone Presets",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralAccent
                            )
                            val tonePresets = listOf(
                                Triple("Warm", 0.96f, 1.05f),
                                Triple("Natural", 1.00f, 1.00f),
                                Triple("Calm", 0.88f, 0.94f),
                                Triple("Crisp", 1.12f, 1.04f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tonePresets.forEach { (presetLabel, spd, ptc) ->
                                    val isPresetActive =
                                        kotlin.math.abs(prefs.voiceSpeed - spd) < 0.03f &&
                                            kotlin.math.abs(prefs.voicePitch - ptc) < 0.03f
                                    FilterChip(
                                        selected = isPresetActive,
                                        onClick = { viewModel.applyVoiceTonePreset(spd, ptc, presetLabel) },
                                        label = { Text(presetLabel) },
                                        modifier = Modifier.testTag("settings_tone_${presetLabel.lowercase()}")
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Voice Speed", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text(
                                        text = String.format("%.2fx", prefs.voiceSpeed),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MintSoft
                                    )
                                }
                                Slider(
                                    value = prefs.voiceSpeed,
                                    onValueChange = viewModel::updateVoiceSpeed,
                                    valueRange = 0.75f..1.35f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = EmeraldGlow,
                                        activeTrackColor = EmeraldGlow,
                                        inactiveTrackColor = CosmicCardBorder
                                    ),
                                    modifier = Modifier.testTag("voice_speed_slider")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Voice Pitch", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text(
                                        text = String.format("%.2fx", prefs.voicePitch),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CoralAccent
                                    )
                                }
                                Slider(
                                    value = prefs.voicePitch,
                                    onValueChange = viewModel::updateVoicePitch,
                                    valueRange = 0.80f..1.25f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = RosePrimary,
                                        activeTrackColor = RosePrimary,
                                        inactiveTrackColor = CosmicCardBorder
                                    ),
                                    modifier = Modifier.testTag("voice_pitch_slider")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Voice Output Volume", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text(
                                        text = "${(prefs.voiceVolume * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MintSoft
                                    )
                                }
                                Slider(
                                    value = prefs.voiceVolume,
                                    onValueChange = viewModel::updateVoiceVolume,
                                    valueRange = 0.1f..1.0f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = EmeraldGlow,
                                        activeTrackColor = EmeraldGlow,
                                        inactiveTrackColor = CosmicCardBorder
                                    ),
                                    modifier = Modifier.testTag("voice_volume_slider")
                                )
                            }

                            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Hands-Free Continuous Conversation", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                    Text("Automatically re-open mic after Nehastyle finishes speaking", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Switch(
                                    checked = prefs.continuousListening,
                                    onCheckedChange = viewModel::updateContinuousListening,
                                    modifier = Modifier.testTag("switch_continuous_listening")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Voice Wake Greeting", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                    Text("Speak a warm greeting when starting a live voice call", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Switch(
                                    checked = prefs.wakeGreetingEnabled,
                                    onCheckedChange = viewModel::updateWakeGreetingEnabled,
                                    modifier = Modifier.testTag("switch_wake_greeting")
                                )
                            }
                        }
                    }
                }

                // 1. AI & SPEECH APIS SECTION
                if (selectedTab == 0 || selectedTab == 2) {
                    SettingsSectionHeader(
                        icon = Icons.Filled.Key,
                        title = "AI & Speech APIs",
                        subtitle = "Separate encrypted keys for Gemini brain & ElevenLabs voice"
                    )
                }

                // 1A. ELEVENLABS SETTINGS (Separate Configuration)
                if (selectedTab == 0 || selectedTab == 2) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CosmicCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TextPrimary,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.GraphicEq,
                                            contentDescription = "ElevenLabs",
                                            tint = CosmicObsidian,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ElevenLabs Voice",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Realistic Text-to-Speech synthesis",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ApiExternalLinkPill(
                                    label = "Get Key",
                                    url = OfficialApiLinks.ELEVENLABS_API_KEYS,
                                    accentColor = RosePrimary,
                                    testTag = "elevenlabs_header_link",
                                    onOpenFailed = onLinkError
                                )
                            }

                            OutlinedTextField(
                                value = state.elevenLabsApiKey,
                                onValueChange = viewModel::updateElevenLabsKey,
                                label = { Text("ElevenLabs API Key") },
                                placeholder = { Text("Enter your ElevenLabs API Key") },
                                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = RosePrimary) },
                                trailingIcon = {
                                    IconButton(onClick = { showElevenLabsKey = !showElevenLabsKey }) {
                                        Icon(
                                            if (showElevenLabsKey) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = "Toggle key visibility"
                                        )
                                    }
                                },
                                visualTransformation = if (showElevenLabsKey) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("elevenlabs_api_key_input"),
                                colors = apiFieldColors()
                            )

                            OutlinedTextField(
                                value = state.elevenLabsVoiceId,
                                onValueChange = viewModel::updateElevenLabsVoiceId,
                                label = { Text("Voice ID") },
                                placeholder = { Text("Enter your Voice ID") },
                                leadingIcon = { Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = CoralAccent) },
                                trailingIcon = {
                                    IconButton(onClick = { showVoiceId = !showVoiceId }) {
                                        Icon(
                                            if (showVoiceId) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = "Toggle Voice ID visibility"
                                        )
                                    }
                                },
                                visualTransformation = if (showVoiceId) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("elevenlabs_voice_id_input"),
                                colors = apiFieldColors()
                            )

                            Text(
                                text = "Voice Presets & Gender Filter",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralAccent
                            )
                            val filteredVoices = remember(state.availableVoices, state.voiceGenderFilter) {
                                val list = when (state.voiceGenderFilter) {
                                    "Male" -> state.availableVoices.filter { it.gender.equals("Male", ignoreCase = true) }
                                    "Female" -> state.availableVoices.filter { it.gender.equals("Female", ignoreCase = true) }
                                    else -> state.availableVoices
                                }
                                list.ifEmpty { state.availableVoices }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("All", "Male", "Female").forEach { gender ->
                                    FilterChip(
                                        selected = state.voiceGenderFilter == gender,
                                        onClick = { viewModel.setVoiceGenderFilter(gender) },
                                        label = { Text(gender) },
                                        modifier = Modifier.testTag("voice_filter_${gender.lowercase()}")
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                filteredVoices.take(6).forEach { preset ->
                                    val selected = state.elevenLabsVoiceId == preset.voiceId
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.selectVoicePreset(preset) },
                                        label = {
                                            Text(
                                                text = preset.displayName,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Voice Selection Dropdown
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { voiceMenuExpanded = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CosmicCardBorder),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("elevenlabs_voice_dropdown")
                                    ) {
                                        Text(
                                            text = state.elevenLabsVoiceName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "Choose Voice", tint = CoralAccent)
                                    }
                                    DropdownMenu(
                                        expanded = voiceMenuExpanded,
                                        onDismissRequest = { voiceMenuExpanded = false }
                                    ) {
                                        filteredVoices.forEach { preset ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(preset.displayName)
                                                        Text(
                                                            text = "${preset.gender} • ${preset.styleTag}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextSecondary
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    viewModel.selectVoicePreset(preset)
                                                    voiceMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // ElevenLabs Model Dropdown
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { elevenLabsModelMenuExpanded = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CosmicCardBorder),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Text(
                                            text = state.elevenLabsModelId,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select TTS Model", tint = CoralAccent)
                                    }
                                    DropdownMenu(
                                        expanded = elevenLabsModelMenuExpanded,
                                        onDismissRequest = { elevenLabsModelMenuExpanded = false }
                                    ) {
                                        DefaultVoices.elevenLabsModels.forEach { model ->
                                            DropdownMenuItem(
                                                text = { Text(model) },
                                                onClick = {
                                                    viewModel.selectElevenLabsModel(model)
                                                    elevenLabsModelMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.previewElevenLabsVoice() },
                                    enabled = !state.isPreviewingVoice,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CoralAccent),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("elevenlabs_preview_btn")
                                ) {
                                    if (state.isPreviewingVoice) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CoralAccent)
                                    } else {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TextPrimary)
                                    }
                                    Spacer(Modifier.size(4.dp))
                                    Text("Preview", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                Button(
                                    onClick = { viewModel.saveAndTestElevenLabs() },
                                    enabled = !state.isTestingElevenLabs,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("elevenlabs_test_save_btn")
                                ) {
                                    if (state.isTestingElevenLabs) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                                    } else {
                                        Icon(Icons.Filled.Verified, contentDescription = null)
                                    }
                                    Spacer(Modifier.size(4.dp))
                                    Text("Save & Test", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            InlineApiLinkRow(
                                label = "Browse ElevenLabs Voice Library (Voice IDs)",
                                url = OfficialApiLinks.ELEVENLABS_VOICE_LIBRARY,
                                accentColor = CoralAccent,
                                testTag = "elevenlabs_voiceid_link",
                                onOpenFailed = onLinkError
                            )

                            InlineApiLinkRow(
                                label = "ElevenLabs API Keys Portal",
                                url = OfficialApiLinks.ELEVENLABS_API_KEYS,
                                accentColor = MintSoft,
                                testTag = "elevenlabs_apikey_link",
                                onOpenFailed = onLinkError
                            )

                            ConnectionStatusBadge(
                                isConnected = state.elevenLabsConnected,
                                statusText = if (state.elevenLabsConnected) "ElevenLabs Connected • ${state.elevenLabsStatus}" else state.elevenLabsStatus
                            )
                        }
                    }
                }

                // 1B. GOOGLE GEMINI SETTINGS (Completely Separate Configuration)
                if (selectedTab == 0 || selectedTab == 2) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CosmicCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TextPrimary,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Psychology,
                                            contentDescription = "Google Gemini",
                                            tint = Color(0xFF1A73E8),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Google Gemini AI",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Reasoning, conversation & vision brain",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ApiExternalLinkPill(
                                    label = "Get Key",
                                    url = OfficialApiLinks.GEMINI_API_KEYS,
                                    accentColor = MintSoft,
                                    testTag = "gemini_header_link",
                                    onOpenFailed = onLinkError
                                )
                            }

                            OutlinedTextField(
                                value = state.geminiApiKey,
                                onValueChange = viewModel::updateGeminiKey,
                                label = { Text("Gemini API Key") },
                                placeholder = { Text("Enter your Gemini API Key") },
                                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = MintSoft) },
                                trailingIcon = {
                                    IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                        Icon(
                                            if (showGeminiKey) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = "Toggle Gemini key visibility"
                                        )
                                    }
                                },
                                visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gemini_api_key_input"),
                                colors = apiFieldColors()
                            )

                            // Multi-Model Tier Chips + Editable Model ID
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DefaultVoices.geminiModelOptions.forEach { opt ->
                                    val selected = state.geminiModelId.removePrefix("models/")
                                        .equals(opt.modelId.removePrefix("models/"), ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.selectGeminiModel(opt.modelId) },
                                        label = { Text("${opt.title} • ${opt.tierLabel}") }
                                    )
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = state.geminiModelId,
                                    onValueChange = viewModel::selectGeminiModel,
                                    label = { Text("Default Gemini Model (Auto-fallback active)") },
                                    leadingIcon = { Icon(Icons.Filled.Memory, contentDescription = null, tint = MintSoft) },
                                    trailingIcon = {
                                        IconButton(onClick = { geminiModelMenuExpanded = true }) {
                                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select Gemini Model", tint = MintSoft)
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("gemini_model_input"),
                                    colors = apiFieldColors()
                                )
                                DropdownMenu(
                                    expanded = geminiModelMenuExpanded,
                                    onDismissRequest = { geminiModelMenuExpanded = false }
                                ) {
                                    DefaultVoices.geminiModelOptions.forEach { opt ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(opt.modelId)
                                                    Text(
                                                        text = "${opt.title} • ${opt.tierLabel}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            },
                                            onClick = {
                                                viewModel.selectGeminiModel(opt.modelId)
                                                geminiModelMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.testAndSaveGemini() },
                                    enabled = !state.isTestingGemini,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, EmeraldGlow),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("gemini_test_btn")
                                ) {
                                    if (state.isTestingGemini) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MintSoft)
                                    } else {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MintSoft)
                                    }
                                    Spacer(Modifier.size(4.dp))
                                    Text("Test API", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                Button(
                                    onClick = { viewModel.saveGeminiOnly() },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("gemini_save_btn")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null)
                                    Spacer(Modifier.size(4.dp))
                                    Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            InlineApiLinkRow(
                                label = "Google AI Studio (Get Gemini API Key)",
                                url = OfficialApiLinks.GEMINI_API_KEYS,
                                accentColor = MintSoft,
                                testTag = "gemini_apikey_link",
                                onOpenFailed = onLinkError
                            )

                            InlineApiLinkRow(
                                label = "Gemini Models & Capabilities Docs",
                                url = OfficialApiLinks.GEMINI_MODELS_DOCS,
                                accentColor = CoralAccent,
                                testTag = "gemini_models_docs_link",
                                onOpenFailed = onLinkError
                            )

                            ConnectionStatusBadge(
                                isConnected = state.geminiConnected,
                                statusText = if (state.geminiConnected) "Gemini ${state.geminiStatus}" else state.geminiStatus
                            )
                        }
                    }
                }

                // 2. ADVANCED LANGUAGE & VOICE OUTPUT PREFERENCES (Expanded in Language tab, collapsible in All)
                if (selectedTab == 0 || selectedTab == 1) {
                    val isAdvancedOpen = selectedTab == 1 || showAdvancedLanguage
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CosmicCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { showAdvancedLanguage = !showAdvancedLanguage },
                                color = Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Advanced: Separate Chat & Voice",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Mix chat language, voice accent & Android TTS fallback",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    if (selectedTab == 0) {
                                        Icon(
                                            imageVector = if (isAdvancedOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = "Toggle advanced language",
                                            tint = CoralAccent
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isAdvancedOpen) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))
                                    Text("Chat Display Language", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ChatLanguage.entries.forEach { lang ->
                                            FilterChip(
                                                selected = prefs.chatLanguage == lang,
                                                onClick = { viewModel.updateLanguageSettings(lang, prefs.voiceLanguage) },
                                                label = { Text(lang.label) }
                                            )
                                        }
                                    }

                                    Text("Spoken Voice Language", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VoiceLanguage.entries.forEach { lang ->
                                            FilterChip(
                                                selected = prefs.voiceLanguage == lang,
                                                onClick = { viewModel.updateLanguageSettings(prefs.chatLanguage, lang) },
                                                label = { Text(lang.label) }
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Device TTS Fallback", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                            Text("Speak using Android TTS if ElevenLabs key is not set", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        Switch(
                                            checked = prefs.useDeviceTtsFallback,
                                            onCheckedChange = viewModel::updateDeviceTtsFallback
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. PRIVACY, HYBRID MODEL ROUTING, AUTOMATION & HACKER DIAGNOSTICS
                if (selectedTab == 0 || selectedTab == 3) {
                    SettingsSectionHeader(
                        icon = Icons.Filled.Security,
                        title = "Hacker & Assistant Control",
                        subtitle = "Authorized network diagnostics & guided screen automation"
                    )

                    // Dedicated Hacker Page Entry Card inside Settings
                    Surface(
                        onClick = onOpenHackerPage,
                        shape = RoundedCornerShape(20.dp),
                        color = CosmicCard.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_hacker_page_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RosePrimary.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Code,
                                        contentDescription = "Hacker Security Lab",
                                        tint = RosePrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Hacker",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Authorized Network Inspector, DNS/Port Check, HTTP Headers, TLS & Security Lab",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "Open →",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = CoralAccent
                            )
                        }
                    }

                    // Assistant Control & Screen Guide Entry Card
                    Surface(
                        onClick = onOpenScreenGuide,
                        shape = RoundedCornerShape(20.dp),
                        color = CosmicCard.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_screen_guide_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldGlow.copy(alpha = 0.15f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Apps,
                                        contentDescription = "Assistant Control & Screen Guide",
                                        tint = MintSoft,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Assistant Control & Screen Guide",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Accessibility permissions, screen element inspection, guided actions & emergency stop",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Text(
                                text = "Manage →",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MintSoft
                            )
                        }
                    }

                    SettingsSectionHeader(
                        icon = Icons.Filled.Hub,
                        title = "Privacy, Routing & System",
                        subtitle = "Hybrid model selection, no-memory privacy & OS fallbacks"
                    )
                    PrivacyRoutingAndSystemCard(
                        prefs = prefs,
                        onToggleSmartRouting = viewModel::updateSmartModelRouting,
                        onSelectFastModel = viewModel::updateFastModelId,
                        onSelectReasoningModel = viewModel::updateReasoningModelId,
                        onTogglePrivateMode = viewModel::updatePrivateNoMemoryMode,
                        onToggleBatterySaver = viewModel::updateBatterySaverMode,
                        onToggleDataSaver = viewModel::updateDataSaverMode
                    )

                    AppearanceSmartTypingAndNotificationsCard(
                        prefs = prefs,
                        onSelectThemeMode = { mode ->
                            viewModel.updateThemeMode(mode)
                            platformVm?.syncThemeToCloud(mode, prefs.primaryLanguage.englishLabel)
                        },
                        onToggleSmartKeyboardHelper = viewModel::updateSmartKeyboardHelperEnabled,
                        onOpenTextHelper = onOpenTextHelper,
                        onToggleNotifications = viewModel::updateNotificationsEnabled,
                        onToggleVibration = viewModel::updateVibrationFeedbackEnabled
                    )
                }

                if (selectedTab == 0 || selectedTab == 3 || selectedTab == 4) {
                    StorageBackupMemoryAndAboutCard(
                        prefs = prefs,
                        backups = backups,
                        cloudMemoriesCount = cloudMemories.size,
                        onToggleCloudSync = viewModel::updateCloudSyncEnabled,
                        onBackupNow = { platformVm?.createCloudBackup() },
                        onSyncMemoriesNow = { platformVm?.syncLocalMemoriesToCloud() },
                        onToggleAutoSaveMemories = viewModel::updateAutoSaveMemories,
                        onToggleInjectMemories = viewModel::updateInjectMemories
                    )
                }

                // 4. API QUICK LINKS DIRECTORY
                if (selectedTab == 0 || selectedTab == 2) {
                    SettingsSectionHeader(
                        icon = Icons.Filled.Link,
                        title = "Official API Portals",
                        subtitle = "Direct links for keys, voice library & docs"
                    )
                    ApiDirectoryLinksCard(onOpenFailed = onLinkError)
                }

                // Bottom Security Note Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicCard.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(24.dp))
                        Text(
                            text = "ElevenLabs powers voice synthesis and Gemini powers reasoning. Keys stay encrypted on-device with Android Keystore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = CoralAccent,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = CoralAccent,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsQuickStatusChip(
    label: String,
    isOk: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isOk) EmeraldGlow else AmberGlow
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CosmicDeepNavy.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.size(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConnectionStatusBadge(isConnected: Boolean, statusText: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (isConnected) EmeraldGlow else AmberGlow,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelLarge,
            color = if (isConnected) MintSoft else CrimsonAlert.takeIf { statusText.contains("error", true) || statusText.contains("fail", true) || statusText.contains("invalid", true) } ?: TextSecondary
        )
    }
}

@Composable
private fun apiFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RosePrimary,
    unfocusedBorderColor = CosmicCardBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = CoralAccent,
    unfocusedLabelColor = TextSecondary
)
