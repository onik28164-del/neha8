package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicDeepNavy
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.PlatformViewModel

@Composable
fun TextHelperScreen(
    platformVm: PlatformViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val inputText by platformVm.textHelperInput.collectAsStateWithLifecycle()
    val tone by platformVm.textHelperTone.collectAsStateWithLifecycle()
    val targetLang by platformVm.textHelperTargetLanguage.collectAsStateWithLifecycle()
    val outputText by platformVm.textHelperOutput.collectAsStateWithLifecycle()
    val isLoading by platformVm.isLoadingTextHelper.collectAsStateWithLifecycle()
    val errorBanner by platformVm.errorBanner.collectAsStateWithLifecycle()
    var speechLocale by remember { mutableStateOf("en-US") }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val merged = if (inputText.isBlank()) spoken else "$inputText $spoken"
                platformVm.setTextHelperInput(merged)
            }
        }
    }

    val tones = listOf("Professional", "Friendly", "Simple", "Formal")
    val languages = listOf("English", "Bengali", "Hindi", "Malay", "Arabic")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NehastyleBrandHeader(
            subtitle = "Smart Text & Keyboard Helper",
            showBackButton = true,
            onBackClick = onBack,
            showApiSettingsButton = false
        )

        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!errorBanner.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = CrimsonAlert.copy(alpha = 0.16f), border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.5f))) {
                    Text(errorBanner.orEmpty(), color = TextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Speech Dictation & Clipboard", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            speechLocale = "en-US"
                            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                            }
                            runCatching { speechLauncher.launch(i) }
                        }) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Dictate English")
                        }
                        OutlinedButton(onClick = {
                            speechLocale = "bn-BD"
                            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                            }
                            runCatching { speechLauncher.launch(i) }
                        }) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Dictate Bengali")
                        }
                        OutlinedButton(onClick = {
                            clipboard.getText()?.text?.let { pasted ->
                                platformVm.setTextHelperInput(pasted)
                            }
                        }) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Paste")
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = platformVm::setTextHelperInput,
                        label = { Text("Message, email draft, or received text") },
                        placeholder = { Text("Paste text, dictate in Bengali/English, or type rough notes...") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("text_helper_input")
                    )

                    Text("Tone", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tones.forEach { t ->
                            FilterChip(selected = tone == t, onClick = { platformVm.setTextHelperTone(t) }, label = { Text(t) })
                        }
                    }

                    Text("Target Language", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.forEach { lang ->
                            FilterChip(selected = targetLang == lang, onClick = { platformVm.setTextHelperTargetLanguage(lang) }, label = { Text(lang) })
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { platformVm.runTextHelperAction("GRAMMAR") },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("text_grammar_button")
                        ) { Text("Fix Grammar") }
                        Button(
                            onClick = { platformVm.runTextHelperAction("REWRITE") },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("text_rewrite_button")
                        ) { Text("Rewrite Tone") }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { platformVm.runTextHelperAction("TRANSLATE") },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f).testTag("text_translate_button")
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Translate")
                        }
                        OutlinedButton(
                            onClick = { platformVm.runTextHelperAction("REPLIES") },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f)
                        ) { Text("Smart Replies") }
                        OutlinedButton(
                            onClick = { platformVm.runTextHelperAction("DRAFT_EMAIL") },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f)
                        ) { Text("Draft Email") }
                    }

                    Text(
                        text = "Compatible with Gboard, SwiftKey, and any system keyboard via standard clipboard & share — zero keyboard hijacking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (isLoading) {
                Surface(shape = RoundedCornerShape(18.dp), color = CosmicCard, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.size(22.dp))
                        Text("Polishing text...", color = TextPrimary)
                    }
                }
            }

            if (outputText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CosmicDeepNavy.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("text_helper_output_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Refined Output", style = MaterialTheme.typography.titleSmall, color = EmeraldGlow)
                            Row {
                                IconButton(onClick = { clipboard.setText(AnnotatedString(outputText)) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy output", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, outputText)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share Refined Text"))
                                }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share output", tint = ElectricPurple, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        FormattedMessageText(text = outputText, textColor = TextPrimary)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
