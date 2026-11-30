package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicDeepNavy
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.PlatformViewModel
import org.json.JSONObject

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CodingStudioScreen(
    platformVm: PlatformViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val language by platformVm.codeLanguage.collectAsStateWithLifecycle()
    val prompt by platformVm.codePrompt.collectAsStateWithLifecycle()
    val codeText by platformVm.codeEditorText.collectAsStateWithLifecycle()
    val aiNotes by platformVm.codeAiNotes.collectAsStateWithLifecycle()
    val sandboxOutput by platformVm.sandboxOutput.collectAsStateWithLifecycle()
    val isLoading by platformVm.isLoadingCodeAi.collectAsStateWithLifecycle()
    val errorBanner by platformVm.errorBanner.collectAsStateWithLifecycle()

    // Isolated JS-only evaluation WebView: zero file access, zero content access, zero network loads
    val sandboxWebView = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.blockNetworkLoads = true
            settings.domStorageEnabled = false
            settings.databaseEnabled = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
            }
            loadDataWithBaseURL(null, "<html><body></body></html>", "text/html", "UTF-8", null)
        }
    }

    DisposableEffect(sandboxWebView) {
        onDispose { sandboxWebView.destroy() }
    }

    val languages = listOf("JavaScript", "Kotlin", "Python", "SQL", "HTML/CSS")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NehastyleBrandHeader(
            subtitle = "AI Coding Studio & Sandbox",
            showBackButton = true,
            onBackClick = onBack,
            showApiSettingsButton = false
        )

        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!errorBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonAlert.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(errorBanner.orEmpty(), color = TextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Language & Templates", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        languages.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { platformVm.setCodeLanguage(lang) },
                                label = { Text(lang) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = false, onClick = { platformVm.loadCodeTemplate("JS_ALGO") }, label = { Text("JS Algorithm") })
                        FilterChip(selected = false, onClick = { platformVm.loadCodeTemplate("KOTLIN_VM") }, label = { Text("Kotlin State") })
                        FilterChip(selected = false, onClick = { platformVm.loadCodeTemplate("PYTHON_DATA") }, label = { Text("Python Math") })
                        FilterChip(selected = false, onClick = { platformVm.loadCodeTemplate("SQL_QUERY") }, label = { Text("SQL Analytics") })
                    }

                    OutlinedTextField(
                        value = prompt,
                        onValueChange = platformVm::setCodePrompt,
                        label = { Text("Describe function, feature, or bug to solve") },
                        placeholder = { Text("e.g., Write a debounce helper with clean cancellation") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coding_studio_prompt_input")
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { platformVm.runCodingStudioAction("GENERATE") },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                            modifier = Modifier.weight(1f).testTag("coding_generate_button")
                        ) {
                            Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Generate")
                        }
                        OutlinedButton(
                            onClick = { platformVm.runCodingStudioAction("EXPLAIN") },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f).testTag("coding_explain_button")
                        ) {
                            Text("Explain")
                        }
                        OutlinedButton(
                            onClick = { platformVm.runCodingStudioAction("DEBUG") },
                            enabled = !isLoading,
                            modifier = Modifier.weight(1f).testTag("coding_debug_button")
                        ) {
                            Icon(Icons.Filled.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Debug")
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicObsidian.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$language Editor", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(onClick = { clipboard.setText(AnnotatedString(codeText)) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy code", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            }
                            Button(
                                onClick = {
                                    if (language.equals("JavaScript", ignoreCase = true)) {
                                        val quotedCode = JSONObject.quote(codeText)
                                        val wrapper = """
                                            (function() {
                                                var logs = [];
                                                var origLog = console.log;
                                                console.log = function() {
                                                    logs.push(Array.prototype.slice.call(arguments).join(' '));
                                                };
                                                try {
                                                    var evalResult = eval($quotedCode);
                                                    console.log = origLog;
                                                    if (evalResult !== undefined && logs.length === 0) {
                                                        logs.push(String(evalResult));
                                                    }
                                                    return logs.length > 0 ? logs.join('\n') : 'Executed cleanly (no console output).';
                                                } catch (e) {
                                                    console.log = origLog;
                                                    return 'Runtime Error: ' + (e && e.message ? e.message : String(e));
                                                }
                                            })();
                                        """.trimIndent()
                                        sandboxWebView.evaluateJavascript(wrapper) { rawResult ->
                                            val clean = runCatching {
                                                org.json.JSONTokener(rawResult).nextValue()?.toString()
                                            }.getOrNull() ?: rawResult ?: "Done"
                                            platformVm.updateSandboxOutput(clean)
                                        }
                                    } else {
                                        platformVm.updateSandboxOutput(
                                            "Local client sandbox executes isolated JavaScript only (no file/network/shell access). For $language, use 'Explain' or 'Debug' above or run in your target toolchain."
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = Color.White),
                                modifier = Modifier.testTag("coding_run_sandbox_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Run Sandbox")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = codeText,
                        onValueChange = platformVm::setCodeEditorText,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 19.sp,
                            color = TextPrimary
                        ),
                        minLines = 8,
                        maxLines = 18,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coding_editor_field")
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CosmicDeepNavy,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("coding_sandbox_console")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("SANDBOX CONSOLE OUTPUT", style = MaterialTheme.typography.labelSmall, color = ElectricPurple)
                            Text(
                                text = sandboxOutput,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                Surface(shape = RoundedCornerShape(18.dp), color = CosmicCard, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.size(22.dp))
                        Text("Analyzing code with Nehastyle AI...", color = TextPrimary)
                    }
                }
            }

            if (aiNotes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI Architect Output", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                        FormattedMessageText(text = aiNotes, textColor = TextPrimary)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
