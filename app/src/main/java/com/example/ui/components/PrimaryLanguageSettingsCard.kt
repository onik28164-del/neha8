package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.security.PrimaryLanguage
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RecordVoiceOver
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.Translate
import com.example.ui.theme.VolumeUp

data class LocalizedUiStrings(
    val navHome: String = "Home",
    val navChat: String = "Chat",
    val navTools: String = "Tools",
    val navMemory: String = "Memory",
    val navSettings: String = "Settings",
    val orbSubtitle: String = "Flagship Voice AI",
    val tapOrbPrompt: String = "Tap the Orb to speak in any language",
    val listeningLabel: String = "Listening...",
    val thinkingLabel: String = "Thinking...",
    val speakingInterruptLabel: String = "Speaking (Tap Orb to Interrupt)...",
    val micMutedLabel: String = "Microphone Muted",
    val startLiveCall: String = "Start Voice Call",
    val tapToStop: String = "End Call",
    val textChatShortcut: String = "Text Chat",
    val photoAiShortcut: String = "Photo AI",
    val chatSubtitle: String = "Multilingual Chat",
    val chatEmptyHeadline: String = "Ask anything in any language",
    val chatInputPlaceholder: String = "Message Nehastyle AI...",
    val chatThinking: String = "Nehastyle is thinking...",
    val languageCardTitle: String = "Spoken & Conversation Language",
    val languageCardSubtitle: String = "Interface stays strictly English while AI understands & speaks Bengali, English, Hindi, Malay, Arabic & all world languages",
    val languageFeedbackTitle: String = "Active Voice Language",
    val languagePreviewAction: String = "Test Voice",
    val voiceConfirmationPhrase: String = "Multilingual voice engine is active. Speak naturally in any language and I will reply fluently."
)

object UiCopy {
    private val englishUi = LocalizedUiStrings()

    fun forLanguage(@Suppress("UNUSED_PARAMETER") language: PrimaryLanguage): LocalizedUiStrings = englishUi
}

@Composable
fun LanguageSettings(
    selectedLanguage: PrimaryLanguage,
    onSelectLanguage: (PrimaryLanguage) -> Unit,
    onPreviewVoice: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val copy = UiCopy.forLanguage(selectedLanguage)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CosmicCard,
        border = BorderStroke(1.dp, CosmicCardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("language_settings_section")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RosePrimary.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Translate,
                        contentDescription = "Voice Language Settings",
                        tint = RosePrimary,
                        modifier = Modifier.padding(9.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = copy.languageCardTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "English-only UI • Global multilingual voice",
                        style = MaterialTheme.typography.labelMedium,
                        color = CoralAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldGlow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("active_language_badge")
                ) {
                    Text(
                        text = selectedLanguage.englishLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MintSoft,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = copy.languageCardSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .testTag("language_radio_group"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrimaryLanguage.entries.forEach { lang ->
                    val isSelected = selectedLanguage == lang
                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) RosePrimary.copy(alpha = 0.14f) else CosmicObsidian.copy(alpha = 0.65f),
                        animationSpec = tween(durationMillis = 200),
                        label = "lang_radio_bg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) RosePrimary.copy(alpha = 0.85f) else CosmicCardBorder.copy(alpha = 0.8f),
                        animationSpec = tween(durationMillis = 200),
                        label = "lang_radio_border"
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = containerColor,
                        border = BorderStroke(if (isSelected) 1.25.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelectLanguage(lang) },
                                role = Role.RadioButton
                            )
                            .testTag("language_radio_${lang.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = RosePrimary,
                                    unselectedColor = TextSecondary
                                )
                            )
                            Text(
                                text = if (lang == PrimaryLanguage.AUTO) {
                                    "Auto-Detect (All World Languages)"
                                } else {
                                    lang.englishLabel
                                },
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (lang == PrimaryLanguage.AUTO) "Universal" else lang.speechLocale,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) CoralAccent else TextSecondary
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "${lang.englishLabel} selected",
                                    tint = EmeraldGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedLanguage,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                },
                label = "language_feedback_banner"
            ) { activeLang ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RosePrimary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_immediate_feedback")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = EmeraldGlow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${activeLang.englishLabel} Active",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintSoft
                                )
                            }
                            Text(
                                text = if (activeLang == PrimaryLanguage.AUTO) {
                                    "Speak or type in Bengali, English, Hindi, Malay, Arabic, or any language — Nehastyle replies in that exact language."
                                } else {
                                    "Replies and voice synthesis prioritized in ${activeLang.englishLabel} while keeping all UI controls in English."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Text(
                                text = if (activeLang == PrimaryLanguage.AUTO) "Mode: Universal Auto-Detect" else "Voice locale: ${activeLang.speechLocale}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        if (onPreviewVoice != null) {
                            Surface(
                                onClick = onPreviewVoice,
                                shape = RoundedCornerShape(50),
                                color = RosePrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("language_preview_voice_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VolumeUp,
                                        contentDescription = copy.languagePreviewAction,
                                        tint = CoralAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = copy.languagePreviewAction,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CoralAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrimaryLanguageSettingsCard(
    selectedLanguage: PrimaryLanguage,
    onSelectLanguage: (PrimaryLanguage) -> Unit,
    onPreviewVoice: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    LanguageSettings(
        selectedLanguage = selectedLanguage,
        onSelectLanguage = onSelectLanguage,
        onPreviewVoice = onPreviewVoice,
        modifier = modifier
    )
}

@Composable
fun PrimaryLanguageQuickToggle(
    selectedLanguage: PrimaryLanguage,
    onSelectLanguage: (PrimaryLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PrimaryLanguage.entries.forEach { lang ->
            val selected = selectedLanguage == lang
            Surface(
                onClick = { onSelectLanguage(lang) },
                shape = RoundedCornerShape(50),
                color = if (selected) RosePrimary else CosmicCard,
                border = BorderStroke(1.dp, if (selected) RosePrimary else CosmicCardBorder),
                modifier = Modifier.testTag("quick_lang_${lang.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.size(1.dp))
                    }
                    Text(
                        text = lang.englishLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
