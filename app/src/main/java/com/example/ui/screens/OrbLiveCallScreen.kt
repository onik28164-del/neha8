package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AnimatedAiOrb
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.components.UiCopy
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.Mic
import com.example.ui.theme.MicOff
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RecordVoiceOver
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.Stop
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VolumeUp
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.AssistantViewModel
import com.example.ui.viewmodel.OrbPhase

@Composable
fun OrbLiveCallScreen(
    viewModel: AssistantViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isListening by viewModel.voiceRecognizer.isListening.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceRecognizer.rmsLevel.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.audioPlayback.isSpeaking.collectAsStateWithLifecycle()
    val isPaused by viewModel.audioPlayback.isPaused.collectAsStateWithLifecycle()
    val speakingAmp by viewModel.audioPlayback.speakingAmplitude.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val liveCallActive by viewModel.liveCallActive.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val deviceResources by viewModel.deviceResources.collectAsStateWithLifecycle()

    var showAudioMixer by remember { mutableStateOf(false) }

    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasMicPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val micPulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "mic_alpha"
    )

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

            AnimatedVisibility(visible = isListening && !isMuted) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CrimsonAlert.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .testTag("mic_recording_indicator")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .alpha(micPulseAlpha)
                                .background(CrimsonAlert, CircleShape)
                        )
                        Text(
                            text = "MIC LIVE • Listening",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                }
            }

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
                color = if (errorMsg != null) CrimsonAlert.copy(alpha = 0.22f) else CosmicCardElevated.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, statusAccent.copy(alpha = if (errorMsg != null) 0.85f else 0.48f)),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 520.dp)
                    .testTag("voice_home_status")
            ) {
                Text(
                    text = when {
                        errorMsg != null -> errorMsg!!
                        isPaused -> "Speech paused • Tap Resume or Speak"
                        isSpeaking -> uiCopy.speakingInterruptLabel
                        isThinking -> uiCopy.thinkingLabel
                        isListening -> uiCopy.listeningLabel
                        liveCallActive && isMuted -> uiCopy.micMutedLabel
                        statusMessage.isNotBlank() -> statusMessage
                        else -> uiCopy.tapOrbPrompt
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = MaterialTheme.typography.titleMedium.lineHeight
                    ),
                    color = when {
                        errorMsg != null -> TextPrimary
                        orbPhase == OrbPhase.SPEAKING -> CoralAccent
                        orbPhase == OrbPhase.THINKING -> CoralAccent
                        orbPhase == OrbPhase.LISTENING -> MintSoft
                        else -> TextPrimary
                    },
                    softWrap = true,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }

            AnimatedVisibility(visible = showAudioMixer) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicCard.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                        .testTag("live_audio_mixer_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Voice Volume", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("${(prefs.voiceVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        }
                        Slider(
                            value = prefs.voiceVolume,
                            onValueChange = viewModel::setVoiceVolume,
                            valueRange = 0.0f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricBlue)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Speed", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text(String.format("%.2fx", prefs.voiceSpeed), style = MaterialTheme.typography.labelMedium, color = CoralAccent)
                        }
                        Slider(
                            value = prefs.voiceSpeed,
                            onValueChange = viewModel::setVoiceSpeed,
                            valueRange = 0.75f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = CoralAccent, activeTrackColor = RosePrimary)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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

                if (isSpeaking || isPaused) {
                    Surface(
                        shape = CircleShape,
                        color = CosmicCardElevated.copy(alpha = 0.94f),
                        border = BorderStroke(1.25.dp, ElectricCyan.copy(alpha = 0.75f)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        IconButton(
                            onClick = {
                                if (isPaused) viewModel.resumeVoicePlayback() else viewModel.pauseVoicePlayback()
                            },
                            modifier = Modifier.testTag("live_pause_resume_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isPaused) "Resume speech" else "Pause speech",
                                tint = ElectricCyan
                            )
                        }
                    }
                }

                if (liveCallActive || isSpeaking || isPaused) {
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
                            contentColor = Color.White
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

                Surface(
                    shape = CircleShape,
                    color = if (showAudioMixer) ElectricBlue.copy(alpha = 0.22f) else CosmicCardElevated.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, if (showAudioMixer) ElectricCyan else CosmicCardBorder),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(
                        onClick = { showAudioMixer = !showAudioMixer },
                        modifier = Modifier.testTag("live_volume_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "Voice volume and speed",
                            tint = if (showAudioMixer) ElectricCyan else TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1.15f))
        }
    }
}
