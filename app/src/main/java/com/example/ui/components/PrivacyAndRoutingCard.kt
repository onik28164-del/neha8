package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.automation.SystemEnvironmentMonitor
import com.example.data.security.AssistantPreferences
import com.example.data.security.DefaultVoices
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BatterySaver
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.DataSaverOn
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.Hub
import com.example.ui.theme.MintSoft
import com.example.ui.theme.PrivacyTip
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyRoutingAndSystemCard(
    prefs: AssistantPreferences,
    onToggleSmartRouting: (Boolean) -> Unit,
    onSelectFastModel: (String) -> Unit,
    onSelectReasoningModel: (String) -> Unit,
    onTogglePrivateMode: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshNonce by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshNonce++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshNonce++
    }

    val resourceSnapshot = remember(prefs.batterySaverMode, prefs.dataSaverMode, refreshNonce) {
        SystemEnvironmentMonitor.readResourceSnapshot(context)
    }
    val capabilities = remember(refreshNonce) {
        SystemEnvironmentMonitor.inspectCapabilities(context)
    }

    var fastMenuExpanded by remember { mutableStateOf(false) }
    var reasoningMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CosmicCard.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, CosmicCardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("privacy_routing_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Hub, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Privacy, Hybrid Routing & System", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Fast low-latency voice routing, no-memory privacy & resource savers",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Hybrid Smart Model Routing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hybrid Smart Model Routing", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        Text(
                            "Fast model for voice/commands; deep reasoning model for code, vision & PDFs",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = prefs.smartModelRoutingEnabled,
                        onCheckedChange = onToggleSmartRouting,
                        modifier = Modifier.testTag("switch_smart_routing")
                    )
                }

                if (prefs.smartModelRoutingEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { fastMenuExpanded = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CosmicCardBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Fast: ${prefs.fastModelId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select fast model", tint = MintSoft)
                            }
                            DropdownMenu(expanded = fastMenuExpanded, onDismissRequest = { fastMenuExpanded = false }) {
                                DefaultVoices.geminiModels.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m) },
                                        onClick = {
                                            onSelectFastModel(m)
                                            fastMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { reasoningMenuExpanded = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CosmicCardBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Deep: ${prefs.reasoningModelId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoralAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select reasoning model", tint = CoralAccent)
                            }
                            DropdownMenu(expanded = reasoningMenuExpanded, onDismissRequest = { reasoningMenuExpanded = false }) {
                                DefaultVoices.geminiModels.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m) },
                                        onClick = {
                                            onSelectReasoningModel(m)
                                            reasoningMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

                // Private / No-Memory Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Private / No-Memory Mode", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text("Exclude sensitive sessions from long-term memory & storage", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Switch(
                        checked = prefs.privateNoMemoryMode,
                        onCheckedChange = onTogglePrivateMode,
                        modifier = Modifier.testTag("switch_private_mode")
                    )
                }

                HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

                // Battery Saver Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.BatterySaver, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Battery Saver Mode", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text(
                                text = if (resourceSnapshot.osBatterySaverActive) "Android Power Saver ON • Reduces Orb GPU animations" else "Reduce heavy Orb animations & background motion",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = prefs.batterySaverMode,
                        onCheckedChange = onToggleBatterySaver,
                        modifier = Modifier.testTag("switch_battery_saver")
                    )
                }

                HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

                // Data Saver Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.DataSaverOn, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Data Saver Mode", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text(
                                text = if (resourceSnapshot.meteredNetworkActive) "Metered mobile data detected • Prefers device TTS & lighter models" else "Prefer lightweight models & local TTS to save bandwidth",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = prefs.dataSaverMode,
                        onCheckedChange = onToggleDataSaver,
                        modifier = Modifier.testTag("switch_data_saver")
                    )
                }
            }
        }

        // Organized Capability & OS Permission Fallbacks Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CosmicCard.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, CosmicCardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("system_capabilities_card")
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Capability & OS Permission Fallbacks",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Live device permissions & automatic safe fallbacks",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { refreshNonce++ },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh permission status",
                            tint = CoralAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                capabilities.forEach { cap ->
                    val statusColor = if (cap.available) EmeraldGlow else AmberGlow
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CosmicObsidian.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = if (cap.available) 0.35f else 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("capability_card_${cap.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Line 1: Icon + Full-width Title + Crisp Status Badge Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (cap.available) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = cap.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = statusColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = cap.statusBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = statusColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Line 2: Clear Detail Status on its own full-width line
                            Text(
                                text = cap.detail,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (cap.available) MintSoft else AmberGlow,
                                lineHeight = 18.sp,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Line 3: Concise Fallback Explanation on its own line
                            Text(
                                text = cap.fallbackNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                lineHeight = 18.sp,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Line 4: Action buttons for items needing permission or settings
                            if (cap.requiredPermissions.isNotEmpty() || (!cap.available && cap.supportsAppSettings)) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (cap.requiredPermissions.isNotEmpty()) {
                                        Button(
                                            onClick = {
                                                permissionLauncher.launch(cap.requiredPermissions.toTypedArray())
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = RosePrimary,
                                                contentColor = TextPrimary
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("cap_grant_${cap.id}")
                                        ) {
                                            Text(
                                                text = "Grant",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    if (cap.supportsAppSettings) {
                                        OutlinedButton(
                                            onClick = { openAppOrSystemSettings(context) },
                                            border = BorderStroke(1.dp, CosmicCardBorder),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("cap_settings_${cap.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Settings,
                                                contentDescription = null,
                                                tint = TextPrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.size(6.dp))
                                            Text(
                                                text = "Open Settings",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                maxLines = 1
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
    }
}

private fun openAppOrSystemSettings(context: Context) {
    val appSettingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(appSettingsIntent)
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
