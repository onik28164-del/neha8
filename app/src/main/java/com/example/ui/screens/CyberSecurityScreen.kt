package com.example.ui.screens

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.theme.Security
import com.example.ui.theme.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ModulesViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CyberSecurityScreen(
    viewModel: ModulesViewModel,
    onBack: () -> Unit
) {
    val checks by viewModel.securityChecks.collectAsStateWithLifecycle()
    val cyberReport by viewModel.cyberAiReport.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingCyber.collectAsStateWithLifecycle()
    var queryInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.ensureSecurityAuditLoaded()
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
                subtitle = "Ethical Cyber Lab",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            // Defensive & Legal Charter Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = EmeraldGlow)
                    Text(
                        text = "Ethical defense & education only. Authorized security report analysis and personal device hardening.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }

            // Real Device Security Posture Audit
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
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
                        Text("Device Security Audit", style = MaterialTheme.typography.titleMedium, color = MintSoft)
                        IconButton(onClick = { viewModel.refreshDeviceSecurityAudit() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Re-scan device", tint = MintSoft)
                        }
                    }

                    checks.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isHealthy) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (item.isHealthy) EmeraldGlow else AmberGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text(item.status, style = MaterialTheme.typography.labelSmall, color = if (item.isHealthy) EmeraldGlow else AmberGlow)
                                Text(item.recommendation, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // Ethical Security Topics + Log Analyzer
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
                    Text("Ethical Lab & Report Analyzer", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "Explain OWASP Top 10" to "Explain the OWASP Top 10 web vulnerabilities with defensive remediation examples.",
                            "Harden Android Phone" to "Give a step-by-step checklist to secure my Android device and accounts.",
                            "SQL Injection Defense" to "Explain SQL Injection conceptually and how parameterized queries prevent it in legal labs.",
                            "Nmap Lab Guide" to "Explain basic authorized Nmap network discovery flags for TryHackMe practice VMs."
                        ).forEach { (chipLabel, prompt) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    queryInput = prompt
                                    viewModel.runEthicalCyberQuery(prompt)
                                },
                                label = { Text(chipLabel) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = queryInput,
                        onValueChange = { queryInput = it },
                        label = { Text("Paste authorized security log or ask a cybersecurity concept") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cyber_query_input")
                    )

                    Button(
                        onClick = { viewModel.runEthicalCyberQuery(queryInput) },
                        enabled = queryInput.isNotBlank() && !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cyber_analyze_btn")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                        } else {
                            Icon(Icons.Filled.Security, contentDescription = null)
                        }
                        Spacer(Modifier.size(8.dp))
                        Text("Analyze Safely", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (cyberReport.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Cybersecurity Analysis", style = MaterialTheme.typography.titleMedium, color = MintSoft)
                        Text(cyberReport, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
