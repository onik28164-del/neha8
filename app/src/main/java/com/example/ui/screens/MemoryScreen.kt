package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import com.example.ui.theme.History
import com.example.ui.theme.PrivacyTip
import com.example.ui.theme.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MemoryEntity
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicCardElevated
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MintSoft
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WallpaperScreenScrim
import com.example.ui.viewmodel.AssistantViewModel
import com.example.ui.viewmodel.PlatformViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryScreen(
    viewModel: AssistantViewModel,
    onOpenApiSettings: () -> Unit,
    platformVm: PlatformViewModel? = null
) {
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val messages by viewModel.allMessages.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val cloudMemories = platformVm?.cloudMemories?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val cloudStatus = platformVm?.statusBanner?.collectAsStateWithLifecycle()?.value

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Long-term Memories, 1 = Conversation History
    var searchQuery by remember { mutableStateOf("") }
    var historySearchQuery by remember { mutableStateOf("") }
    var showPinnedOnly by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredMemories = remember(memories, searchQuery) {
        if (searchQuery.isBlank()) memories
        else memories.filter {
            it.content.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredHistory = remember(messages, historySearchQuery, showPinnedOnly) {
        messages
            .asReversed()
            .filter { msg ->
                (!showPinnedOnly || msg.isPinned) &&
                    (historySearchQuery.isBlank() || msg.chatText.contains(historySearchQuery, ignoreCase = true))
            }
            .sortedByDescending { it.isPinned }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = RosePrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_memory_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add memory")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(WallpaperScreenScrim)
                .padding(innerPadding)
        ) {
            NehastyleBrandHeader(
                subtitle = "Memory & History",
                showApiSettingsButton = true,
                onApiSettingsClick = onOpenApiSettings
            )

            // Tab Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { selectedTab = 0 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedTab == 0) CosmicCardElevated else CosmicCard,
                    border = BorderStroke(1.dp, if (selectedTab == 0) RosePrimary else CosmicCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = if (selectedTab == 0) RosePrimary else EmeraldGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = "Memories (${memories.size})",
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    onClick = { selectedTab = 1 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selectedTab == 1) CosmicCardElevated else CosmicCard,
                    border = BorderStroke(1.dp, if (selectedTab == 1) EmeraldGlow else CosmicCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.History,
                            contentDescription = null,
                            tint = if (selectedTab == 1) EmeraldGlow else CoralAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = "History (${messages.size})",
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                // Memory Settings + Search
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Use memories in AI context", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Switch(checked = prefs.injectMemories, onCheckedChange = viewModel::setInjectMemories)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Suggest saving new memories", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Switch(checked = prefs.autoSaveMemories, onCheckedChange = viewModel::setAutoSaveMemories)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                                Text("Private No-Memory Mode", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                            Switch(
                                checked = prefs.privateNoMemoryMode,
                                onCheckedChange = { viewModel.togglePrivateNoMemoryMode() },
                                modifier = Modifier.testTag("memory_private_mode_switch")
                            )
                        }
                        if (platformVm != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Cloud Sync (${cloudMemories.size} saved)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintSoft
                                )
                                OutlinedButton(
                                    onClick = { platformVm.syncLocalMemoriesToCloud() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("memory_cloud_sync_btn")
                                ) {
                                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = MintSoft, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Sync Cloud", color = MintSoft, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (!cloudStatus.isNullOrBlank()) {
                                Text(cloudStatus, style = MaterialTheme.typography.labelSmall, color = EmeraldGlow)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search saved memories...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = CoralAccent) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )

                if (filteredMemories.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Psychology, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.size(10.dp))
                        Text("No memories saved yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Nehastyle learns preferences and key facts with your consent, or tap + to add one manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredMemories, key = { it.id }) { mem ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CosmicCard,
                                border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(mem.category, style = MaterialTheme.typography.labelSmall, color = MintSoft)
                                        Text(mem.content, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                        Text("Source: ${mem.source}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    IconButton(onClick = { editingMemory = mem }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit memory", tint = MintSoft)
                                    }
                                    IconButton(onClick = { viewModel.deleteMemory(mem.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = CrimsonAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Conversation History Tab with Search, Pin & Clear Controls
                OutlinedTextField(
                    value = historySearchQuery,
                    onValueChange = { historySearchQuery = it },
                    placeholder = { Text("Search conversation history...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MintSoft) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("history_search_input")
                )

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = showPinnedOnly,
                        onClick = { showPinnedOnly = !showPinnedOnly },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (showPinnedOnly) RosePrimary else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Pinned (${messages.count { it.isPinned }})", maxLines = 1) },
                        modifier = Modifier.testTag("history_pinned_filter")
                    )
                    OutlinedButton(
                        onClick = { viewModel.clearChatHistory(keepPinned = true) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f))
                    ) {
                        Text("Keep Pinned", color = MintSoft, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.clearChatHistory(keepPinned = false) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Clear All", color = CrimsonAlert, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }

                if (filteredHistory.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = MintSoft, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = if (showPinnedOnly) "No pinned messages yet" else "No conversation history yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                } else {
                    val fmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredHistory, key = { it.id }) { msg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (msg.isPinned) RosePrimary.copy(alpha = 0.7f) else CosmicCardBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (msg.role == "user") "You" else "Nehastyle AI",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (msg.role == "user") CoralAccent else MintSoft
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(fmt.format(Date(msg.timestamp)), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            IconButton(onClick = { viewModel.togglePinMessage(msg) }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = if (msg.isPinned) "Unpin" else "Pin",
                                                    tint = if (msg.isPinned) RosePrimary else TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(onClick = { viewModel.deleteChatMessage(msg.id) }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Delete message",
                                                    tint = CrimsonAlert,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(msg.chatText, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MemoryEditorDialog(
            title = "Add AI Memory",
            initialCategory = "PREFERENCE",
            initialContent = "",
            onConfirm = { cat, content ->
                viewModel.addManualMemory(cat, content)
                platformVm?.syncMemoryToCloud(cat, content, "Manual")
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingMemory?.let { mem ->
        MemoryEditorDialog(
            title = "Edit Memory",
            initialCategory = mem.category,
            initialContent = mem.content,
            onConfirm = { cat, content ->
                viewModel.updateMemory(mem, content, cat)
                editingMemory = null
            },
            onDismiss = { editingMemory = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryEditorDialog(
    title: String,
    initialCategory: String,
    initialContent: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(initialCategory) }
    var content by remember { mutableStateOf(initialContent) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicCard,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PREFERENCE", "FACT", "PERSON", "GOAL").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Memory Content") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(category, content) },
                enabled = content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
