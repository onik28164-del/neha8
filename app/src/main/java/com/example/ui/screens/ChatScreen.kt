package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automation.ChatDeepLinkAction
import com.example.automation.ChatDeepLinkResolver
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.security.AssistantPersonality
import com.example.data.security.DraftAutoSaveStore
import com.example.data.security.PrimaryLanguage
import com.example.ui.components.ChatDeepLinkChipRow
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.LocalUriImage
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.components.PrimaryLanguageQuickToggle
import com.example.ui.components.QuickPromptWithDeepLinkRow
import com.example.ui.components.UiCopy
import com.example.ui.theme.AddPhotoAlternate
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.Bolt
import com.example.ui.theme.BookmarkAdd
import com.example.ui.theme.CameraAlt
import com.example.ui.theme.CandlestickChart
import com.example.ui.theme.ContentCopy
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CosmicDeepNavy
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.Description
import com.example.ui.theme.DocumentScanner
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.ExpandLess
import com.example.ui.theme.ExpandMore
import com.example.ui.theme.History
import com.example.ui.theme.Hub
import com.example.ui.theme.Mic
import com.example.ui.theme.MintSoft
import com.example.ui.theme.PhotoCamera
import com.example.ui.theme.PrivacyTip
import com.example.ui.theme.Psychology
import com.example.ui.theme.RecordVoiceOver
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.Security
import com.example.ui.theme.Stop
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.Translate
import com.example.ui.theme.UploadFile
import com.example.ui.theme.Verified
import com.example.ui.theme.VolumeUp
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.AssistantViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    viewModel: AssistantViewModel,
    onOpenApiSettings: () -> Unit,
    onOpenVisionLab: () -> Unit = {},
    onOpenStockMarket: () -> Unit = {},
    onOpenDailyAssistant: () -> Unit = {},
    onOpenPhoneHelper: () -> Unit = {},
    onOpenScreenGuide: () -> Unit = {},
    onOpenHackerSettings: () -> Unit = {},
    onOpenTruthCheck: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val chatSessions by viewModel.chatSessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val geminiConfig by viewModel.geminiConfig.collectAsStateWithLifecycle()
    val elevenLabsConfig by viewModel.elevenLabsConfig.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.audioPlayback.isSpeaking.collectAsStateWithLifecycle()
    val liveCallActive by viewModel.liveCallActive.collectAsStateWithLifecycle()
    val memorySuggestion by viewModel.memorySuggestion.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionStatusBanner.collectAsStateWithLifecycle()
    val lastRouting by viewModel.lastRoutingDecision.collectAsStateWithLifecycle()
    val detectedLanguage by viewModel.detectedLanguage.collectAsStateWithLifecycle()
    val liveActionStatus by viewModel.liveActionStatus.collectAsStateWithLifecycle()
    val streamingReplyText by viewModel.streamingReplyText.collectAsStateWithLifecycle()
    val attachedDocumentName by viewModel.attachedDocumentName.collectAsStateWithLifecycle()
    val attachedDocumentText by viewModel.attachedDocumentText.collectAsStateWithLifecycle()

    val draftStore = remember(context) { DraftAutoSaveStore(context) }
    var inputText by remember { mutableStateOf(draftStore.readDraft(DraftAutoSaveStore.KEY_CHAT_INPUT)) }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var showSearchBar by remember { mutableStateOf(false) }
    var showWorkspaceDrawer by remember { mutableStateOf(false) }
    var workspaceTab by remember { mutableIntStateOf(0) } // 0 = Actions, 1 = Language, 2 = Controls
    var dismissApiWarningBanner by remember { mutableStateOf(false) }
    var messageSearchQuery by remember { mutableStateOf("") }
    var showSessionsModal by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var sessionSearchQuery by remember { mutableStateOf("") }
    var renamingSession by remember { mutableStateOf<ChatSessionEntity?>(null) }
    var localCopyToast by remember { mutableStateOf<String?>(null) }
    var showAttachMenu by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val geminiReady = geminiConfig.apiKey.isNotBlank()
    val elevenReady = elevenLabsConfig.apiKey.isNotBlank()

    val activeSession = remember(chatSessions, activeSessionId) {
        chatSessions.firstOrNull { it.id == activeSessionId } ?: chatSessions.firstOrNull()
    }

    val displayedMessages = remember(messages, messageSearchQuery) {
        if (messageSearchQuery.isBlank()) {
            messages
        } else {
            messages.filter {
                it.chatText.contains(messageSearchQuery, ignoreCase = true) ||
                    (it.intentSummary?.contains(messageSearchQuery, ignoreCase = true) == true)
            }
        }
    }

    LaunchedEffect(inputText) {
        draftStore.saveDraft(DraftAutoSaveStore.KEY_CHAT_INPUT, inputText)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) attachedImageUri = uri
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.attachDocument(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            attachedImageUri = pendingCameraUri
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createTempCameraUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            localCopyToast = "Camera permission is required to take a photo"
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val locale = if (prefs.primaryLanguage == PrimaryLanguage.AUTO) null else prefs.primaryLanguage.speechLocale
            viewModel.voiceRecognizer.startListening(
                languageTag = locale,
                onResult = { spoken -> inputText = spoken },
                onFailure = {}
            )
        } else {
            localCopyToast = "Microphone permission is required for voice dictation"
        }
    }

    val liveCallMicPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.toggleLiveCallMode(true)
        } else {
            localCopyToast = "Microphone permission is required for Live Voice Call"
        }
    }

    fun shareActiveTranscript() {
        if (messages.isEmpty()) {
            localCopyToast = "No messages in this session to share yet"
            return
        }
        val transcript = buildString {
            appendLine("Nehastyle AI — ${activeSession?.title ?: "Chat Transcript"}")
            appendLine()
            messages.forEach { msg ->
                val who = if (msg.role == "user") "You" else "Nehastyle AI"
                appendLine("$who: ${msg.chatText}")
                appendLine()
            }
        }.trim()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Nehastyle AI Chat Transcript")
            putExtra(Intent.EXTRA_TEXT, transcript)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Chat Transcript"))
        }.onFailure {
            clipboard.setText(AnnotatedString(transcript))
            localCopyToast = "Transcript copied to clipboard"
        }
    }

    LaunchedEffect(displayedMessages.size) {
        if (displayedMessages.isNotEmpty() && messageSearchQuery.isBlank()) {
            listState.animateScrollToItem(displayedMessages.lastIndex)
        }
    }

    val uiCopy = UiCopy.forLanguage(prefs.primaryLanguage)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
            .imePadding()
    ) {
        NehastyleBrandHeader(
            subtitle = uiCopy.chatSubtitle,
            showApiSettingsButton = true,
            onApiSettingsClick = onOpenApiSettings
        )

        // Compact Top Toolbar: Session Switcher, New Chat, Search, Expandable Hub
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { showSessionsModal = true },
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("chat_sessions_switcher_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = "Chat sessions",
                        tint = MintSoft,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (prefs.privateNoMemoryMode) {
                            "Private Session"
                        } else {
                            activeSession?.title ?: "Main Assistant"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = RosePrimary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${chatSessions.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CoralAccent,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = "Open sessions",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                onClick = { viewModel.createNewChatSession("Chat ${chatSessions.size + 1}") },
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_new_session_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "New chat",
                        tint = CoralAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Surface(
                onClick = {
                    showSearchBar = !showSearchBar
                    if (!showSearchBar) messageSearchQuery = ""
                },
                shape = RoundedCornerShape(14.dp),
                color = if (showSearchBar) EmeraldGlow.copy(alpha = 0.20f) else CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, if (showSearchBar) EmeraldGlow else CosmicCardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_search_toggle_btn")
            ) {
                Box(
                    modifier = Modifier.padding(11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search messages",
                        tint = if (showSearchBar) MintSoft else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                onClick = { showWorkspaceDrawer = !showWorkspaceDrawer },
                shape = RoundedCornerShape(14.dp),
                color = if (showWorkspaceDrawer) RosePrimary.copy(alpha = 0.20f) else CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(
                    1.dp,
                    if (showWorkspaceDrawer) RosePrimary else RosePrimary.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_controls_drawer_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (showWorkspaceDrawer) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Assistant controls and tools",
                        tint = if (showWorkspaceDrawer) MintSoft else CoralAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Hub",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (showWorkspaceDrawer) MintSoft else CoralAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Expandable Chat Workspace Hub (Quick Actions, Language & Auto-Detect, API & Assistant Controls)
        AnimatedVisibility(visible = showWorkspaceDrawer) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicDeepNavy.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("chat_workspace_drawer")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Clean 3-tab selector inside Hub: Actions | Language | Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Actions", "Language", "Controls").forEachIndexed { idx, label ->
                            val selected = workspaceTab == idx
                            Surface(
                                onClick = { workspaceTab = idx },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) RosePrimary else CosmicCard,
                                border = BorderStroke(1.dp, if (selected) RosePrimary else CosmicCardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_hub_tab_$idx")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    when (workspaceTab) {
                        0 -> {
                            // Quick Action Shortcuts moved from Home
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChatQuickActionTile(
                                    title = "Voice Call",
                                    subtitle = if (liveCallActive) "Call Active" else "Live Voice",
                                    icon = Icons.Filled.RecordVoiceOver,
                                    accent = MintSoft,
                                    testTag = "chat_quick_voice_call",
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            viewModel.toggleLiveCallMode(true)
                                        } else {
                                            liveCallMicPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                )
                                ChatQuickActionTile(
                                    title = "Truth Check",
                                    subtitle = "Real vs. Fake",
                                    icon = Icons.Filled.Verified,
                                    accent = EmeraldGlow,
                                    testTag = "chat_quick_truth_check",
                                    onClick = {
                                        showWorkspaceDrawer = false
                                        onOpenTruthCheck()
                                    }
                                )
                                ChatQuickActionTile(
                                    title = "Market & Trading",
                                    subtitle = "Quotes & Charts",
                                    icon = Icons.Filled.CandlestickChart,
                                    accent = EmeraldGlow,
                                    testTag = "chat_quick_market",
                                    onClick = onOpenStockMarket
                                )
                                ChatQuickActionTile(
                                    title = "Smart Translate",
                                    subtitle = "All Languages",
                                    icon = Icons.Filled.Translate,
                                    accent = CoralAccent,
                                    testTag = "chat_quick_translate",
                                    onClick = {
                                        inputText = "Translate the following into English, Bengali, Hindi, and Malay: "
                                        showWorkspaceDrawer = false
                                    }
                                )
                                ChatQuickActionTile(
                                    title = "Daily Assistant",
                                    subtitle = "Notes & Alarms",
                                    icon = Icons.Filled.Description,
                                    accent = CoralAccent,
                                    testTag = "chat_quick_daily",
                                    onClick = onOpenDailyAssistant
                                )
                                ChatQuickActionTile(
                                    title = "Phone Helper",
                                    subtitle = "Calls & Apps",
                                    icon = Icons.Filled.Call,
                                    accent = RosePrimary,
                                    testTag = "chat_quick_phone",
                                    onClick = onOpenPhoneHelper
                                )
                                ChatQuickActionTile(
                                    title = "Screen Guide",
                                    subtitle = "Device Control",
                                    icon = Icons.Filled.DocumentScanner,
                                    accent = MintSoft,
                                    testTag = "chat_quick_screen_guide",
                                    onClick = onOpenScreenGuide
                                )
                                ChatQuickActionTile(
                                    title = "Photo AI",
                                    subtitle = "Vision & OCR",
                                    icon = Icons.Filled.PhotoCamera,
                                    accent = CoralAccent,
                                    testTag = "chat_quick_vision",
                                    onClick = onOpenVisionLab
                                )
                                ChatQuickActionTile(
                                    title = "Export Chat",
                                    subtitle = "MD / TXT / JSON",
                                    icon = Icons.Filled.Share,
                                    accent = EmeraldGlow,
                                    testTag = "chat_quick_share",
                                    onClick = { showExportDialog = true }
                                )
                            }

                            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.45f))

                            Text(
                                text = "Quick Macros & Screen Shortcuts",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = CoralAccent
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Summarize Screen" to {
                                        viewModel.sendMessage("Summarize what is on my screen", speakResponse = false)
                                        showWorkspaceDrawer = false
                                    },
                                    "Translate Screen" to {
                                        viewModel.sendMessage("Translate visible screen text into English", speakResponse = false)
                                        showWorkspaceDrawer = false
                                    },
                                    "Daily Brief" to {
                                        viewModel.sendMessage("Give me a crisp daily brief and priority checklist", speakResponse = false)
                                        showWorkspaceDrawer = false
                                    },
                                    "Voice Macros" to {
                                        showWorkspaceDrawer = false
                                        onOpenScreenGuide()
                                    }
                                ).forEach { (shortcutLabel, action) ->
                                    Surface(
                                        onClick = action,
                                        shape = RoundedCornerShape(50),
                                        color = CosmicCardElevated,
                                        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.48f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Bolt,
                                                contentDescription = null,
                                                tint = CoralAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = shortcutLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Language Selection & Auto-Detect moved from Home
                            val activeLangBadge = when {
                                prefs.primaryLanguage != PrimaryLanguage.AUTO ->
                                    "Voice: ${prefs.primaryLanguage.englishLabel}"
                                detectedLanguage != "Auto-Detect" ->
                                    "Detected: $detectedLanguage"
                                else -> "Listening: Auto-Detect"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Translate,
                                        contentDescription = null,
                                        tint = CoralAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = activeLangBadge,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = CoralAccent
                                    )
                                }
                                TextButton(onClick = onOpenApiSettings) {
                                    Text("Voice Settings →", color = MintSoft)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auto-Detect World Languages", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text("Speaks Bengali, English, Hindi, Malay, Arabic & all languages", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Switch(
                                    checked = prefs.autoDetectLanguage || prefs.primaryLanguage == PrimaryLanguage.AUTO,
                                    onCheckedChange = viewModel::setAutoDetectLanguage,
                                    modifier = Modifier.testTag("chat_auto_detect_switch")
                                )
                            }
                            PrimaryLanguageQuickToggle(
                                selectedLanguage = prefs.primaryLanguage,
                                onSelectLanguage = { lang -> viewModel.setPrimaryLanguage(lang, speakFeedback = false) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Chat: ${prefs.chatLanguage.label} • Voice: ${prefs.voiceLanguage.label} • UI stays English",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }

                        else -> {
                            // API Configuration, Voice Tone/Speed, Personality, Private Mode & Assistant Controls
                            val apiStatusLabel = when {
                                geminiReady && elevenReady -> "AI & Voice Ready"
                                geminiReady -> "Gemini Ready • Voice Optional"
                                else -> "Setup API Keys"
                            }
                            val apiAccent = when {
                                geminiReady && elevenReady -> EmeraldGlow
                                geminiReady -> MintSoft
                                else -> AmberGlow
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = onOpenApiSettings,
                                    shape = RoundedCornerShape(12.dp),
                                    color = CosmicCardElevated,
                                    border = BorderStroke(1.dp, apiAccent.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("chat_api_status_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(apiAccent, CircleShape)
                                        )
                                        Text(
                                            text = apiStatusLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenHackerSettings,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.65f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("chat_open_hacker_btn")
                                ) {
                                    Icon(Icons.Filled.Security, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Hacker Lab", color = CoralAccent, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Text("Voice Tone & Speed (${String.format("%.2fx", prefs.voiceSpeed)})", style = MaterialTheme.typography.labelMedium, color = CoralAccent)
                            val tonePresets = listOf(
                                Triple("Warm", 0.96f, 1.05f),
                                Triple("Natural", 1.00f, 1.00f),
                                Triple("Calm", 0.88f, 0.94f),
                                Triple("Crisp", 1.12f, 1.04f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                tonePresets.forEach { (presetLabel, spd, ptc) ->
                                    val activePreset =
                                        kotlin.math.abs(prefs.voiceSpeed - spd) < 0.03f &&
                                            kotlin.math.abs(prefs.voicePitch - ptc) < 0.03f
                                    FilterChip(
                                        selected = activePreset,
                                        onClick = { viewModel.applyVoiceTonePreset(spd, ptc, presetLabel) },
                                        label = { Text(presetLabel, style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RosePrimary.copy(alpha = 0.24f),
                                            selectedLabelColor = CoralAccent,
                                            containerColor = CosmicCard
                                        )
                                    )
                                }
                            }
                            Slider(
                                value = prefs.voiceSpeed,
                                onValueChange = viewModel::setVoiceSpeed,
                                valueRange = 0.75f..1.35f,
                                colors = SliderDefaults.colors(
                                    thumbColor = RosePrimary,
                                    activeTrackColor = RosePrimary,
                                    inactiveTrackColor = CosmicCardBorder
                                ),
                                modifier = Modifier.testTag("chat_voice_speed_slider")
                            )

                            Text("Assistant Personality", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AssistantPersonality.entries.forEach { personality ->
                                    val selected = prefs.personality == personality
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.setPersonality(personality) },
                                        label = { Text(personality.label, style = MaterialTheme.typography.labelMedium) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldGlow.copy(alpha = 0.22f),
                                            selectedLabelColor = MintSoft,
                                            containerColor = CosmicCard
                                        )
                                    )
                                }
                            }

                            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text("Private Mode (No-Memory)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                        Text("Exclude messages from long-term memory", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }
                                Switch(
                                    checked = prefs.privateNoMemoryMode,
                                    onCheckedChange = { viewModel.togglePrivateNoMemoryMode() },
                                    modifier = Modifier.testTag("chat_private_mode_chip")
                                )
                            }

                            if (prefs.privateNoMemoryMode) {
                                TextButton(onClick = { viewModel.clearPrivateSession() }) {
                                    Text("Clear Ephemeral Private Session", color = MintSoft)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Hands-Free Continuous Voice", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text("Auto-listen after Nehastyle replies", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Switch(
                                    checked = prefs.continuousListening,
                                    onCheckedChange = viewModel::setContinuousListening
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showExportDialog = true },
                                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Export Chat", color = EmeraldGlow, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onOpenApiSettings,
                                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("All Settings", color = CoralAccent, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            lastRouting?.let { route ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Hub, contentDescription = null, tint = MintSoft, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Active Model: ${route.modelId} (${route.reason})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MintSoft
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }

        // API Setup Banner moved cleanly from Home to Chat (only shown if Gemini key missing & not dismissed)
        AnimatedVisibility(visible = !geminiReady && !dismissApiWarningBanner) {
            Surface(
                onClick = onOpenApiSettings,
                shape = RoundedCornerShape(14.dp),
                color = CosmicCardElevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("chat_missing_api_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Built-in Firebase AI ready • Optional: add custom Gemini or ElevenLabs keys.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintSoft,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Keys →",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CoralAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                    IconButton(
                        onClick = { dismissApiWarningBanner = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Dismiss",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = showSearchBar) {
            OutlinedTextField(
                value = messageSearchQuery,
                onValueChange = { messageSearchQuery = it },
                placeholder = { Text("Search messages in this chat...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MintSoft) },
                trailingIcon = {
                    if (messageSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { messageSearchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RosePrimary,
                    unfocusedBorderColor = CosmicCardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("chat_message_search_input")
            )
        }

        // Memory Consent Banner
        AnimatedVisibility(visible = memorySuggestion != null) {
            memorySuggestion?.let { suggestion ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, tint = MintSoft, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Save to AI Memory?", style = MaterialTheme.typography.labelLarge, color = MintSoft)
                            Text(suggestion.content, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                        TextButton(onClick = { viewModel.acceptMemorySuggestion() }) { Text("Save", color = EmeraldGlow) }
                        TextButton(onClick = { viewModel.dismissMemorySuggestion() }) { Text("Skip", color = TextSecondary) }
                    }
                }
            }
        }

        // Error Banner
        AnimatedVisibility(visible = errorMsg != null) {
            errorMsg?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonAlert.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, CrimsonAlert),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("chat_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = CrimsonAlert,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(err))
                                localCopyToast = "Error details copied"
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy error",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.clearError() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss error",
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Deep-link / Action / Copy Status Banner
        val activeStatusBanner = localCopyToast ?: actionBanner
        AnimatedVisibility(visible = activeStatusBanner != null) {
            activeStatusBanner?.let { banner ->
                Surface(
                    onClick = {
                        localCopyToast = null
                        viewModel.clearActionBanner()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldGlow.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("chat_action_status_banner")
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldGlow,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        // Live Device & UI Action Preview / Kill Switch Bar
        AnimatedVisibility(visible = !liveActionStatus.isNullOrBlank()) {
            liveActionStatus?.let { stepStatus ->
                Surface(
                    onClick = onOpenScreenGuide,
                    shape = RoundedCornerShape(14.dp),
                    color = CosmicCardElevated,
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("chat_live_action_preview_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Device Action Status", style = MaterialTheme.typography.labelSmall, color = CoralAccent)
                            Text(
                                text = stepStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { viewModel.stopAllDeviceActions() },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = TextPrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("chat_stop_all_actions_btn")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Stop", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Chat Transcript or Quick Prompts Empty State
        val latestAssistantId = remember(displayedMessages) {
            displayedMessages.lastOrNull { it.role != "user" }?.id
        }
        if (displayedMessages.isEmpty() && streamingReplyText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messageSearchQuery.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = MintSoft, modifier = Modifier.size(40.dp))
                        Text("No matching messages", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Try a different search term or switch sessions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .widthIn(max = 560.dp)
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Crisp Glassmorphic Welcome Card over Wallpaper
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = CosmicCard.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = RosePrimary.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.45f)),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Psychology,
                                            contentDescription = null,
                                            tint = CoralAccent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = uiCopy.chatEmptyHeadline,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = CosmicObsidian.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, CosmicCardBorder)
                                ) {
                                    Text(
                                        text = "Voice & Chat: ${prefs.primaryLanguage.englishLabel} • Tap Hub for tools",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MintSoft,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Starter Prompts",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )

                        val quickPrompts = listOf(
                            "Translate 'How are you today?' into Bengali, Hindi, and Malay",
                            "Summarize what is on my screen",
                            "Check AAPL stock price and market insights",
                            "Play relaxing focus music on YouTube",
                            "Open Instagram"
                        )
                        quickPrompts.forEach { prompt ->
                            val quickDeepLink = remember(prompt) {
                                ChatDeepLinkResolver.resolveForText(prompt).firstOrNull()
                            }
                            QuickPromptWithDeepLinkRow(
                                prompt = prompt,
                                deepLinkAction = quickDeepLink,
                                onRunPrompt = { viewModel.sendMessage(prompt, speakResponse = true) },
                                onLaunchAction = viewModel::launchChatDeepLink
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayedMessages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        isLatestAssistant = msg.id == latestAssistantId && msg.role != "user",
                        onCopyText = { textToCopy ->
                            clipboard.setText(AnnotatedString(textToCopy))
                            localCopyToast = "Message copied to clipboard"
                        },
                        onShareMessage = { msgText ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msgText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share Message"))
                            }.onFailure {
                                clipboard.setText(AnnotatedString(msgText))
                                localCopyToast = "Message copied to clipboard"
                            }
                        },
                        onResend = { viewModel.resendMessage(msg) },
                        onRegenerate = { viewModel.regenerateLastResponse() },
                        onReplaySpeech = { viewModel.replaySpeech(msg) },
                        onTogglePin = { viewModel.togglePinMessage(msg) },
                        onDelete = { viewModel.deleteChatMessage(msg.id) },
                        onLaunchDeepLink = viewModel::launchChatDeepLink
                    )
                }
                if (!streamingReplyText.isNullOrBlank()) {
                    item(key = "streaming_assistant_bubble") {
                        Surface(
                            shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp),
                            color = CosmicCard.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .widthIn(max = 340.dp)
                                .testTag("chat_streaming_bubble")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Nehastyle AI • Streaming...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MintSoft
                                )
                                FormattedMessageText(
                                    text = streamingReplyText.orEmpty(),
                                    textColor = TextPrimary,
                                    onCodeCopied = { textToCopy ->
                                        clipboard.setText(AnnotatedString(textToCopy))
                                        localCopyToast = "Code copied"
                                    }
                                )
                            }
                        }
                    }
                } else if (isThinking) {
                    item {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = RosePrimary
                            )
                            Text(uiCopy.chatThinking, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Attached Photo Preview Strip
        AnimatedVisibility(visible = attachedImageUri != null) {
            attachedImageUri?.let { uri ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LocalUriImage(
                        model = uri,
                        contentDescription = "Attached photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text("Photo attached for Gemini Vision", style = MaterialTheme.typography.bodyMedium, color = MintSoft, modifier = Modifier.weight(1f))
                    IconButton(onClick = { attachedImageUri = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove photo", tint = TextSecondary)
                    }
                }
            }
        }

        // Attached Document Preview Strip
        AnimatedVisibility(visible = attachedDocumentName != null) {
            attachedDocumentName?.let { docName ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CosmicCardElevated,
                    border = BorderStroke(1.dp, MintSoft.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("chat_attached_doc_strip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = MintSoft, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Document: $docName",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.clearAttachedDocument() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove document", tint = TextSecondary)
                        }
                    }
                }
            }
        }

        // Stop Speaking Bar (when ElevenLabs is speaking)
        AnimatedVisibility(visible = isSpeaking) {
            Surface(
                onClick = { viewModel.audioPlayback.stopSpeaking() },
                color = RosePrimary.copy(alpha = 0.2f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Speaking via ElevenLabs • Tap to Interrupt", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
            }
        }

        // Clean Uncrowded Bottom Composer Bar
        Surface(
            color = CosmicSurface,
            border = BorderStroke(1.dp, CosmicCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box {
                    IconButton(
                        onClick = { showAttachMenu = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_attach_menu_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Attach photo or camera",
                            tint = MintSoft
                        )
                    }

                    DropdownMenu(
                        expanded = showAttachMenu,
                        onDismissRequest = { showAttachMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Photo from Gallery") },
                            leadingIcon = {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = MintSoft)
                            },
                            onClick = {
                                showAttachMenu = false
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("chat_photo_picker_btn")
                        )
                        DropdownMenuItem(
                            text = { Text("Take Camera Photo") },
                            leadingIcon = {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = CoralAccent)
                            },
                            onClick = {
                                showAttachMenu = false
                                val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (hasCam) {
                                    val uri = createTempCameraUri(context)
                                    pendingCameraUri = uri
                                    cameraLauncher.launch(uri)
                                } else {
                                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            modifier = Modifier.testTag("chat_camera_btn")
                        )
                        DropdownMenuItem(
                            text = { Text("Attach Document (TXT / CSV / JSON)") },
                            leadingIcon = {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, tint = MintSoft)
                            },
                            onClick = {
                                showAttachMenu = false
                                docPickerLauncher.launch(arrayOf("text/*", "application/json", "text/csv"))
                            },
                            modifier = Modifier.testTag("chat_document_picker_btn")
                        )
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = uiCopy.chatInputPlaceholder,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RosePrimary,
                        unfocusedBorderColor = CosmicCardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                IconButton(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            val locale = if (prefs.primaryLanguage == PrimaryLanguage.AUTO) null else prefs.primaryLanguage.speechLocale
                            viewModel.voiceRecognizer.startListening(
                                languageTag = locale,
                                onResult = { inputText = it },
                                onFailure = {}
                            )
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_mic_btn")
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Dictate message", tint = CoralAccent)
                }

                Button(
                    onClick = {
                        val txt = inputText
                        val img = attachedImageUri
                        inputText = ""
                        attachedImageUri = null
                        draftStore.clearDraft(DraftAutoSaveStore.KEY_CHAT_INPUT)
                        viewModel.sendMessage(txt, imageUri = img, speakResponse = true)
                    },
                    enabled = inputText.isNotBlank() || attachedImageUri != null || !attachedDocumentText.isNullOrBlank(),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                }
            }
        }
    }

    if (showSessionsModal) {
        ChatSessionsDialog(
            sessions = chatSessions,
            activeSessionId = activeSessionId,
            searchQuery = sessionSearchQuery,
            onSearchChange = { sessionSearchQuery = it },
            onSelectSession = { id ->
                viewModel.selectChatSession(id)
                showSessionsModal = false
            },
            onCreateSession = {
                viewModel.createNewChatSession("Chat ${chatSessions.size + 1}")
                showSessionsModal = false
            },
            onRequestRename = { renamingSession = it },
            onTogglePin = viewModel::togglePinChatSession,
            onDeleteSession = viewModel::deleteChatSession,
            onClearActiveChat = { viewModel.clearActiveSessionHistory(keepPinned = true) },
            onDismiss = { showSessionsModal = false }
        )
    }

    renamingSession?.let { session ->
        var editedTitle by remember(session.id) { mutableStateOf(session.title) }
        AlertDialog(
            onDismissRequest = { renamingSession = null },
            containerColor = CosmicCard,
            title = { Text("Rename Chat Session", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = editedTitle,
                    onValueChange = { editedTitle = it },
                    label = { Text("Session Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editedTitle.isNotBlank()) {
                            viewModel.renameChatSession(session.id, editedTitle.trim())
                        }
                        renamingSession = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingSession = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showExportDialog) {
        var exportFormat by remember { mutableStateOf("MARKDOWN") }
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = CosmicCard,
            title = { Text("Export Chat Transcript", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose export format for ${activeSession?.title ?: "Active Chat"}:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    listOf(
                        "MARKDOWN" to "Markdown (.md)",
                        "TEXT" to "Plain Text (.txt)",
                        "JSON" to "Structured JSON (.json)"
                    ).forEach { (fmtKey, fmtLabel) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = exportFormat == fmtKey, onClick = { exportFormat = fmtKey })
                            Text(fmtLabel, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val payload = viewModel.exportActiveSessionText(exportFormat)
                        showExportDialog = false
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Nehastyle AI Chat ($exportFormat)")
                            putExtra(Intent.EXTRA_TEXT, payload)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Export Chat")) }
                            .onFailure {
                                clipboard.setText(AnnotatedString(payload))
                                localCopyToast = "Exported $exportFormat copied to clipboard"
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White)
                ) {
                    Text("Share / Export")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        val payload = viewModel.exportActiveSessionText(exportFormat)
                        clipboard.setText(AnnotatedString(payload))
                        localCopyToast = "Copied $exportFormat transcript"
                        showExportDialog = false
                    }
                ) {
                    Text("Copy Only", color = MintSoft)
                }
            }
        )
    }
}

@Composable
private fun ChatQuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = CosmicCardElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(136.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.padding(6.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    isLatestAssistant: Boolean,
    onCopyText: (String) -> Unit,
    onShareMessage: (String) -> Unit,
    onResend: () -> Unit,
    onRegenerate: () -> Unit,
    onReplaySpeech: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onLaunchDeepLink: (ChatDeepLinkAction) -> Unit
) {
    val isUser = message.role == "user"
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timestampText = remember(message.timestamp) { timeFormatter.format(Date(message.timestamp)) }
    val deepLinks = remember(message.id, message.chatText, message.intentType, message.intentSummary) {
        ChatDeepLinkResolver.resolveForMessage(message)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) CosmicCardElevated.copy(alpha = 0.96f) else CosmicCard.copy(alpha = 0.96f),
            border = BorderStroke(
                1.dp,
                when {
                    message.isPinned -> RosePrimary.copy(alpha = 0.85f)
                    isUser -> CoralAccent.copy(alpha = 0.58f)
                    else -> EmeraldGlow.copy(alpha = 0.45f)
                }
            ),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "You" else "Nehastyle AI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isUser) CoralAccent else MintSoft
                    )
                    Text(
                        text = if (message.isPinned) "Pinned • $timestampText" else timestampText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isPinned) CoralAccent else TextSecondary
                    )
                }

                if (!message.imageUri.isNullOrBlank()) {
                    LocalUriImage(
                        model = Uri.parse(message.imageUri),
                        contentDescription = "User photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                FormattedMessageText(
                    text = message.chatText,
                    textColor = TextPrimary,
                    onCodeCopied = onCopyText
                )

                if (!isUser && !message.intentSummary.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldGlow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = message.intentSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGlow,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (deepLinks.isNotEmpty()) {
                    ChatDeepLinkChipRow(
                        actions = deepLinks,
                        onLaunchAction = onLaunchDeepLink
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End)
                ) {
                    IconButton(
                        onClick = { onCopyText(message.chatText) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy message",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = { onShareMessage(message.chatText) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share message",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    if (isUser) {
                        IconButton(
                            onClick = onResend,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Resend prompt",
                                tint = MintSoft,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    } else {
                        if (isLatestAssistant) {
                            IconButton(
                                onClick = onRegenerate,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_regenerate_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Regenerate response",
                                    tint = CoralAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onReplaySpeech,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = "Speak response",
                                tint = MintSoft,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = if (message.isPinned) "Unpin message" else "Pin message",
                            tint = if (message.isPinned) CoralAccent else TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete message",
                            tint = CrimsonAlert.copy(alpha = 0.85f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatSessionsDialog(
    sessions: List<ChatSessionEntity>,
    activeSessionId: String,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectSession: (String) -> Unit,
    onCreateSession: () -> Unit,
    onRequestRename: (ChatSessionEntity) -> Unit,
    onTogglePin: (ChatSessionEntity) -> Unit,
    onDeleteSession: (String) -> Unit,
    onClearActiveChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val sessionTimeFmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }
    val filteredSessions = remember(sessions, searchQuery) {
        if (searchQuery.isBlank()) sessions
        else sessions.filter {
            it.title.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chat Sessions",
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onCreateSession,
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("New Chat", maxLines = 1, softWrap = false)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search sessions...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MintSoft) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSessions, key = { it.id }) { session ->
                        val isActive = session.id == activeSessionId
                        Surface(
                            onClick = { onSelectSession(session.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isActive) RosePrimary.copy(alpha = 0.20f) else CosmicObsidian.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isActive -> RosePrimary
                                    session.isPinned -> CoralAccent.copy(alpha = 0.65f)
                                    else -> CosmicCardBorder
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isActive) CoralAccent else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Updated ${sessionTimeFmt.format(Date(session.updatedAt))}" +
                                            if (session.isPinned) " • Pinned" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onRequestRename(session) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Rename session", tint = MintSoft, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onTogglePin(session) }) {
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = if (session.isPinned) "Unpin session" else "Pin session",
                                        tint = if (session.isPinned) CoralAccent else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (session.id != "default") {
                                    IconButton(onClick = { onDeleteSession(session.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete session", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        onClearActiveChat()
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Unpinned Messages in Active Chat", color = CrimsonAlert, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = MintSoft)
            }
        }
    )
}

fun createTempCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
