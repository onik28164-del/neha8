package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AnimatedAiOrb
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.components.UiCopy
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.Mic
import com.example.ui.theme.MicOff
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RecordVoiceOver
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.Stop
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.AssistantViewModel
import com.example.ui.viewmodel.OrbPhase

@Composable
fun OrbLiveCallScreen(
    viewModel: AssistantViewModel
) {
    val context = LocalContext.current
    val isListening by viewModel.voiceRecognizer.isListening.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceRecognizer.rmsLevel.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.audioPlayback.isSpeaking.collectAsStateWithLifecycle()
    val speakingAmp by viewModel.audioPlayback.speakingAmplitude.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val liveCallActive by viewModel.liveCallActive.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val deviceResources by viewModel.deviceResources.collectAsStateWithLifecycle()

    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPerm = granted
        if (granted) {
            viewModel.toggleLiveCallMode(true)
        }
    }

    val orbPhase = viewModel.getCurrentOrbPhase(isListening, isSpeaking, isThinking)
    val orbEnergy = when (orbPhase) {
        OrbPhase.LISTENING -> rmsLevel
        OrbPhase.SPEAKING -> speakingAmp
        OrbPhase.THINKING -> 0.55f
        OrbPhase.IDLE -> 0.1f
    }

    val uiCopy = UiCopy.forLanguage(prefs.primaryLanguage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NehastyleBrandHeader(
                subtitle = "Voice Assistant",
                showBackButton = false,
                showApiSettingsButton = false
            )

            Spacer(modifier = Modifier.weight(1f))

            AnimatedAiOrb(
                phase = orbPhase,
                audioLevel = orbEnergy,
                lowPowerMode = prefs.batterySaverMode || deviceResources.osBatterySaverActive,
                onClick = {
                    if (isSpeaking) {
                        viewModel.interruptAndListen(hasMicPerm)
                    } else if (!hasMicPerm) {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        viewModel.toggleLiveCallMode(true)
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            val statusAccent = when {
                errorMsg != null -> CrimsonAlert
                orbPhase == OrbPhase.SPEAKING -> RosePrimary
                orbPhase == OrbPhase.THINKING -> CoralAccent
                orbPhase == OrbPhase.LISTENING -> EmeraldGlow
                else -> RosePrimary
            }

            Surface(
                onClick = { if (errorMsg != null) viewModel.clearError() },
                enabled = errorMsg != null,
                shape = RoundedCornerShape(20.dp),
                color = CosmicCardElevated.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.48f)),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .testTag("voice_home_status")
            ) {
                Text(
                    text = when {
                        errorMsg != null -> errorMsg!!
                        isSpeaking -> uiCopy.speakingInterruptLabel
                        isThinking -> uiCopy.thinkingLabel
                        isListening -> uiCopy.listeningLabel
                        liveCallActive && isMuted -> uiCopy.micMutedLabel
                        statusMessage.isNotBlank() -> statusMessage
                        else -> uiCopy.tapOrbPrompt
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = when {
                        errorMsg != null -> CrimsonAlert
                        orbPhase == OrbPhase.SPEAKING -> CoralAccent
                        orbPhase == OrbPhase.THINKING -> CoralAccent
                        orbPhase == OrbPhase.LISTENING -> MintSoft
                        else -> TextPrimary
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = CosmicCardElevated.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.25.dp,
                        if (isMuted) CrimsonAlert else EmeraldGlow.copy(alpha = 0.72f)
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(
                        onClick = { viewModel.toggleMute() },
                        modifier = Modifier.testTag("live_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = if (isMuted) "Unmute microphone" else "Mute microphone",
                            tint = if (isMuted) CrimsonAlert else MintSoft
                        )
                    }
                }

                if (liveCallActive || isSpeaking) {
                    OutlinedButton(
                        onClick = { viewModel.stopLiveCallMode() },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CosmicCardElevated.copy(alpha = 0.90f),
                            contentColor = TextPrimary
                        ),
                        border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(RosePrimary, EmeraldGlow))),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("live_stop_button")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, tint = RosePrimary)
                        Spacer(Modifier.size(8.dp))
                        Text(uiCopy.tapToStop, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Button(
                        onClick = {
                            if (!hasMicPerm) {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                viewModel.toggleLiveCallMode(true)
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RosePrimary,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("live_start_button")
                    ) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(uiCopy.startLiveCall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1.15f))
        }
    }
}
