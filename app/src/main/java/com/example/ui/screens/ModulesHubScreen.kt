package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.example.ui.theme.Apps
import com.example.ui.theme.Bolt
import com.example.ui.theme.Calculate
import androidx.compose.material.icons.filled.Call
import com.example.ui.theme.CandlestickChart
import com.example.ui.theme.Code
import com.example.ui.theme.Description
import com.example.ui.theme.PhotoCamera
import com.example.ui.theme.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WallpaperScreenScrim

data class ModuleCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
fun ModulesHubScreen(
    onOpenStockMarket: () -> Unit,
    onOpenCyberSecurity: () -> Unit,
    onOpenPhotoVision: () -> Unit,
    onOpenCallAndDevice: () -> Unit,
    onOpenSmartRoutines: () -> Unit,
    onOpenProductivityNotes: () -> Unit,
    onOpenTradingTools: () -> Unit,
    onOpenWorkbench: () -> Unit,
    onOpenApiSettings: () -> Unit,
    onOpenScreenGuide: () -> Unit = {},
    onOpenHackerSettings: () -> Unit = {}
) {
    val modules = listOf(
        ModuleCardItem(
            id = "module_routines",
            title = "Smart Routines",
            subtitle = "Voice macros, location/activity reminders & clipboard AI",
            icon = Icons.Filled.Bolt,
            accent = RosePrimary,
            onClick = onOpenSmartRoutines
        ),
        ModuleCardItem(
            id = "module_productivity",
            title = "Notes & Docs Q&A",
            subtitle = "Voice notes, PDF/Doc Q&A, alarms & calendar conflicts",
            icon = Icons.Filled.Description,
            accent = EmeraldGlow,
            onClick = onOpenProductivityNotes
        ),
        ModuleCardItem(
            id = "module_trading_tools",
            title = "Risk, Journal & FX",
            subtitle = "Position-size calc, voice journal, FX & watchlist notes",
            icon = Icons.Filled.Calculate,
            accent = MintSoft,
            onClick = onOpenTradingTools
        ),
        ModuleCardItem(
            id = "module_workbench",
            title = "Creator & Dev Lab",
            subtitle = "Hooks/scripts, error/screenshot debugger & prompt templates",
            icon = Icons.Filled.Code,
            accent = CoralAccent,
            onClick = onOpenWorkbench
        ),
        ModuleCardItem(
            id = "module_stocks",
            title = "Stock Market AI",
            subtitle = "Live quotes, charts, AI research, news & paper trading",
            icon = Icons.Filled.CandlestickChart,
            accent = EmeraldGlow,
            onClick = onOpenStockMarket
        ),
        ModuleCardItem(
            id = "module_cyber",
            title = "Ethical Cyber Lab",
            subtitle = "Device audit, vulnerability explainer & security analysis",
            icon = Icons.Filled.Security,
            accent = MintSoft,
            onClick = onOpenCyberSecurity
        ),
        ModuleCardItem(
            id = "module_vision",
            title = "Photo & Vision AI",
            subtitle = "Identify objects, OCR text extraction & document Q&A",
            icon = Icons.Filled.PhotoCamera,
            accent = RosePrimary,
            onClick = onOpenPhotoVision
        ),
        ModuleCardItem(
            id = "module_call_device",
            title = "Calls & Device Control",
            subtitle = "Incoming call assistant, app launcher & YouTube music",
            icon = Icons.Filled.Call,
            accent = CoralAccent,
            onClick = onOpenCallAndDevice
        ),
        ModuleCardItem(
            id = "module_apps_hub",
            title = "App Automation",
            subtitle = "WhatsApp, YouTube, Instagram, Facebook & voice dialing",
            icon = Icons.Filled.Apps,
            accent = EmeraldGlow,
            onClick = onOpenCallAndDevice
        ),
        ModuleCardItem(
            id = "module_screen_guide",
            title = "Screen Guide & Control",
            subtitle = "Screen awareness, guided UI actions, workflows & stop control",
            icon = Icons.Filled.Apps,
            accent = MintSoft,
            onClick = onOpenScreenGuide
        ),
        ModuleCardItem(
            id = "module_hacker_lab",
            title = "Hacker Security Lab",
            subtitle = "Authorized DNS, ports, HTTP headers, TLS & lab notes",
            icon = Icons.Filled.Security,
            accent = RosePrimary,
            onClick = onOpenHackerSettings
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WallpaperScreenScrim)
    ) {
        NehastyleBrandHeader(
            subtitle = "AI Tools & Labs",
            showApiSettingsButton = true,
            onApiSettingsClick = onOpenApiSettings
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 165.dp),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(modules, key = { it.id }) { item ->
                Surface(
                    onClick = item.onClick,
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, item.accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp)
                        .testTag(item.id)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = item.accent.copy(alpha = 0.16f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.accent,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
