package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import com.example.ui.theme.MusicNote
import com.example.ui.theme.Pause
import androidx.compose.material.icons.filled.PlayArrow
import com.example.ui.theme.SkipNext
import com.example.ui.theme.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automation.DeviceAutomationHelper
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.AssistantViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CallAndDeviceScreen(
    viewModel: AssistantViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    var songQuery by remember { mutableStateOf("Lo-Fi Chill Focus Beats") }
    var actionNote by remember { mutableStateOf<String?>(null) }

    val callPermsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val phoneGranted = results[Manifest.permission.READ_PHONE_STATE] == true
        viewModel.setIncomingCallAssistantEnabled(phoneGranted)
        actionNote = if (phoneGranted) {
            "Incoming call permissions granted."
        } else {
            "Phone state permission is needed for live incoming call alerts."
        }
    }

    val voiceConfirmPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setIncomingCallVoiceConfirm(granted)
        actionNote = if (granted) {
            "Microphone enabled for hands-free call voice confirmation."
        } else {
            "Microphone permission is required for hands-free voice confirmation."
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
                subtitle = "Calls & Device",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            AnimatedVisibility(visible = actionNote != null) {
                actionNote?.let { note ->
                    Surface(
                        onClick = { actionNote = null },
                        shape = RoundedCornerShape(14.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(note, style = MaterialTheme.typography.bodyMedium, color = MintSoft, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            // 1. Smart Incoming Call Assistant & Privacy Controls
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, tint = EmeraldGlow)
                        Text("Smart Incoming Call Assistant", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Caller Voice Alerts", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text("Announces caller name when phone rings", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(
                            checked = prefs.incomingCallAssistantEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val perms = buildList {
                                        add(Manifest.permission.READ_PHONE_STATE)
                                        add(Manifest.permission.READ_CONTACTS)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            add(Manifest.permission.ANSWER_PHONE_CALLS)
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }.toTypedArray()
                                    callPermsLauncher.launch(perms)
                                } else {
                                    viewModel.setIncomingCallAssistantEnabled(false)
                                }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice Confirmation (\"Yes\" / \"No\")", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text("Ask before answering or declining calls", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(
                            checked = prefs.incomingCallVoiceConfirm,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        viewModel.setIncomingCallVoiceConfirm(true)
                                    } else {
                                        voiceConfirmPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                } else {
                                    viewModel.setIncomingCallVoiceConfirm(false)
                                }
                            }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Privacy guarantee: Calls are never recorded or uploaded.",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGlow
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.triggerSimulatedIncomingCall("Alex") },
                        border = BorderStroke(1.dp, EmeraldGlow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_incoming_call_btn")
                    ) {
                        Text("Test Incoming Call Prompt (Alex)", color = MintSoft)
                    }
                }
            }

            // 2. Supported App Launcher
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Automatic App Launcher", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("WhatsApp", "YouTube", "Facebook", "Instagram", "Settings", "Camera", "Gallery").forEach { appName ->
                            OutlinedButton(
                                onClick = {
                                    val res = DeviceAutomationHelper.openApp(context, appName)
                                    actionNote = res.getOrElse { it.localizedMessage }
                                },
                                border = BorderStroke(1.dp, CosmicCardBorder),
                                modifier = Modifier.testTag("launch_${appName.lowercase()}")
                            ) {
                                Text(appName, color = TextPrimary)
                            }
                        }
                    }
                }
            }

            // 3. YouTube Music Control
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = CoralAccent)
                        Text("YouTube Music Control", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }

                    OutlinedTextField(
                        value = songQuery,
                        onValueChange = { songQuery = it },
                        label = { Text("Song or Video Search") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val res = DeviceAutomationHelper.controlYouTubeMusic(context, "PLAY", songQuery)
                            actionNote = res.getOrElse { it.localizedMessage ?: "Playback failed" }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Search & Play on YouTube")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(onClick = {
                            actionNote = DeviceAutomationHelper.controlYouTubeMusic(context, "PAUSE", null)
                                .getOrElse { it.localizedMessage ?: "Media control failed" }
                        }) {
                            Icon(Icons.Filled.Pause, contentDescription = "Pause music", tint = MintSoft)
                        }
                        IconButton(onClick = {
                            actionNote = DeviceAutomationHelper.controlYouTubeMusic(context, "RESUME", null)
                                .getOrElse { it.localizedMessage ?: "Media control failed" }
                        }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Resume music", tint = EmeraldGlow)
                        }
                        IconButton(onClick = {
                            actionNote = DeviceAutomationHelper.controlYouTubeMusic(context, "NEXT", null)
                                .getOrElse { it.localizedMessage ?: "Media control failed" }
                        }) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Next track", tint = MintSoft)
                        }
                        IconButton(onClick = {
                            actionNote = DeviceAutomationHelper.controlYouTubeMusic(context, "STOP", null)
                                .getOrElse { it.localizedMessage ?: "Media control failed" }
                        }) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop music", tint = CoralAccent)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
