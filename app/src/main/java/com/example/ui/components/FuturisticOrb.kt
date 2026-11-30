package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.example.ui.theme.GraphicEq
import com.example.ui.theme.Mic
import com.example.ui.theme.Psychology
import androidx.compose.material.icons.filled.Settings
import com.example.ui.theme.VolumeUp
import com.example.ui.theme.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicDeepNavy
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.OrbPhase
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun NehastyleBrandHeader(
    subtitle: String = "AI Assistant",
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    showApiSettingsButton: Boolean = true,
    onApiSettingsClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            if (showBackButton) {
                Surface(
                    shape = CircleShape,
                    color = CosmicCard.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.48f)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .minimumInteractiveComponentSize()
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("header_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = if (showBackButton || showApiSettingsButton) 76.dp else 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = "Nehastyle Crown",
                    tint = RosePrimary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Nehastyle AI",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 25.sp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(RosePrimary, TextPrimary, EmeraldGlow)
                        )
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(listOf(Color.Transparent, RosePrimary))
                            )
                    )
                    Text(
                        text = subtitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = TextSecondary,
                            letterSpacing = 0.6.sp
                        )
                    )
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(listOf(EmeraldGlow, Color.Transparent))
                            )
                    )
                }
            }

            if (showApiSettingsButton) {
                Surface(
                    onClick = onApiSettingsClick,
                    shape = RoundedCornerShape(50),
                    color = CosmicCard.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(listOf(RosePrimary.copy(alpha = 0.72f), EmeraldGlow))
                    ),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .minimumInteractiveComponentSize()
                        .testTag("api_settings_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = CoralAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Keys",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedAiOrb(
    phase: OrbPhase,
    audioLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    lowPowerMode: Boolean = false
) {
    val isAnimating = phase != OrbPhase.IDLE
    val speedMultiplier = if (lowPowerMode) 3 else 1
    val rotation: Float
    val pulse: Float
    val wavePhase: Float

    if (isAnimating) {
        val infiniteTransition = rememberInfiniteTransition(label = "orb_anim")
        val animRotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = speedMultiplier * when (phase) {
                        OrbPhase.THINKING -> 2200
                        OrbPhase.SPEAKING -> 3400
                        OrbPhase.LISTENING -> 4200
                        OrbPhase.IDLE -> 8000
                    },
                    easing = LinearEasing
                )
            ),
            label = "orb_rotation"
        )
        val animPulse by infiniteTransition.animateFloat(
            initialValue = if (lowPowerMode) 0.97f else 0.92f,
            targetValue = if (lowPowerMode) 1.03f else 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400 * speedMultiplier, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_pulse"
        )
        val animWave by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200 * speedMultiplier, easing = LinearEasing)
            ),
            label = "wave_phase"
        )
        rotation = animRotation
        pulse = animPulse
        wavePhase = animWave
    } else {
        rotation = 28f
        pulse = 1.0f
        wavePhase = 0.6f
    }

    val effectiveEnergy = when (phase) {
        OrbPhase.IDLE -> 0.12f
        OrbPhase.LISTENING -> (0.28f + audioLevel * 0.72f).coerceIn(0.25f, 1f)
        OrbPhase.THINKING -> 0.55f
        OrbPhase.SPEAKING -> (0.35f + audioLevel * 0.65f).coerceIn(0.3f, 1f)
    }

    val orbBlue = com.example.ui.theme.ElectricBlue
    val orbCyan = com.example.ui.theme.ElectricCyan
    val orbPurple = com.example.ui.theme.ElectricPurple
    val orbCoreBase = CosmicDeepNavy
    val orbCoreOuter = CosmicObsidian
    val iconIdleColor = Color.White

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Left Cyan-to-Blue Spectrum Equalizer
            SpectrumBars(
                barCount = 9,
                energy = effectiveEnergy,
                phaseShift = wavePhase,
                colorStart = orbCyan,
                colorEnd = orbBlue,
                mirrored = false,
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
            )

            // Center Navy + Electric Blue, Purple & Cyan Holographic Orb
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(210.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClick)
                    .testTag("orb_main_button")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = size.minDimension * 0.36f * (pulse + effectiveEnergy * 0.08f)

                    // Outer ambient blue + purple + cyan glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                orbBlue.copy(alpha = 0.32f + effectiveEnergy * 0.24f),
                                orbPurple.copy(alpha = 0.20f),
                                orbCyan.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.50f
                        ),
                        radius = size.minDimension * 0.50f,
                        center = center
                    )

                    // Rotating electric plasma ring 1
                    rotate(degrees = rotation, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    orbBlue,
                                    orbCyan,
                                    orbPurple,
                                    orbBlue
                                ),
                                center = center
                            ),
                            radius = baseRadius * 1.14f,
                            center = center,
                            style = Stroke(width = 10f + effectiveEnergy * 8f)
                        )
                    }

                    // Counter-rotating inner energy ring
                    rotate(degrees = -rotation * 1.4f, pivot = center) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    orbCyan.copy(alpha = 0.92f),
                                    Color.Transparent,
                                    orbPurple.copy(alpha = 0.88f),
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            radius = baseRadius * 0.96f,
                            center = center,
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                    }

                    // Core futuristic navy glass sphere
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF14244C),
                                orbCoreBase.copy(alpha = 0.96f),
                                orbCoreOuter.copy(alpha = 0.98f)
                            ),
                            center = center,
                            radius = baseRadius * 0.88f
                        ),
                        radius = baseRadius * 0.88f,
                        center = center
                    )
                }

                Icon(
                    imageVector = when (phase) {
                        OrbPhase.IDLE -> Icons.Filled.Mic
                        OrbPhase.LISTENING -> Icons.Filled.Mic
                        OrbPhase.THINKING -> Icons.Filled.Psychology
                        OrbPhase.SPEAKING -> Icons.Filled.VolumeUp
                    },
                    contentDescription = when (phase) {
                        OrbPhase.IDLE -> "Tap to start voice conversation"
                        OrbPhase.LISTENING -> "Listening"
                        OrbPhase.THINKING -> "Thinking"
                        OrbPhase.SPEAKING -> "Speaking"
                    },
                    tint = when (phase) {
                        OrbPhase.SPEAKING -> orbCyan
                        OrbPhase.THINKING -> orbPurple
                        else -> iconIdleColor
                    },
                    modifier = Modifier.size(54.dp)
                )
            }

            // Right Purple-to-Cyan Spectrum Equalizer
            SpectrumBars(
                barCount = 9,
                energy = effectiveEnergy,
                phaseShift = wavePhase + 1.1f,
                colorStart = orbPurple,
                colorEnd = orbCyan,
                mirrored = true,
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Futuristic Holographic Portal Pedestal & Bottom Waveform
        OrbPedestalVisualizer(
            energy = effectiveEnergy,
            wavePhase = wavePhase,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 24.dp)
        )
    }
}

@Composable
private fun SpectrumBars(
    barCount: Int,
    energy: Float,
    phaseShift: Float,
    colorStart: Color,
    colorEnd: Color,
    mirrored: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val slotWidth = size.width / barCount
        val barWidth = (slotWidth * 0.48f).coerceAtLeast(5f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val idx = if (mirrored) i else (barCount - 1 - i)
            val envelope = 1f - (idx.toFloat() / barCount) * 0.65f
            val wave = (sin(phaseShift + i * 0.75f) + 1f) * 0.5f
            val barHeight = (size.height * (0.14f + energy * envelope * (0.35f + wave * 0.65f)))
                .coerceIn(10f, size.height * 0.92f)

            val x = i * slotWidth + (slotWidth - barWidth) / 2f
            val y = centerY - barHeight / 2f

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(colorStart, colorEnd)),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun OrbPedestalVisualizer(
    energy: Float,
    wavePhase: Float,
    modifier: Modifier = Modifier
) {
    val pedestalStart = RosePrimary
    val pedestalMid = EmeraldGlow
    val pedestalEnd = CoralAccent

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h * 0.42f)

        // Concentric perspective holographic pedestal ellipses
        for (ring in 1..3) {
            val rx = w * (0.20f + ring * 0.12f)
            val ry = h * (0.12f + ring * 0.08f)
            drawOval(
                brush = Brush.horizontalGradient(listOf(pedestalStart, pedestalMid, pedestalEnd)),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                alpha = (0.62f - ring * 0.15f).coerceAtLeast(0.18f),
                style = Stroke(width = 3f)
            )
        }

        // Bottom linear waveform strip
        val bars = 27
        val stripWidth = w * 0.68f
        val startX = (w - stripWidth) / 2f
        val step = stripWidth / bars
        val baseY = h * 0.84f

        for (i in 0 until bars) {
            val distFromMid = kotlin.math.abs(i - bars / 2) / (bars / 2f)
            val env = (1f - distFromMid * 0.8f)
            val wave = (sin(wavePhase * 1.3f + i * 0.55f) + 1f) * 0.5f
            val bh = (4f + energy * 24f * env * (0.3f + 0.7f * wave))
            val x = startX + i * step + step * 0.25f
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(pedestalStart, pedestalMid)),
                topLeft = Offset(x, baseY - bh / 2f),
                size = Size((step * 0.48f).coerceAtLeast(4f), bh),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}
