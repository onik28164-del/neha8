package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import com.example.ui.theme.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import com.example.ui.theme.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import com.example.ui.theme.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automation.ProductivitySystemHelper
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import com.example.data.remote.firestore.CloudWorkflow
import com.example.ui.viewmodel.ClipboardActionKind
import com.example.ui.viewmodel.PlatformViewModel
import com.example.ui.viewmodel.WorkspaceViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartRoutinesScreen(
    viewModel: WorkspaceViewModel,
    onBack: () -> Unit,
    platformVm: PlatformViewModel? = null
) {
    val context = LocalContext.current
    val macros by viewModel.macros.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val macroOutput by viewModel.macroOutput.collectAsStateWithLifecycle()
    val isRunningMacro by viewModel.isRunningMacro.collectAsStateWithLifecycle()
    val clipboardResult by viewModel.clipboardResult.collectAsStateWithLifecycle()
    val isProcessingClipboard by viewModel.isProcessingClipboard.collectAsStateWithLifecycle()
    val currentLocation by viewModel.currentLocation.collectAsStateWithLifecycle()
    val statusBanner by viewModel.routineStatusBanner.collectAsStateWithLifecycle()
    val cloudWorkflows = platformVm?.workflows?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val cloudStatus = platformVm?.statusBanner?.collectAsStateWithLifecycle()?.value
    val cloudError = platformVm?.errorBanner?.collectAsStateWithLifecycle()?.value

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Macros, 1 = Reminders, 2 = Clipboard AI, 3 = Cloud Flows
    var wfName by remember { mutableStateOf("") }
    var wfTriggerPhrase by remember { mutableStateOf("") }
    var wfTriggerType by remember { mutableStateOf("VOICE") }
    var wfSteps by remember { mutableStateOf("") }
    var wfRequireConfirm by remember { mutableStateOf(true) }
    var pendingConfirmWorkflow by remember { mutableStateOf<CloudWorkflow?>(null) }

    var macroName by remember { mutableStateOf("") }
    var macroTrigger by remember { mutableStateOf("") }
    var macroSteps by remember { mutableStateOf("") }

    var reminderTitle by remember { mutableStateOf("") }
    var reminderType by remember { mutableStateOf("LOCATION") }
    var reminderTriggerValue by remember { mutableStateOf("Office") }
    var locationDeniedNotice by remember { mutableStateOf(false) }

    var clipboardText by remember { mutableStateOf("") }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationDeniedNotice = !granted
        if (granted) {
            viewModel.captureCurrentLocation()
        }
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
                subtitle = "Smart Routines",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            val activeNotice = cloudError ?: cloudStatus ?: statusBanner
            AnimatedVisibility(visible = activeNotice != null) {
                activeNotice?.let { msg ->
                    val isErr = msg == cloudError
                    Surface(
                        onClick = {
                            viewModel.clearRoutineBanner()
                            platformVm?.clearBanners()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = (if (isErr) CrimsonAlert else EmeraldGlow).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, (if (isErr) CrimsonAlert else EmeraldGlow).copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(msg, color = if (isErr) CrimsonAlert else MintSoft, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Voice Macros", "Reminders", "Clipboard AI", "Cloud Flows").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("routines_tab_$idx")
                    )
                }
            }

            if (selectedTab == 0) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Create Multi-Step Voice Macro", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        OutlinedTextField(
                            value = macroName,
                            onValueChange = { macroName = it },
                            label = { Text("Macro Name") },
                            placeholder = { Text("e.g., Evening Wind-Down") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("macro_name_input")
                        )
                        OutlinedTextField(
                            value = macroTrigger,
                            onValueChange = { macroTrigger = it },
                            label = { Text("Voice Trigger Phrase") },
                            placeholder = { Text("e.g., wind down") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = macroSteps,
                            onValueChange = { macroSteps = it },
                            label = { Text("Workflow Steps (one per line)") },
                            placeholder = { Text("Summarize unread reminders\nSet 7:00 AM alarm\nPlay calm lo-fi") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("macro_steps_input")
                        )
                        Button(
                            onClick = {
                                viewModel.createMacro(macroName, macroTrigger, macroSteps)
                                macroName = ""
                                macroTrigger = ""
                                macroSteps = ""
                            },
                            enabled = macroName.isNotBlank() && macroSteps.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_macro_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Save Macro", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                macros.forEach { macro ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = MintSoft)
                                Spacer(Modifier.size(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(macro.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Trigger: \"${macro.triggerPhrase}\"", style = MaterialTheme.typography.labelSmall, color = CoralAccent)
                                }
                                IconButton(
                                    onClick = { viewModel.deleteMacro(macro.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete macro", tint = CrimsonAlert)
                                }
                            }
                            Text(macro.stepsText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Button(
                                onClick = { viewModel.runMacro(macro, speakBrief = true) },
                                enabled = !isRunningMacro,
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_macro_${macro.id}")
                            ) {
                                if (isRunningMacro) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                                } else {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                }
                                Spacer(Modifier.size(6.dp))
                                Text("Run Macro Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                if (macroOutput.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Macro Execution Brief", style = MaterialTheme.typography.titleMedium, color = EmeraldGlow)
                            Text(macroOutput, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }

            if (selectedTab == 1) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Location & Activity-Aware Reminders", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("LOCATION", "ACTIVITY", "TIME").forEach { kind ->
                                FilterChip(
                                    selected = reminderType == kind,
                                    onClick = { reminderType = kind },
                                    label = { Text(kind) }
                                )
                            }
                        }

                        if (reminderType == "LOCATION") {
                            OutlinedButton(
                                onClick = {
                                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    if (fine || coarse) {
                                        locationDeniedNotice = false
                                        viewModel.captureCurrentLocation()
                                    } else {
                                        locationPermLauncher.launch(
                                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                        )
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("capture_location_btn")
                            ) {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = MintSoft)
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = currentLocation?.let {
                                        "GPS Attached (${String.format("%.4f", it.latitude)}, ${String.format("%.4f", it.longitude)})"
                                    } ?: "Capture Foreground Location",
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (locationDeniedNotice) {
                                Text(
                                    text = "Location permission denied — fallback active: reminder will be tracked as a manual/activity check-in.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGlow
                                )
                            }
                        }

                        OutlinedTextField(
                            value = reminderTitle,
                            onValueChange = { reminderTitle = it },
                            label = { Text("Reminder Title") },
                            placeholder = { Text("e.g., Pick up groceries or review sprint PR") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
                        )
                        OutlinedTextField(
                            value = reminderTriggerValue,
                            onValueChange = { reminderTriggerValue = it },
                            label = {
                                Text(
                                    when (reminderType) {
                                        "LOCATION" -> "Place Label (e.g., Home, Office)"
                                        "ACTIVITY" -> "Activity (e.g., Commuting, Workout, At Desk)"
                                        else -> "Time (e.g., 08:30 AM)"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                viewModel.addSmartReminder(
                                    title = reminderTitle,
                                    triggerType = reminderType,
                                    triggerValue = reminderTriggerValue,
                                    attachCurrentLocation = reminderType == "LOCATION"
                                )
                                reminderTitle = ""
                            },
                            enabled = reminderTitle.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_reminder_btn")
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Save Smart Reminder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                reminders.forEach { rem ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, if (rem.isCompleted) EmeraldGlow.copy(alpha = 0.5f) else CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = rem.isCompleted,
                                onCheckedChange = { viewModel.toggleReminder(rem) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                val coordText = if (rem.latitude != null && rem.longitude != null) {
                                    " • GPS (${String.format("%.3f", rem.latitude)}, ${String.format("%.3f", rem.longitude)})"
                                } else ""
                                Text("${rem.triggerType}: ${rem.triggerValue}$coordText", style = MaterialTheme.typography.labelSmall, color = MintSoft)
                            }
                            IconButton(
                                onClick = { viewModel.deleteReminder(rem.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }

            if (selectedTab == 2) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Clipboard & Screen-Context Actions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Paste or read your latest copied text/link on demand to summarize, translate, explain, or save.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                val res = ProductivitySystemHelper.readClipboardText(context)
                                res.onSuccess { clipboardText = it }
                                    .onFailure {
                                        clipboardText = ""
                                    }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("read_clipboard_btn")
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = MintSoft)
                            Spacer(Modifier.size(6.dp))
                            Text("Read System Clipboard", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedTextField(
                            value = clipboardText,
                            onValueChange = { clipboardText = it },
                            label = { Text("Copied Text, Article, or Link") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("clipboard_input")
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ClipboardActionKind.entries.forEach { action ->
                                Button(
                                    onClick = { viewModel.runClipboardAction(clipboardText, action) },
                                    enabled = !isProcessingClipboard && clipboardText.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (action == ClipboardActionKind.SAVE_MEMORY) EmeraldGlow else RosePrimary,
                                        contentColor = if (action == ClipboardActionKind.SAVE_MEMORY) CosmicObsidian else TextPrimary
                                    ),
                                    modifier = Modifier.height(48.dp).testTag("clipboard_action_${action.name.lowercase()}")
                                ) {
                                    Text(action.label)
                                }
                            }
                        }
                        if (isProcessingClipboard) {
                            CircularProgressIndicator(color = RosePrimary, modifier = Modifier.size(24.dp))
                        }
                        if (clipboardResult.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MintSoft, modifier = Modifier.size(18.dp))
                                    Text(clipboardResult, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
            if (selectedTab == 3) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("If / Then Automation Builder", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Trigger workflows explicitly with user confirmation. No hidden background screen tapping.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("VOICE", "SCHEDULE", "APP_EVENT", "MANUAL").forEach { kind ->
                                FilterChip(
                                    selected = wfTriggerType == kind,
                                    onClick = { wfTriggerType = kind },
                                    label = { Text(kind) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = wfName,
                            onValueChange = { wfName = it },
                            label = { Text("Workflow Name") },
                            placeholder = { Text("e.g., Morning News & Timer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("workflow_name_input")
                        )
                        OutlinedTextField(
                            value = wfTriggerPhrase,
                            onValueChange = { wfTriggerPhrase = it },
                            label = { Text("Trigger Condition / Voice Command") },
                            placeholder = { Text("e.g., start my day") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("workflow_trigger_input")
                        )
                        OutlinedTextField(
                            value = wfSteps,
                            onValueChange = { wfSteps = it },
                            label = { Text("Action Steps (one per line)") },
                            placeholder = { Text("Open Clock\nSet timer 15 minutes") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("workflow_steps_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Confirm before execution", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Switch(checked = wfRequireConfirm, onCheckedChange = { wfRequireConfirm = it })
                        }
                        Button(
                            onClick = {
                                platformVm?.saveWorkflow(
                                    name = wfName.trim(),
                                    triggerPhrase = wfTriggerPhrase.trim(),
                                    triggerType = wfTriggerType,
                                    steps = wfSteps.trim(),
                                    requireConfirm = wfRequireConfirm
                                )
                                wfName = ""
                                wfTriggerPhrase = ""
                                wfSteps = ""
                            },
                            enabled = platformVm != null && wfName.isNotBlank() && wfSteps.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_cloud_workflow_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text(if (platformVm == null) "Sign in to Save Cloud Flows" else "Save Cloud Workflow")
                        }
                    }
                }

                cloudWorkflows.forEach { wf ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, if (wf.enabled) EmeraldGlow.copy(alpha = 0.55f) else CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(wf.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = "${wf.triggerType}: ${wf.triggerPhrase.ifBlank { "Manual" }} • ${wf.runCount} runs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MintSoft
                                    )
                                }
                                Switch(
                                    checked = wf.enabled,
                                    onCheckedChange = { platformVm?.toggleWorkflowEnabled(wf) }
                                )
                                IconButton(
                                    onClick = { platformVm?.deleteWorkflow(wf.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete workflow", tint = CrimsonAlert)
                                }
                            }
                            Text(wf.actionSteps, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Button(
                                onClick = {
                                    if (wf.requireConfirmation) pendingConfirmWorkflow = wf
                                    else platformVm?.executeWorkflowNow(wf)
                                },
                                enabled = wf.enabled,
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text(if (wf.requireConfirmation) "Confirm & Run" else "Run Workflow")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    pendingConfirmWorkflow?.let { wf ->
        AlertDialog(
            onDismissRequest = { pendingConfirmWorkflow = null },
            containerColor = CosmicCard,
            title = { Text("Run Automation Workflow?", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${wf.name} (${wf.triggerType})", style = MaterialTheme.typography.titleSmall, color = CoralAccent)
                    Text(wf.actionSteps, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        platformVm?.executeWorkflowNow(wf)
                        pendingConfirmWorkflow = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White)
                ) {
                    Text("Run Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmWorkflow = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
