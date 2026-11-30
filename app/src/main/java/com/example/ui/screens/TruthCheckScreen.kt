package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automation.VerificationCategory
import com.example.automation.VerificationVerdict
import com.example.data.local.VerificationCheckEntity
import com.example.ui.components.FormattedMessageText
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.ContentCopy
import com.example.ui.theme.ContentPaste
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.Shield
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.Verified
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.VerificationReportUi
import com.example.ui.viewmodel.VerificationViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TruthCheckScreen(
    viewModel: VerificationViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val inputText by viewModel.inputText.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val probeLiveUrl by viewModel.checkLiveUrlReachability.collectAsStateWithLifecycle()
    val isVerifying by viewModel.isVerifying.collectAsStateWithLifecycle()
    val activeReport by viewModel.activeReport.collectAsStateWithLifecycle()
    val savedChecks by viewModel.savedChecks.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var localToast by remember { mutableStateOf<String?>(null) }

    fun shareReport(report: VerificationReportUi) {
        val text = buildReportShareText(report)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Nehastyle AI Verification Report: ${report.verdict.displayLabel}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Verification Report"))
        }.onFailure {
            clipboard.setText(AnnotatedString(text))
            localToast = "Report copied to clipboard"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
            .navigationBarsPadding()
    ) {
        NehastyleBrandHeader(
            subtitle = "Real vs. Fake Verifier",
            showBackButton = true,
            onBackClick = onBack,
            showApiSettingsButton = false
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Error Banner
            item {
                AnimatedVisibility(visible = errorMsg != null) {
                    errorMsg?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrimsonAlert.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, CrimsonAlert),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("truth_check_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(20.dp))
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.clearError() },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Dismiss error", tint = TextPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Status / Copy Toast Banner
            item {
                val activeToast = localToast ?: statusBanner
                AnimatedVisibility(visible = activeToast != null) {
                    activeToast?.let { banner ->
                        Surface(
                            onClick = {
                                localToast = null
                                viewModel.clearStatusBanner()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldGlow.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("truth_check_status_banner")
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                color = MintSoft,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Input & Controls Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = MintSoft, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Authenticity & Scam Checker",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Paste a claim, URL/link, SMS/offer, or key/source to analyze signals.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        // Category Selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VerificationCategory.entries.forEach { cat ->
                                val selected = selectedCategory == cat
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectCategory(cat) },
                                    label = {
                                        Text(
                                            text = cat.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RosePrimary.copy(alpha = 0.24f),
                                        selectedLabelColor = CoralAccent,
                                        containerColor = CosmicCardElevated
                                    ),
                                    modifier = Modifier.testTag("truth_cat_${cat.name.lowercase()}")
                                )
                            }
                        }

                        // Quick Test Examples
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val samples = listOf(
                                Triple(
                                    "Scam SMS",
                                    VerificationCategory.MESSAGE_OFFER,
                                    "URGENT ACTION REQUIRED! Your account will be suspended in 2 hours. Click https://paypa1-verify-account.xyz and share your OTP to unlock!!!"
                                ),
                                Triple(
                                    "Official Link",
                                    VerificationCategory.LINK_URL,
                                    "https://developer.android.com/jetpack/compose"
                                ),
                                Triple(
                                    "Bengali Claim",
                                    VerificationCategory.CLAIM,
                                    "অভিনন্দন! আপনি ১০ লক্ষ টাকা লটারি জিতেছেন, পুরস্কার পেতে এখনই আপনার বিকাশ পিন ও ওটিপি দিন!"
                                )
                            )
                            samples.forEach { (chipLabel, cat, text) ->
                                Surface(
                                    onClick = { viewModel.loadSample(text, cat) },
                                    shape = RoundedCornerShape(50),
                                    color = CosmicObsidian.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, CosmicCardBorder)
                                ) {
                                    Text(
                                        text = "Try: $chipLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MintSoft,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = viewModel::updateInputText,
                            label = { Text("Claim, link, message, offer, or key/source") },
                            placeholder = { Text("Paste or type content here in English, Bengali, or any language...") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RosePrimary,
                                unfocusedBorderColor = CosmicCardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("truth_check_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live Link Header Probe", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("Inspects HTTP status & redirect target for links", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(
                                checked = probeLiveUrl,
                                onCheckedChange = viewModel::setCheckLiveUrlReachability,
                                modifier = Modifier.testTag("truth_check_probe_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val clipText = clipboard.getText()?.text.orEmpty()
                                    if (clipText.isNotBlank()) {
                                        viewModel.updateInputText(clipText)
                                        localToast = "Pasted from clipboard"
                                    } else {
                                        localToast = "Clipboard is empty"
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MintSoft.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("truth_check_paste_btn")
                            ) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = MintSoft, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Paste", color = MintSoft)
                            }

                            if (inputText.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { viewModel.updateInputText("") },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CosmicCardBorder),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Clear", color = TextSecondary)
                                }
                            }

                            Button(
                                onClick = { viewModel.runVerification() },
                                enabled = !isVerifying,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RosePrimary,
                                    contentColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("truth_check_verify_btn")
                            ) {
                                if (isVerifying) {
                                    CircularProgressIndicator(
                                        color = TextPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.size(8.dp))
                                    Text("Analyzing...", fontWeight = FontWeight.SemiBold)
                                } else {
                                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Verify Now", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Active Verification Result Card
            activeReport?.let { report ->
                item {
                    VerificationReportCard(
                        report = report,
                        onCopy = {
                            clipboard.setText(AnnotatedString(buildReportShareText(report)))
                            localToast = "Verification report copied to clipboard"
                        },
                        onShare = { shareReport(report) }
                    )
                }
            }

            // Saved Verification History
            if (savedChecks.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Checks (${savedChecks.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        TextButton(onClick = { viewModel.clearHistory() }) {
                            Text("Clear All", color = CoralAccent)
                        }
                    }
                }

                items(savedChecks, key = { it.id }) { item ->
                    SavedCheckRow(
                        entity = item,
                        onSelect = { viewModel.selectHistoryItem(item) },
                        onDelete = { viewModel.deleteHistoryItem(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VerificationReportCard(
    report: VerificationReportUi,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val verdictColor = when (report.verdict) {
        VerificationVerdict.REAL -> EmeraldGlow
        VerificationVerdict.LIKELY_FAKE -> CrimsonAlert
        VerificationVerdict.UNVERIFIED -> AmberGlow
    }
    val verdictIcon = when (report.verdict) {
        VerificationVerdict.REAL -> Icons.Filled.CheckCircle
        VerificationVerdict.LIKELY_FAKE -> Icons.Filled.Warning
        VerificationVerdict.UNVERIFIED -> Icons.Filled.Info
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CosmicCardElevated.copy(alpha = 0.96f),
        border = BorderStroke(1.25.dp, verdictColor.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("truth_check_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Verdict Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = verdictColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, verdictColor.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(verdictIcon, contentDescription = null, tint = verdictColor, modifier = Modifier.size(20.dp))
                        Text(
                            text = report.verdict.displayLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = verdictColor
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Confidence: ${report.confidenceLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${report.detectedType} • ${report.modelLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Red Flags
            if (report.redFlags.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonAlert.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Red Flags & Risk Signals",
                            style = MaterialTheme.typography.labelLarge,
                            color = CoralAccent
                        )
                        report.redFlags.forEach { flag ->
                            FormattedMessageText(
                                text = "• $flag",
                                textColor = TextPrimary
                            )
                        }
                    }
                }
            }

            // Positive Signals
            if (report.positiveSignals.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldGlow.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Authenticity Signals",
                            style = MaterialTheme.typography.labelLarge,
                            color = MintSoft
                        )
                        report.positiveSignals.forEach { sig ->
                            FormattedMessageText(
                                text = "• $sig",
                                textColor = TextPrimary
                            )
                        }
                    }
                }
            }

            // Reasoning
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Reasoning", style = MaterialTheme.typography.labelLarge, color = CoralAccent)
                FormattedMessageText(text = report.reasoning, textColor = TextPrimary)
            }

            // Recommended Next Step
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Recommended Next Step", style = MaterialTheme.typography.labelLarge, color = MintSoft)
                FormattedMessageText(text = report.nextStep, textColor = TextPrimary)
            }

            // Copy & Share Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MintSoft.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("truth_check_copy_btn")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MintSoft, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Copy Report", color = MintSoft)
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("truth_check_share_btn")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Share", color = CoralAccent)
                }
            }

            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.6f))

            // Mandatory Disclaimer Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CosmicObsidian.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.40f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(16.dp))
                    Text(
                        text = report.disclaimer,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedCheckRow(
    entity: VerificationCheckEntity,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val verdict = VerificationVerdict.fromCode(entity.verdict)
    val accent = when (verdict) {
        VerificationVerdict.REAL -> EmeraldGlow
        VerificationVerdict.LIKELY_FAKE -> CrimsonAlert
        VerificationVerdict.UNVERIFIED -> AmberGlow
    }
    val fmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = CosmicCard.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = verdict.displayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${entity.category} • ${fmt.format(Date(entity.checkedAt))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = entity.inputContent,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete check",
                    tint = CrimsonAlert.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun buildReportShareText(report: VerificationReportUi): String {
    return buildString {
        appendLine("Nehastyle AI — Real vs. Fake Verification")
        appendLine("Verdict: ${report.verdict.displayLabel} (Confidence: ${report.confidenceLabel})")
        appendLine("Category: ${report.detectedType}")
        appendLine()
        appendLine("Checked Input:")
        appendLine(report.inputContent)
        appendLine()
        if (report.redFlags.isNotEmpty()) {
            appendLine("Red Flags:")
            report.redFlags.forEach { appendLine("- $it") }
            appendLine()
        }
        if (report.positiveSignals.isNotEmpty()) {
            appendLine("Authenticity Signals:")
            report.positiveSignals.forEach { appendLine("- $it") }
            appendLine()
        }
        appendLine("Reasoning:")
        appendLine(report.reasoning)
        appendLine()
        appendLine("Next Step:")
        appendLine(report.nextStep)
        appendLine()
        appendLine("Disclaimer: ${report.disclaimer}")
    }.trim()
}
