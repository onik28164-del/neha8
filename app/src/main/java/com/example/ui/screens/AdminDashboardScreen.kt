package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.firestore.AccountStatus
import com.example.data.remote.firestore.UserRole
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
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
fun AdminDashboardScreen(
    platformVm: PlatformViewModel,
    onBack: () -> Unit
) {
    val profile by platformVm.userProfile.collectAsStateWithLifecycle()
    val sysConfig by platformVm.systemConfig.collectAsStateWithLifecycle()
    val allUsers by platformVm.allUsers.collectAsStateWithLifecycle()
    val auditLogs by platformVm.auditLogs.collectAsStateWithLifecycle()
    val backups by platformVm.backups.collectAsStateWithLifecycle()
    val statusBanner by platformVm.statusBanner.collectAsStateWithLifecycle()
    val errorBanner by platformVm.errorBanner.collectAsStateWithLifecycle()
    val isAuthorized = platformVm.isCurrentUserAdmin()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NehastyleBrandHeader(
            subtitle = "Admin & Owner Control Panel",
            showBackButton = true,
            onBackClick = onBack,
            showApiSettingsButton = false
        )

        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!isAuthorized) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CrimsonAlert.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().testTag("admin_access_denied")
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = CrimsonAlert)
                        Text("Owner / Admin Authorization Required", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Signed in as ${profile?.email ?: "Unknown"} (${profile?.role ?: "USER"}). Only verified Owner or Admin accounts can modify system configuration or manage users.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                return@Column
            }

            if (!statusBanner.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = EmeraldGlow.copy(alpha = 0.16f), border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f))) {
                    Text(statusBanner.orEmpty(), color = TextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
            if (!errorBanner.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = CrimsonAlert.copy(alpha = 0.16f), border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.5f))) {
                    Text(errorBanner.orEmpty(), color = TextPrimary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            // 1. Owner Profile & Live Analytics Overview
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = ElectricCyan)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Owner: ${profile?.displayName ?: "Onik"} (${profile?.role ?: "OWNER"})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminMetricBox("Users", allUsers.size.toString(), ElectricBlue, Modifier.weight(1f))
                        AdminMetricBox("Audit Events", auditLogs.size.toString(), ElectricPurple, Modifier.weight(1f))
                        AdminMetricBox("Backups", backups.size.toString(), EmeraldGlow, Modifier.weight(1f))
                    }
                }
            }

            // 2. Emergency Stop & Maintenance Safety Controls
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, if (sysConfig.emergencyStopped) CrimsonAlert else CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Block, contentDescription = null, tint = CrimsonAlert)
                        Text("Emergency & Governance Controls", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    AdminToggleRow("Emergency Stop (Pause All AI)", sysConfig.emergencyStopped) {
                        platformVm.updateSystemConfig(sysConfig.copy(emergencyStopped = it))
                    }
                    AdminToggleRow("Maintenance Mode (Admins Only)", sysConfig.maintenanceMode) {
                        platformVm.updateSystemConfig(sysConfig.copy(maintenanceMode = it))
                    }
                    AdminToggleRow("AI Image Studio Enabled", sysConfig.imageStudioEnabled) {
                        platformVm.updateSystemConfig(sysConfig.copy(imageStudioEnabled = it))
                    }
                    AdminToggleRow("AI Video Studio Enabled", sysConfig.videoStudioEnabled) {
                        platformVm.updateSystemConfig(sysConfig.copy(videoStudioEnabled = it))
                    }
                    AdminToggleRow("AI Coding Studio Enabled", sysConfig.codingStudioEnabled) {
                        platformVm.updateSystemConfig(sysConfig.copy(codingStudioEnabled = it))
                    }
                    AdminToggleRow("Voice Studio Enabled", sysConfig.voiceStudioEnabled) {
                        platformVm.updateSystemConfig(sysConfig.copy(voiceStudioEnabled = it))
                    }
                    AdminToggleRow("Device Control Enabled", sysConfig.deviceControlEnabled) {
                        platformVm.updateSystemConfig(sysConfig.copy(deviceControlEnabled = it))
                    }

                    Text("Rate Limit: ${sysConfig.maxRequestsPerMinute} requests/min", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Slider(
                        value = sysConfig.maxRequestsPerMinute.toFloat(),
                        onValueChange = { v -> platformVm.updateSystemConfig(sysConfig.copy(maxRequestsPerMinute = v.toLong().coerceIn(5L, 200L))) },
                        valueRange = 5f..200f
                    )

                    Text("Global Default AI Model: ${sysConfig.defaultAiModel}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-2.5-pro").forEach { m ->
                            FilterChip(
                                selected = sysConfig.defaultAiModel == m,
                                onClick = { platformVm.updateSystemConfig(sysConfig.copy(defaultAiModel = m)) },
                                label = { Text(m) }
                            )
                        }
                    }
                }
            }

            // 3. User RBAC Management
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ElectricCyan)
                        Text("User & Role Management (${allUsers.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    if (allUsers.isEmpty()) {
                        Text("No users loaded yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    } else {
                        allUsers.forEach { target ->
                            val role = UserRole.safeParse(target.role)
                            val status = AccountStatus.safeParse(target.status)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicDeepNavy.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, CosmicCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${target.displayName} • ${target.email}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text("Role: ${role.name} | Status: ${status.name}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    if (role != UserRole.OWNER) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = {
                                                val nextRole = if (role == UserRole.ADMIN) UserRole.USER else UserRole.ADMIN
                                                platformVm.updateUserRoleOrStatus(target, nextRole, status)
                                            }) {
                                                Text(if (role == UserRole.ADMIN) "Demote User" else "Make Admin")
                                            }
                                            OutlinedButton(onClick = {
                                                val nextStatus = if (status == AccountStatus.ACTIVE) AccountStatus.SUSPENDED else AccountStatus.ACTIVE
                                                platformVm.updateUserRoleOrStatus(target, role, nextStatus)
                                            }) {
                                                Text(if (status == AccountStatus.ACTIVE) "Suspend" else "Activate")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Backup Snapshots & Audit Logs
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CosmicCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Security Audit & System Logs", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Button(
                            onClick = { platformVm.createCloudBackup("Admin Snapshot") },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White)
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Backup Now")
                        }
                    }
                    HorizontalDivider(color = CosmicCardBorder.copy(alpha = 0.5f))
                    if (auditLogs.isEmpty()) {
                        Text("No audit events logged yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    } else {
                        auditLogs.take(15).forEach { log ->
                            val sevColor = when (log.severity) {
                                "CRITICAL", "ERROR" -> CrimsonAlert
                                "WARN" -> AmberGlow
                                else -> ElectricCyan
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CosmicDeepNavy.copy(alpha = 0.78f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("[${log.severity}] ${log.eventType} • ${log.actorEmail}", style = MaterialTheme.typography.labelSmall, color = sevColor, fontWeight = FontWeight.Bold)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AdminMetricBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CosmicDeepNavy.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun AdminToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
