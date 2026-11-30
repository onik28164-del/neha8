package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.security.DraftAutoSaveStore
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.Code
import com.example.ui.theme.ContentCopy
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CosmicDeepNavy
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.Language
import com.example.ui.theme.MintSoft
import com.example.ui.theme.Psychology
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.Security
import com.example.ui.theme.Shield
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.HackerLabViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HackerSettingsScreen(
    viewModel: HackerLabViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val draftStore = remember(context) { DraftAutoSaveStore(context) }

    val authorized by viewModel.authorizedConfirmed.collectAsStateWithLifecycle()
    val targetHost by viewModel.targetHost.collectAsStateWithLifecycle()
    val endpointUrl by viewModel.endpointUrl.collectAsStateWithLifecycle()
    val dnsReport by viewModel.dnsReport.collectAsStateWithLifecycle()
    val portResults by viewModel.portResults.collectAsStateWithLifecycle()
    val httpReport by viewModel.httpReport.collectAsStateWithLifecycle()
    val tlsReport by viewModel.tlsReport.collectAsStateWithLifecycle()
    val isRunningNet by viewModel.isRunningNetworkDiag.collectAsStateWithLifecycle()
    val isRunningWeb by viewModel.isRunningWebInspector.collectAsStateWithLifecycle()
    val isAskingAi by viewModel.isAskingAi.collectAsStateWithLifecycle()
    val aiSummary by viewModel.aiFindingsSummary.collectAsStateWithLifecycle()
    val logs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Network, 1 = Web & TLS, 2 = Lab & Notes
    var labNotes by remember { mutableStateOf(draftStore.readDraft(DraftAutoSaveStore.KEY_HACKER_LAB_NOTES)) }
    var localFeedback by remember { mutableStateOf<String?>(null) }

    val checklistState = remember {
        mutableStateMapOf(
            "TLS 1.2 / 1.3 enforced without weak ciphers" to false,
            "HSTS & CSP security headers verified" to false,
            "Admin endpoints restricted & rate-limited" to false,
            "Unused ports firewalled on local gateway" to false,
            "Android ADB / screen lock posture verified" to false
        )
    }

    LaunchedEffect(labNotes) {
        draftStore.saveDraft(DraftAutoSaveStore.KEY_HACKER_LAB_NOTES, labNotes)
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
                subtitle = "Hacker • Security & Network Lab",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            // Authorization & Ethics Guardrail Notice
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CosmicCardElevated,
                border = BorderStroke(1.dp, if (authorized) EmeraldGlow.copy(alpha = 0.7f) else AmberGlow.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hacker_authorization_banner")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (authorized) EmeraldGlow else AmberGlow
                        )
                        Text(
                            text = if (authorized) "AUTHORIZED DIAGNOSTICS ACTIVE" else "AUTHORIZATION REQUIRED",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (authorized) EmeraldGlow else AmberGlow
                        )
                    }
                    Text(
                        text = "Run network lookups, port reachability, HTTP header checks, and TLS inspections strictly on devices, domains, or lab environments you own or have explicit authorization to test.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "I confirm target ownership or authorization",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = authorized,
                            onCheckedChange = viewModel::setAuthorizedConfirmed,
                            modifier = Modifier.testTag("hacker_auth_confirm_switch")
                        )
                    }
                }
            }

            // Segmented Sub-Tab Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CosmicDeepNavy.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Network", "Web & TLS", "Lab & Notes").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) RosePrimary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("hacker_subtab_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = errorMsg != null) {
                errorMsg?.let { err ->
                    Surface(
                        onClick = { viewModel.clearError() },
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonAlert.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CrimsonAlert),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = CrimsonAlert, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            AnimatedVisibility(visible = localFeedback != null) {
                localFeedback?.let { msg ->
                    Surface(
                        onClick = { localFeedback = null },
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldGlow.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = EmeraldGlow, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            // TAB 0: NETWORK & TARGET INSPECTOR
            if (selectedTab == 0) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = MintSoft)
                            Text("Network & Target Inspector", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }

                        OutlinedTextField(
                            value = targetHost,
                            onValueChange = viewModel::updateTargetHost,
                            label = { Text("Authorized Domain or Local IP") },
                            placeholder = { Text("example.com or 192.168.1.1") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hacker_host_input")
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("example.com", "1.1.1.1", "localhost", "192.168.1.1").forEach { preset ->
                                FilterChip(
                                    selected = targetHost == preset,
                                    onClick = { viewModel.updateTargetHost(preset) },
                                    label = { Text(preset) }
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.runDnsLookup() },
                                enabled = !isRunningNet,
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hacker_dns_btn")
                            ) {
                                Text("DNS & IP Lookup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { viewModel.runAuthorizedPortCheck() },
                                enabled = !isRunningNet,
                                border = BorderStroke(1.dp, EmeraldGlow),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hacker_port_btn")
                            ) {
                                Text("Check Ports", color = MintSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (isRunningNet) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MintSoft)
                                Text("Running network diagnostics...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }

                dnsReport?.let { report ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("DNS Resolution • ${report.host} (${report.elapsedMs}ms)", style = MaterialTheme.typography.titleSmall, color = MintSoft)
                            Text("Resolved IPs: ${report.resolvedIps.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            Text("Canonical Host: ${report.reverseHostname}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = "ICMP Reachability: ${report.reachableMs?.let { "${it}ms" } ?: "Blocked / Timed out"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (report.reachableMs != null) EmeraldGlow else AmberGlow
                            )
                            report.recordsByType.forEach { (type, values) ->
                                Text("$type: ${values.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }

                if (portResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Common Service Port Reachability", style = MaterialTheme.typography.titleSmall, color = CoralAccent)
                            portResults.forEach { port ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Port ${port.port} (${port.serviceName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (port.isOpen) "OPEN (${port.latencyMs ?: 0}ms)" else "CLOSED / FILTERED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (port.isOpen) EmeraldGlow else TextSecondary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // TAB 1: WEB & ENDPOINT ANALYZER
            if (selectedTab == 1) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = CoralAccent)
                            Text("Web & Endpoint Inspector", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }

                        OutlinedTextField(
                            value = endpointUrl,
                            onValueChange = viewModel::updateEndpointUrl,
                            label = { Text("Authorized HTTPS URL") },
                            placeholder = { Text("https://example.com") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hacker_url_input")
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.runWebHeaderInspection() },
                                enabled = !isRunningWeb,
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Inspect Headers", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { viewModel.runTlsInspection() },
                                enabled = !isRunningWeb,
                                border = BorderStroke(1.dp, EmeraldGlow),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("TLS / SSL Cert", color = MintSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (isRunningWeb) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MintSoft)
                                Text("Inspecting endpoint security posture...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }

                httpReport?.let { report ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("HTTP ${report.statusCode} ${report.statusMessage} (${report.elapsedMs}ms)", style = MaterialTheme.typography.titleSmall, color = MintSoft)
                            Text("Server: ${report.serverBanner}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.6f))
                            report.findings.forEach { finding ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (finding.present) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = if (finding.present) EmeraldGlow else AmberGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(finding.headerName, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                        Text(
                                            text = if (finding.present) finding.valuePreview else "Missing — ${finding.guidance}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (finding.present) EmeraldGlow else AmberGlow
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                tlsReport?.let { cert ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("TLS / SSL Certificate (${cert.host}:${cert.port})", style = MaterialTheme.typography.titleSmall, color = CoralAccent)
                            Text("Protocol: ${cert.protocol} • Cipher: ${cert.cipherSuite}", style = MaterialTheme.typography.bodySmall, color = MintSoft)
                            Text("Subject: ${cert.subjectDn}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            Text("Issuer: ${cert.issuerDn}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = "Valid: ${cert.validFrom} to ${cert.validUntil} (${cert.daysRemaining} days remaining)",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (cert.daysRemaining > 14) EmeraldGlow else CrimsonAlert
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CosmicObsidian.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, CosmicCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "SHA-256: ${cert.sha256Fingerprint}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 17.sp
                                    ),
                                    color = TextSecondary,
                                    softWrap = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // TAB 2: SECURITY LAB, CHECKLISTS & EXPORTABLE NOTES
            if (selectedTab == 2) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Code, contentDescription = null, tint = CoralAccent)
                            Text("Authorized Diagnostic Command Reference", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        val cleanHost = targetHost.ifBlank { "example.com" }
                        listOf(
                            "DNS Record Check" to "dig +noall +answer $cleanHost ANY",
                            "HTTP Header Inspect" to "curl -I -L https://$cleanHost",
                            "TLS Handshake Inspect" to "openssl s_client -connect $cleanHost:443 -servername $cleanHost",
                            "Lab VM Port Check" to "nmap -sV -Pn 192.168.56.101"
                        ).forEach { (title, cmd) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.82f),
                                border = BorderStroke(1.dp, CosmicCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = CoralAccent,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(cmd))
                                                localFeedback = "Copied $title command"
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                Icons.Filled.ContentCopy,
                                                contentDescription = "Copy command",
                                                tint = MintSoft,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CosmicDeepNavy.copy(alpha = 0.78f),
                                        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.28f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = cmd,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                lineHeight = 18.sp
                                            ),
                                            color = MintSoft,
                                            softWrap = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Audit Checklist
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Security Audit Checklist", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        checklistState.keys.forEach { item ->
                            val checked = checklistState[item] == true
                            Surface(
                                onClick = { checklistState[item] = !checked },
                                shape = RoundedCornerShape(10.dp),
                                color = if (checked) EmeraldGlow.copy(alpha = 0.14f) else CosmicObsidian.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = if (checked) EmeraldGlow else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(item, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }
                }

                // Session Notes & Export
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Session Lab Notes & Export", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        OutlinedTextField(
                            value = labNotes,
                            onValueChange = { labNotes = it },
                            label = { Text("Authorized Audit Notes (auto-saved)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val report = viewModel.buildExportableReport(labNotes)
                                    clipboard.setText(AnnotatedString(report))
                                    localFeedback = "Diagnostic report copied to clipboard."
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MintSoft, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Copy Report", color = MintSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    val report = viewModel.buildExportableReport(labNotes)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Nehastyle AI Security Diagnostics Report")
                                        putExtra(Intent.EXTRA_TEXT, report)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "Export Security Report"))
                                    }.onFailure {
                                        clipboard.setText(AnnotatedString(report))
                                        localFeedback = "No share target available — report copied to clipboard."
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Export", color = CoralAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Button(
                            onClick = { viewModel.analyzeFindingsWithGemini() },
                            enabled = !isAskingAi,
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hacker_ai_review_btn")
                        ) {
                            if (isAskingAi) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TextPrimary)
                            } else {
                                Icon(Icons.Filled.Psychology, contentDescription = null)
                            }
                            Spacer(Modifier.size(8.dp))
                            Text("Ask Gemini for Defensive Hardening Review")
                        }

                        if (aiSummary.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(aiSummary, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                }
            }

            // Live Diagnostic Log Viewer (always visible at bottom)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hacker_diagnostic_console_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live Diagnostic Console",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MintSoft
                        )
                        TextButton(onClick = { viewModel.clearLogs() }) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Clear", color = TextSecondary)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CosmicObsidian.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 88.dp, max = 240.dp)
                    ) {
                        if (logs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "No diagnostic events logged yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                logs.take(20).forEach { entry ->
                                    val entryColor = when {
                                        entry.contains("ERROR", ignoreCase = true) -> CrimsonAlert
                                        entry.contains("OK", ignoreCase = true) || entry.contains("READY", ignoreCase = true) -> EmeraldGlow
                                        else -> TextPrimary
                                    }
                                    Text(
                                        text = entry,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 18.sp
                                        ),
                                        color = entryColor,
                                        softWrap = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}
