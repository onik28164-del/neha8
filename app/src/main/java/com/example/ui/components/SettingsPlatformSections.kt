package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.core.content.ContextCompat
import com.example.data.remote.firestore.AppThemeMode
import com.example.data.remote.firestore.CloudBackupSnapshot
import com.example.data.remote.firestore.CloudUserProfile
import com.example.data.security.AssistantPreferences
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.Psychology
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun AccountAndSecuritySettingsCard(
    userProfile: CloudUserProfile?,
    isAdmin: Boolean,
    auditLogsCount: Int,
    onOpenAdminPanel: () -> Unit,
    onExportJson: suspend () -> String,
    onSignOut: () -> Unit,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CosmicCard.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_account_security_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricBlue.copy(alpha = 0.16f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userProfile?.displayName?.ifBlank { "Google Account" } ?: "Signed-In Account",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userProfile?.email?.ifBlank { "Verified Firebase Auth" } ?: "Google Sign-In Active",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isAdmin) ElectricPurple.copy(alpha = 0.22f) else EmeraldGlow.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (isAdmin) ElectricPurple else EmeraldGlow.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = userProfile?.role ?: if (isAdmin) "OWNER" else "USER",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isAdmin) ElectricPurple else MintSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (isAdmin) {
                Button(
                    onClick = onOpenAdminPanel,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_admin_btn")
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Open Admin Control Panel")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val json = onExportJson()
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "Nehastyle AI Data Export")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, "Export Account Data")) }
                                .onFailure {
                                    clipboard.setText(AnnotatedString(json))
                                    onNotice("Account JSON copied to clipboard")
                                }
                        }
                    },
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("settings_export_data_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Export JSON", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("settings_sign_out_btn")
                ) {
                    Icon(Icons.Filled.Logout, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Sign Out", color = CrimsonAlert, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = MintSoft, modifier = Modifier.size(15.dp))
                Text(
                    text = "Zero-Trust RBAC Active • $auditLogsCount security audit logs recorded",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintSoft
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSmartTypingAndNotificationsCard(
    prefs: AssistantPreferences,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleSmartKeyboardHelper: (Boolean) -> Unit,
    onOpenTextHelper: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        onToggleNotifications(granted)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CosmicCard.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, CosmicCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_appearance_typing_notif_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Appearance & Themes
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.DarkMode, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("Appearance & Themes", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    AppThemeMode.DARK to "Dark Navy",
                    AppThemeMode.LIGHT to "Light Mode",
                    AppThemeMode.SYSTEM to "System Auto"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { onSelectThemeMode(mode) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

            // Smart Typing Helper
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Keyboard, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(18.dp))
                Text("Smart Typing & Text Helper", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Smart Text & Reply Suggestions", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("Bengali & English rewrite, grammar fix, translation & tone presets", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Switch(
                    checked = prefs.smartKeyboardHelperEnabled,
                    onCheckedChange = onToggleSmartKeyboardHelper
                )
            }
            OutlinedButton(
                onClick = onOpenTextHelper,
                border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("settings_open_text_helper_btn")
            ) {
                Text("Open Smart Text & Keyboard Helper", color = CoralAccent)
            }

            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

            // Notifications & Haptics
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = MintSoft, modifier = Modifier.size(18.dp))
                Text("Notifications & Feedback", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reminder & Workflow Alerts", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text(
                        if (notifGranted) "OS notification permission granted" else "Permission needed on Android 13+",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (notifGranted) MintSoft else CoralAccent
                    )
                }
                Switch(
                    checked = prefs.notificationsEnabled && notifGranted,
                    onCheckedChange = { enable ->
                        if (enable && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleNotifications(enable)
                        }
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Haptic & Voice Feedback", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Switch(
                    checked = prefs.vibrationFeedbackEnabled,
                    onCheckedChange = onToggleVibration
                )
            }
        }
    }
}

@Composable
fun StorageBackupMemoryAndAboutCard(
    prefs: AssistantPreferences,
    backups: List<CloudBackupSnapshot>,
    cloudMemoriesCount: Int,
    onToggleCloudSync: (Boolean) -> Unit,
    onBackupNow: () -> Unit,
    onSyncMemoriesNow: () -> Unit,
    onToggleAutoSaveMemories: (Boolean) -> Unit,
    onToggleInjectMemories: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "2.0"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CosmicCard.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_storage_about_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Memory Center Quick Controls
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Psychology, contentDescription = null, tint = MintSoft, modifier = Modifier.size(18.dp))
                Text("Memory Center ($cloudMemoriesCount Cloud)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Inject Memories into AI Replies", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Switch(checked = prefs.injectMemories, onCheckedChange = onToggleInjectMemories)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Suggest Saving Key Facts", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Switch(checked = prefs.autoSaveMemories, onCheckedChange = onToggleAutoSaveMemories)
            }

            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

            // Storage & Cloud Backup
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Backup, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("Storage & Cloud Backup (${backups.size} Snapshots)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Cloud Sync Across Devices", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("Sync theme, memories, To-Dos, and workflows to Firebase", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Switch(checked = prefs.cloudSyncEnabled, onCheckedChange = onToggleCloudSync)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onBackupNow,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).height(46.dp).testTag("settings_backup_now_btn")
                ) {
                    Text("Backup Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSyncMemoriesNow,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text("Sync Memories", color = MintSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.55f))

            // About NEHASTYLE AI
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CosmicCardElevated.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "About NEHASTYLE AI • v$versionName",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Created by Onik • Powered by Firebase AI Logic, Google Gemini, ElevenLabs & Cloud Firestore. Device automation requires explicit Accessibility consent; Video Studio creates scripts & 16:9 thumbnails; Coding Sandbox executes isolated JS locally.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
