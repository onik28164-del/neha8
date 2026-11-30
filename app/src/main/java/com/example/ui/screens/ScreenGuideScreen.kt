package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automation.DeviceAutomationHelper
import com.example.automation.ScrollDirection
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.Apps
import com.example.ui.theme.Bolt
import com.example.ui.theme.ContentPaste
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DocumentScanner
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.ExpandLess
import com.example.ui.theme.ExpandMore
import com.example.ui.theme.MintSoft
import com.example.ui.theme.MyLocation
import com.example.ui.theme.Psychology
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.Shield
import com.example.ui.theme.Stop
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.Translate
import com.example.ui.theme.Visibility
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.ScreenGuideViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenGuideScreen(
    viewModel: ScreenGuideViewModel,
    onBack: () -> Unit
) {
    val isServiceConnected by viewModel.isServiceConnected.collectAsStateWithLifecycle()
    val systemEnabled by viewModel.systemSettingEnabled.collectAsStateWithLifecycle()
    val isAutomationEnabled by viewModel.isAutomationEnabled.collectAsStateWithLifecycle()
    val screenCaptureConsent by viewModel.screenCaptureConsent.collectAsStateWithLifecycle()
    val pointerOverlayEnabled by viewModel.pointerOverlayEnabled.collectAsStateWithLifecycle()
    val emergencyStopped by viewModel.emergencyStopped.collectAsStateWithLifecycle()
    val snapshot by viewModel.latestSnapshot.collectAsStateWithLifecycle()
    val latestBitmap by viewModel.latestScreenshotBitmap.collectAsStateWithLifecycle()
    val liveStepStatus by viewModel.liveStepStatus.collectAsStateWithLifecycle()
    val macros by viewModel.macros.collectAsStateWithLifecycle()
    val logs by viewModel.actionLogs.collectAsStateWithLifecycle()
    val aiGuidance by viewModel.aiGuidance.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var showConsentDialog by remember { mutableStateOf(false) }
    var showScreenCaptureConsentDialog by remember { mutableStateOf(false) }
    var showAddMacroDialog by remember { mutableStateOf(false) }

    var tapLabelInput by remember { mutableStateOf("") }
    var coordXInput by remember { mutableStateOf("") }
    var coordYInput by remember { mutableStateOf("") }
    var textEntryInput by remember { mutableStateOf("") }
    var aiQuestionInput by remember { mutableStateOf("") }
    var workflowApp by remember { mutableStateOf("Settings") }

    LaunchedEffect(Unit) {
        viewModel.refreshSystemPermissionState()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NehastyleBrandHeader(
                subtitle = "Device & Screen Controller",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            AnimatedVisibility(visible = statusBanner != null) {
                statusBanner?.let { msg ->
                    Surface(
                        onClick = { viewModel.clearBanner() },
                        shape = RoundedCornerShape(14.dp),
                        color = if (emergencyStopped) CrimsonAlert.copy(alpha = 0.2f) else EmeraldGlow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (emergencyStopped) CrimsonAlert else EmeraldGlow.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (emergencyStopped) CrimsonAlert else TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Live Action Step Preview Card
            AnimatedVisibility(visible = !liveStepStatus.isNullOrBlank()) {
                liveStepStatus?.let { step ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CosmicCardElevated,
                        border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("screen_guide_live_step_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live Step Status", style = MaterialTheme.typography.labelSmall, color = CoralAccent)
                                Text(step, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }

            // 1. Permission & Safety Control Center
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCardElevated,
                border = BorderStroke(
                    1.dp,
                    when {
                        emergencyStopped -> CrimsonAlert
                        isServiceConnected -> EmeraldGlow.copy(alpha = 0.65f)
                        else -> AmberGlow.copy(alpha = 0.65f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("screen_guide_permission_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isServiceConnected) Icons.Filled.CheckCircle else Icons.Filled.Info,
                            contentDescription = null,
                            tint = if (isServiceConnected) EmeraldGlow else AmberGlow
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Permission & Safety Control Center",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                text = when {
                                    isServiceConnected -> "Accessibility connected • Screen awareness ready"
                                    systemEnabled -> "Enabled in Settings • Reconnecting..."
                                    else -> "Accessibility permission not granted yet"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isServiceConnected) EmeraldGlow else AmberGlow
                            )
                        }
                        IconButton(onClick = { viewModel.refreshSystemPermissionState() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh status", tint = MintSoft)
                        }
                    }

                    Button(
                        onClick = { showConsentDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("screen_guide_grant_btn")
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isServiceConnected) "Open Accessibility Settings" else "Grant Accessibility Permission")
                    }

                    HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.5f))

                    // Automation Master Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Device & Screen Automation", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = when {
                                    emergencyStopped -> "Halted by Stop All Actions — toggle ON to resume"
                                    isAutomationEnabled -> "Active — voice & tap automation ready"
                                    else -> "Paused — toggle ON when ready"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (emergencyStopped) CrimsonAlert else TextSecondary
                            )
                        }
                        Switch(
                            checked = isAutomationEnabled,
                            onCheckedChange = viewModel::setAutomationEnabled,
                            modifier = Modifier.testTag("screen_guide_master_switch")
                        )
                    }

                    // Screen Capture Consent Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Visual Screen Capture Consent", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = if (screenCaptureConsent) {
                                    "Granted • Android 11+ visual snapshot active for AI helper"
                                } else {
                                    "Off • Only Accessibility text node labels are read"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (screenCaptureConsent) MintSoft else TextSecondary
                            )
                        }
                        Switch(
                            checked = screenCaptureConsent,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    showScreenCaptureConsentDialog = true
                                } else {
                                    viewModel.setScreenCaptureConsent(false)
                                }
                            },
                            modifier = Modifier.testTag("screen_guide_capture_switch")
                        )
                    }

                    // Pointer Overlay Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pointer & Target Highlighter", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "Show an on-screen visual ring where automated taps & scrolls land",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = pointerOverlayEnabled,
                            onCheckedChange = viewModel::setPointerOverlayEnabled,
                            modifier = Modifier.testTag("screen_guide_pointer_switch")
                        )
                    }

                    // Instant Kill Switch
                    Button(
                        onClick = { viewModel.triggerEmergencyStop() },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = TextPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("screen_guide_emergency_stop")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("STOP ALL ACTIONS", fontWeight = FontWeight.Bold)
                    }

                    // OS Restrictions Note
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CosmicObsidian.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Android OS Restrictions: Protected banking/payment apps (FLAG_SECURE), system permission popups, lock screens, and security dialogs block automated taps or screen capture by Android design.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // 2. Live Screen Context Helper
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.50f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Live Screen Context Helper", style = MaterialTheme.typography.titleMedium, color = MintSoft)
                        Text(
                            text = "Active Window: ${snapshot.packageName} (${snapshot.elements.size} elements)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralAccent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.refreshSnapshot() },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = MintSoft, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Inspect", color = MintSoft, maxLines = 1)
                        }
                        if (screenCaptureConsent) {
                            OutlinedButton(
                                onClick = { viewModel.captureVisualScreen() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Filled.Visibility, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Snap", color = CoralAccent, maxLines = 1)
                            }
                        }
                    }

                    latestBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Captured active screen preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    if (snapshot.elements.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            snapshot.elements.take(6).forEach { node ->
                                Surface(
                                    onClick = { tapLabelInput = node.label },
                                    shape = RoundedCornerShape(10.dp),
                                    color = CosmicObsidian.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "[${node.roleType}] ${node.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "(${node.centerX},${node.centerY})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = snapshot.windowSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    // 1-Tap Context Helper Presets
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.runScreenContextHelper(
                                    "Summarize Screen",
                                    "Give a concise summary of what is visible on the active screen and highlight key buttons."
                                )
                            },
                            enabled = !isAnalyzing,
                            border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f))
                        ) {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = MintSoft, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Summarize", color = MintSoft)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.runScreenContextHelper(
                                    "Translate Screen",
                                    "Translate all visible text on this screen into clear English while preserving key meanings."
                                )
                            },
                            enabled = !isAnalyzing,
                            border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.55f))
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Translate", color = CoralAccent)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.runScreenContextHelper(
                                    "Suggest Reply",
                                    "Suggest 3 short, natural, polite replies relevant to the conversation or input shown on screen."
                                )
                            },
                            enabled = !isAnalyzing,
                            border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f))
                        ) {
                            Text("Suggest Reply", color = EmeraldGlow)
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.runScreenContextHelper(
                                    "Step-by-Step Guide",
                                    "Explain step by step what the user should tap or do next on this screen."
                                )
                            },
                            enabled = !isAnalyzing,
                            border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.65f))
                        ) {
                            Text("Guide Me", color = TextPrimary)
                        }
                    }

                    OutlinedTextField(
                        value = aiQuestionInput,
                        onValueChange = { aiQuestionInput = it },
                        label = { Text("Ask AI about the current screen") },
                        placeholder = { Text("e.g., What button should I press to export?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { viewModel.askAiAboutScreen(aiQuestionInput) },
                        enabled = !isAnalyzing,
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("screen_guide_ask_ai_btn")
                    ) {
                        if (isAnalyzing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                        } else {
                            Icon(Icons.Filled.Psychology, contentDescription = null)
                        }
                        Spacer(Modifier.size(8.dp))
                        Text("Analyze Active Screen with Gemini")
                    }

                    if (aiGuidance.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CosmicObsidian.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiGuidance,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // 3. Pointer, Navigation, Scroll & Keyboard Controller
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = CoralAccent)
                        Text("Pointer, Navigation & Keyboard Control", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }

                    // System Nav
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { viewModel.navigateBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Back", color = TextPrimary)
                        }
                        OutlinedButton(onClick = { viewModel.navigateHome() }) {
                            Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Home", color = TextPrimary)
                        }
                        OutlinedButton(onClick = { viewModel.navigateRecents() }) {
                            Text("Switch App / Recents", color = MintSoft)
                        }
                    }

                    // 4-Way Scroll & Swipe
                    Text("Scroll & Swipe Gestures", style = MaterialTheme.typography.labelLarge, color = MintSoft)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = { viewModel.scrollDirection(ScrollDirection.UP) }) {
                            Icon(Icons.Filled.ExpandLess, contentDescription = null, tint = MintSoft, modifier = Modifier.size(16.dp))
                            Text("Scroll Up", color = MintSoft)
                        }
                        OutlinedButton(onClick = { viewModel.scrollDirection(ScrollDirection.DOWN) }) {
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = MintSoft, modifier = Modifier.size(16.dp))
                            Text("Scroll Down", color = MintSoft)
                        }
                        OutlinedButton(onClick = { viewModel.swipeDirection(ScrollDirection.LEFT) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Swipe Left", color = CoralAccent)
                        }
                        OutlinedButton(onClick = { viewModel.swipeDirection(ScrollDirection.RIGHT) }) {
                            Text("Swipe Right", color = CoralAccent)
                            Spacer(Modifier.size(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(14.dp))
                        }
                    }

                    // Tap by Label
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = tapLabelInput,
                            onValueChange = { tapLabelInput = it },
                            label = { Text("Tap element by label") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { viewModel.tapByLabel(tapLabelInput) },
                            enabled = tapLabelInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Tap")
                        }
                    }

                    // Pointer Tap by Coordinates
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = coordXInput,
                            onValueChange = { coordXInput = it.filter { c -> c.isDigit() } },
                            label = { Text("X px") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = coordYInput,
                            onValueChange = { coordYInput = it.filter { c -> c.isDigit() } },
                            label = { Text("Y px") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val x = coordXInput.toFloatOrNull()
                                val y = coordYInput.toFloatOrNull()
                                if (x != null && y != null) {
                                    viewModel.tapCoordinates(x, y)
                                }
                            },
                            enabled = coordXInput.isNotBlank() && coordYInput.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Pointer Tap", color = CoralAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Keyboard Type, Paste, Enter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = textEntryInput,
                            onValueChange = { textEntryInput = it },
                            label = { Text("Type into focused input") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { viewModel.inputText(textEntryInput) },
                            enabled = textEntryInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Type")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.pasteFromClipboard() },
                            border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Paste Clipboard", color = CoralAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { viewModel.submitKeyboardEnter() },
                            border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Send / Enter", color = EmeraldGlow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // App Launcher & Switcher
                    Text("App Launcher & Cross-App Runner", style = MaterialTheme.typography.labelLarge, color = CoralAccent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DeviceAutomationHelper.supportedAppNames().take(8).forEach { app ->
                            FilterChip(
                                selected = workflowApp == app,
                                onClick = { workflowApp = app },
                                leadingIcon = { Icon(Icons.Filled.Apps, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                label = { Text(app) }
                            )
                        }
                    }
                    Button(
                        onClick = { viewModel.runGuidedWorkflow(workflowApp, tapLabelInput, scrollAfterOpen = false) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = CosmicObsidian),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Open $workflowApp & Inspect Screen")
                    }
                }
            }

            // 4. Smart Quick Macros / Saved Routines
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("screen_guide_macros_card")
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
                            Text("Smart Quick Macros", style = MaterialTheme.typography.titleMedium, color = CoralAccent)
                            Text("Run multi-step routines with 1 tap or voice", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        OutlinedButton(
                            onClick = { showAddMacroDialog = true },
                            border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.65f))
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Add", color = CoralAccent)
                        }
                    }

                    Text(
                        text = "Quick Shortcut Templates",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintSoft
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Summarize Screen" to {
                                viewModel.runScreenContextHelper(
                                    modeLabel = "Summarize Screen",
                                    promptInstruction = "Summarize what is currently visible on this screen cleanly."
                                )
                            },
                            "Translate Screen" to {
                                viewModel.runScreenContextHelper(
                                    modeLabel = "Translate Screen",
                                    promptInstruction = "Translate all readable text on this screen into clear English."
                                )
                            },
                            "Read & Scroll Feed" to {
                                viewModel.scrollDirection(ScrollDirection.DOWN)
                            },
                            "Open Settings & Check" to {
                                viewModel.openAccessibilitySettings()
                            }
                        ).forEach { (label, action) ->
                            FilterChip(
                                selected = false,
                                onClick = action,
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("screen_macro_template_${label.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    if (macros.isEmpty()) {
                        Text("No saved macros yet. Tap Add to build one.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    } else {
                        macros.forEach { macro ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, CosmicCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(macro.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("Voice trigger: \"${macro.triggerPhrase}\"", style = MaterialTheme.typography.labelSmall, color = MintSoft)
                                        Text(
                                            text = macro.stepsText.replace("\n", " -> "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { viewModel.runSavedMacro(macro) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = CosmicObsidian),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Run macro", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(2.dp))
                                        Text("Run")
                                    }
                                    IconButton(onClick = { viewModel.deleteMacro(macro.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete macro", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Action & Event Log (with Replay & Clear)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("screen_guide_logs_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Action & Event Log",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MintSoft
                        )
                        if (logs.isNotEmpty()) {
                            TextButton(onClick = { viewModel.clearLogs() }) {
                                Icon(Icons.Filled.Delete, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Clear", color = CrimsonAlert)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CosmicObsidian.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 84.dp, max = 260.dp)
                    ) {
                        if (logs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "No device or UI actions recorded yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        } else {
                            val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                logs.take(16).forEach { entry ->
                                    val badgeColor = if (entry.success) EmeraldGlow else CrimsonAlert
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CosmicCard.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, CosmicCardBorder.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = badgeColor.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = if (entry.success) "OK" else "STOP/ERR",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = badgeColor,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${fmt.format(Date(entry.timestampMs))} • ${entry.action}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (entry.replayAction != null) {
                                                    IconButton(
                                                        onClick = { viewModel.replayLogEntry(entry) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Refresh,
                                                            contentDescription = "Replay action",
                                                            tint = MintSoft,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = entry.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (entry.isAlert) CrimsonAlert else TextSecondary,
                                                lineHeight = 18.sp,
                                                softWrap = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            containerColor = CosmicCard,
            title = { Text("Enable Accessibility Screen Control", color = TextPrimary) },
            text = {
                Text(
                    "Nehastyle AI uses Android AccessibilityService strictly when enabled by you to inspect active UI elements and perform guided taps, scrolling, navigation, or text input. Protected banking/secure screens remain blocked by Android OS.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConsentDialog = false
                        viewModel.openAccessibilitySettings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary)
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConsentDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showScreenCaptureConsentDialog) {
        AlertDialog(
            onDismissRequest = { showScreenCaptureConsentDialog = false },
            containerColor = CosmicCard,
            title = { Text("Allow Visual Screen Capture?", color = TextPrimary) },
            text = {
                Text(
                    "When you ask Nehastyle to analyze, summarize, or translate your screen, Android 11+ Accessibility screenshot capture will capture one visual frame with your consent. You can revoke this anytime or tap STOP ALL ACTIONS.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showScreenCaptureConsentDialog = false
                        viewModel.setScreenCaptureConsent(true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary)
                ) {
                    Text("Allow Capture")
                }
            },
            dismissButton = {
                TextButton(onClick = { showScreenCaptureConsentDialog = false }) {
                    Text("Not Now", color = TextSecondary)
                }
            }
        )
    }

    if (showAddMacroDialog) {
        var macroName by remember { mutableStateOf("") }
        var triggerPhrase by remember { mutableStateOf("") }
        var stepsText by remember { mutableStateOf("OPEN:YouTube\nWAIT:1200\nSCROLL:DOWN") }
        AlertDialog(
            onDismissRequest = { showAddMacroDialog = false },
            containerColor = CosmicCard,
            title = { Text("Create Smart Quick Macro", color = TextPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = macroName,
                        onValueChange = { macroName = it },
                        label = { Text("Macro Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = triggerPhrase,
                        onValueChange = { triggerPhrase = it },
                        label = { Text("Voice Trigger Phrase") },
                        placeholder = { Text("e.g., check feed") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = stepsText,
                        onValueChange = { stepsText = it },
                        label = { Text("Steps (one per line)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Tokens: OPEN:<app>, TAP:<label>, SCROLL:<UP|DOWN|LEFT|RIGHT>, SWIPE:<dir>, TYPE:<text>, PASTE, ENTER, BACK, HOME, WAIT:<ms>, INSPECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveNewMacro(macroName, triggerPhrase, stepsText)
                        showAddMacroDialog = false
                    },
                    enabled = macroName.isNotBlank() && stepsText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary)
                ) {
                    Text("Save Macro")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMacroDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
