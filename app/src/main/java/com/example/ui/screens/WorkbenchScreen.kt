package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import com.example.ui.theme.AddPhotoAlternate
import com.example.ui.theme.BugReport
import com.example.ui.theme.ContentCopy
import androidx.compose.material.icons.filled.Delete
import com.example.ui.theme.MovieCreation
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.LocalUriImage
import com.example.automation.ProductivitySystemHelper
import com.example.ui.components.NehastyleBrandHeader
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
import com.example.ui.viewmodel.WorkspaceViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkbenchScreen(
    viewModel: WorkspaceViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val creatorOutput by viewModel.creatorOutput.collectAsStateWithLifecycle()
    val isGeneratingCreator by viewModel.isGeneratingCreator.collectAsStateWithLifecycle()
    val debugScreenshotUri by viewModel.debugScreenshotUri.collectAsStateWithLifecycle()
    val debugOutput by viewModel.debugOutput.collectAsStateWithLifecycle()
    val isDebugging by viewModel.isDebuggingCode.collectAsStateWithLifecycle()
    val templates by viewModel.promptTemplates.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Creator Studio, 1 = Code/Error Debugger, 2 = Prompt Templates

    var topic by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("YouTube Short / Reel") }
    var tone by remember { mutableStateOf("High-Energy") }

    var codeOrErrorInput by remember { mutableStateOf("") }

    var tmplTitle by remember { mutableStateOf("") }
    var tmplCategory by remember { mutableStateOf("Creator") }
    var tmplBody by remember { mutableStateOf("") }
    var copyFeedback by remember { mutableStateOf<String?>(null) }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.setDebugScreenshotUri(uri)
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
                subtitle = "Creator & Dev Lab",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Creator", "Debugger", "Templates").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f).testTag("workbench_tab_$idx")
                    )
                }
            }

            copyFeedback?.let { msg ->
                Text(msg, style = MaterialTheme.typography.labelLarge, color = EmeraldGlow)
            }

            if (selectedTab == 0) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.MovieCreation, contentDescription = null, tint = CoralAccent)
                            Text("Script, Hook, Title & Caption Generator", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("YouTube Short / Reel", "YouTube Long-Form", "Instagram Carousel", "X / LinkedIn Post").forEach { fmt ->
                                FilterChip(selected = format == fmt, onClick = { format = fmt }, label = { Text(fmt) })
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("High-Energy", "Educational", "Storytelling", "Minimalist").forEach { t ->
                                FilterChip(selected = tone == t, onClick = { tone = t }, label = { Text(t) })
                            }
                        }
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Video / Post Topic") },
                            placeholder = { Text("e.g., 3 AI Android shortcuts that save 1 hour daily") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("creator_topic_input")
                        )
                        Button(
                            onClick = { viewModel.generateCreatorPackage(topic, format, tone) },
                            enabled = !isGeneratingCreator && topic.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_creator_btn")
                        ) {
                            if (isGeneratingCreator) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                            } else {
                                Text("Generate Hooks, Script & Caption", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (creatorOutput.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(creatorOutput, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    OutlinedButton(
                                        onClick = {
                                            ProductivitySystemHelper.copyToClipboard(context, "Creator Script", creatorOutput)
                                            copyFeedback = "Copied script package to clipboard"
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MintSoft)
                                        Spacer(Modifier.size(6.dp))
                                        Text("Copy Output", color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTab == 1) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.BugReport, contentDescription = null, tint = MintSoft)
                            Text("Code, Error-Log & Screenshot Debugger", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = {
                                screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("debug_pick_screenshot_btn")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = CoralAccent)
                            Spacer(Modifier.size(6.dp))
                            Text("Attach Error Screenshot (Optional)", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        debugScreenshotUri?.let { uri ->
                            LocalUriImage(
                                model = uri,
                                contentDescription = "Error screenshot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp))
                            )
                        }
                        OutlinedTextField(
                            value = codeOrErrorInput,
                            onValueChange = { codeOrErrorInput = it },
                            label = { Text("Paste Code Snippet or Stacktrace") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("debug_code_input")
                        )
                        Button(
                            onClick = { viewModel.debugCodeOrScreenshot(codeOrErrorInput) },
                            enabled = !isDebugging && (codeOrErrorInput.isNotBlank() || debugScreenshotUri != null),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_debugger_btn")
                        ) {
                            if (isDebugging) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                            } else {
                                Text("Diagnose & Suggest Fix", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (debugOutput.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(debugOutput, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                }
            }

            if (selectedTab == 2) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Save Reusable Prompt Template", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        OutlinedTextField(value = tmplTitle, onValueChange = { tmplTitle = it }, label = { Text("Template Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Creator", "Coding", "Debug", "Productivity").forEach { cat ->
                                FilterChip(selected = tmplCategory == cat, onClick = { tmplCategory = cat }, label = { Text(cat) })
                            }
                        }
                        OutlinedTextField(value = tmplBody, onValueChange = { tmplBody = it }, label = { Text("Prompt Template") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                viewModel.savePromptTemplate(tmplTitle, tmplCategory, tmplBody)
                                tmplTitle = ""
                                tmplBody = ""
                            },
                            enabled = tmplTitle.isNotBlank() && tmplBody.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Save Template")
                        }
                    }
                }

                templates.forEach { tmpl ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tmpl.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(tmpl.category, style = MaterialTheme.typography.labelSmall, color = MintSoft)
                                }
                                IconButton(
                                    onClick = {
                                        ProductivitySystemHelper.copyToClipboard(context, tmpl.title, tmpl.templateBody)
                                        copyFeedback = "Copied '${tmpl.title}' to clipboard"
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy template", tint = MintSoft)
                                }
                                IconButton(
                                    onClick = { viewModel.deletePromptTemplate(tmpl.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete template", tint = CrimsonAlert)
                                }
                            }
                            Text(tmpl.templateBody, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
