package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.example.ui.theme.Alarm
import androidx.compose.material.icons.filled.Delete
import com.example.ui.theme.Description
import com.example.ui.theme.Event
import com.example.ui.theme.Mic
import androidx.compose.material.icons.filled.Search
import com.example.ui.theme.Timer
import com.example.ui.theme.UploadFile
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.automation.ProductivitySystemHelper
import com.example.data.security.DraftAutoSaveStore
import com.example.ui.components.NehastyleBrandHeader
import com.example.ui.theme.AmberGlow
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Checkbox
import androidx.compose.ui.graphics.Color
import com.example.data.remote.firestore.TodoPriority
import com.example.ui.components.FormattedMessageText
import com.example.ui.viewmodel.PlatformViewModel
import com.example.ui.viewmodel.WorkspaceViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductivityNotesScreen(
    viewModel: WorkspaceViewModel,
    onBack: () -> Unit,
    platformVm: PlatformViewModel? = null
) {
    val context = LocalContext.current
    val notes by viewModel.voiceNotes.collectAsStateWithLifecycle()
    val loadedDoc by viewModel.loadedDocument.collectAsStateWithLifecycle()
    val docAnswer by viewModel.documentAnswer.collectAsStateWithLifecycle()
    val isStructuringNote by viewModel.isStructuringNote.collectAsStateWithLifecycle()
    val isProcessingDoc by viewModel.isProcessingDocument.collectAsStateWithLifecycle()
    val conflictResult by viewModel.calendarConflicts.collectAsStateWithLifecycle()
    val cloudTodos = platformVm?.todos?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val dailySummary = platformVm?.dailySummaryText?.collectAsStateWithLifecycle()?.value.orEmpty()

    val draftStore = remember(context) { DraftAutoSaveStore(context) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Voice Notes, 1 = PDF & Docs Q&A, 2 = Alarms & Calendar, 3 = Cloud To-Do
    var noteDraft by remember { mutableStateOf(draftStore.readDraft(DraftAutoSaveStore.KEY_VOICE_NOTE_BODY)) }
    var noteTags by remember { mutableStateOf("Work") }
    var noteSearch by remember { mutableStateOf("") }

    var docQuestion by remember { mutableStateOf(draftStore.readDraft(DraftAutoSaveStore.KEY_DOC_QUESTION)) }
    var todoTitle by remember { mutableStateOf("") }
    var todoDue by remember { mutableStateOf("") }
    var todoPriority by remember { mutableStateOf(TodoPriority.MEDIUM) }

    LaunchedEffect(noteDraft) {
        draftStore.saveDraft(DraftAutoSaveStore.KEY_VOICE_NOTE_BODY, noteDraft)
    }
    LaunchedEffect(docQuestion) {
        draftStore.saveDraft(DraftAutoSaveStore.KEY_DOC_QUESTION, docQuestion)
    }

    var alarmHour by remember { mutableStateOf("7") }
    var alarmMinute by remember { mutableStateOf("30") }
    var alarmLabel by remember { mutableStateOf("Morning Focus") }
    var timerMinutes by remember { mutableStateOf("15") }
    var calendarTitle by remember { mutableStateOf("Project Sync") }
    var scheduleFeedback by remember { mutableStateOf<String?>(null) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceRecognizer.startListening(
                languageTag = "en-US",
                onResult = { spoken ->
                    noteDraft = if (noteDraft.isBlank()) spoken else "$noteDraft $spoken"
                },
                onFailure = {}
            )
        }
    }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.loadDocumentUri(uri)
    }

    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val now = System.currentTimeMillis() + 3_600_000L
        viewModel.checkCalendarConflictsForWindow(calendarTitle, now, now + 3_600_000L)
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
                subtitle = "Notes, Docs & Schedule",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Voice Notes", "PDF & Docs", "Alarms & Cal", "Cloud To-Do").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("prod_tab_$idx")
                    )
                }
            }

            if (selectedTab == 0) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Voice Note to Structured Summary", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            label = { Text("Dictate or type raw note") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("voice_note_input")
                        )
                        OutlinedTextField(
                            value = noteTags,
                            onValueChange = { noteTags = it },
                            label = { Text("Tag / Category") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.voiceRecognizer.startListening("en-US", {
                                            noteDraft = if (noteDraft.isBlank()) it else "$noteDraft $it"
                                        }, {})
                                    } else {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = null, tint = CoralAccent)
                                Spacer(Modifier.size(4.dp))
                                Text("Dictate", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    viewModel.structureAndSaveVoiceNote(noteDraft, noteTags)
                                    noteDraft = ""
                                    draftStore.clearDraft(DraftAutoSaveStore.KEY_VOICE_NOTE_BODY)
                                },
                                enabled = !isStructuringNote && noteDraft.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("save_voice_note_btn")
                            ) {
                                if (isStructuringNote) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                                } else {
                                    Text("Structure & Save", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteSearch,
                    onValueChange = { noteSearch = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MintSoft) },
                    label = { Text("Search Notes & Action Items") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val filtered = notes.filter {
                    noteSearch.isBlank() ||
                        it.title.contains(noteSearch, true) ||
                        it.structuredSummary.contains(noteSearch, true) ||
                        it.actionItems.contains(noteSearch, true) ||
                        it.tags.contains(noteSearch, true)
                }

                filtered.forEach { note ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(note.tags, style = MaterialTheme.typography.labelSmall, color = MintSoft)
                                }
                                IconButton(
                                    onClick = { viewModel.deleteVoiceNote(note.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = CrimsonAlert)
                                }
                            }
                            Text(note.structuredSummary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            if (note.actionItems.isNotBlank()) {
                                Text("Action Items:\n${note.actionItems}", style = MaterialTheme.typography.bodySmall, color = EmeraldGlow)
                            }
                        }
                    }
                }
            }

            if (selectedTab == 1) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Document & PDF Question-Answering", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "Uses Android's zero-permission Document Picker for PDF, TXT, Markdown, CSV, and JSON files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                docPickerLauncher.launch(
                                    arrayOf("application/pdf", "text/plain", "text/markdown", "text/csv", "application/json")
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_document_btn")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, tint = MintSoft)
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = loadedDoc?.let { "${it.displayName} (${it.pageCount} page(s))" } ?: "Select PDF or Document",
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        loadedDoc?.let { doc ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Description, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(18.dp))
                                Text("Ready: ${doc.displayName}", style = MaterialTheme.typography.labelLarge, color = EmeraldGlow)
                            }
                        }

                        OutlinedTextField(
                            value = docQuestion,
                            onValueChange = { docQuestion = it },
                            label = { Text("Ask a question about this document") },
                            placeholder = { Text("Extract key obligations, dates, or summary...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("doc_question_input")
                        )
                        Button(
                            onClick = { viewModel.askDocumentQuestion(docQuestion) },
                            enabled = loadedDoc != null && !isProcessingDoc,
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ask_doc_btn")
                        ) {
                            if (isProcessingDoc) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                            } else {
                                Text("Analyze Document")
                            }
                        }
                        if (docAnswer.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(docAnswer, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                }
            }

            if (selectedTab == 2) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, AmberGlow.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Alarms, Timers & Calendar Conflict Alerts", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = alarmHour,
                                onValueChange = { alarmHour = it.filter(Char::isDigit).take(2) },
                                label = { Text("Hour (0-23)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = alarmMinute,
                                onValueChange = { alarmMinute = it.filter(Char::isDigit).take(2) },
                                label = { Text("Min") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = alarmLabel,
                            onValueChange = { alarmLabel = it },
                            label = { Text("Alarm / Timer Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val res = ProductivitySystemHelper.setAlarm(
                                        context,
                                        alarmHour.toIntOrNull() ?: 7,
                                        alarmMinute.toIntOrNull() ?: 30,
                                        alarmLabel
                                    )
                                    scheduleFeedback = res.getOrElse { it.localizedMessage }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("set_alarm_btn")
                            ) {
                                Icon(Icons.Filled.Alarm, contentDescription = null)
                                Spacer(Modifier.size(4.dp))
                                Text("Set Alarm", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    val mins = (timerMinutes.toIntOrNull() ?: 15).coerceAtLeast(1)
                                    val res = ProductivitySystemHelper.setTimer(context, mins * 60, alarmLabel)
                                    scheduleFeedback = res.getOrElse { it.localizedMessage }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("set_timer_btn")
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = CoralAccent)
                                Spacer(Modifier.size(4.dp))
                                Text("${timerMinutes.ifBlank { "15" }}m Timer", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OutlinedTextField(
                            value = timerMinutes,
                            onValueChange = { timerMinutes = it.filter(Char::isDigit).take(3) },
                            label = { Text("Timer Duration (minutes)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = calendarTitle,
                            onValueChange = { calendarTitle = it },
                            label = { Text("Calendar Event Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
                                    val start = System.currentTimeMillis() + 3_600_000L
                                    if (hasPerm) {
                                        viewModel.checkCalendarConflictsForWindow(calendarTitle, start, start + 3_600_000L)
                                    } else {
                                        calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("check_conflicts_btn")
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = AmberGlow)
                                Spacer(Modifier.size(4.dp))
                                Text("Check Conflicts", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    val start = System.currentTimeMillis() + 3_600_000L
                                    val res = ProductivitySystemHelper.openCalendarEventInsert(
                                        context, calendarTitle, start, start + 3_600_000L, "Scheduled via Nehastyle AI"
                                    )
                                    scheduleFeedback = res.getOrElse { it.localizedMessage }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralAccent, contentColor = CosmicObsidian),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("add_calendar_btn")
                            ) {
                                Icon(Icons.Filled.Event, contentDescription = null)
                                Spacer(Modifier.size(4.dp))
                                Text("Add Event", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        scheduleFeedback?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = MintSoft)
                        }

                        conflictResult?.let { cr ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, if (cr.conflicts.isNotEmpty()) CrimsonAlert else EmeraldGlow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (cr.conflicts.isEmpty()) "No schedule conflicts detected in the next hour." else cr.conflicts.joinToString("\n"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (cr.conflicts.isEmpty()) EmeraldGlow else CrimsonAlert
                                    )
                                    cr.fallbackNotice?.let {
                                        Text(it, style = MaterialTheme.typography.labelSmall, color = AmberGlow)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (selectedTab == 3) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Cloud To-Do List & Daily Planner", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        OutlinedTextField(
                            value = todoTitle,
                            onValueChange = { todoTitle = it },
                            label = { Text("Task Title") },
                            placeholder = { Text("e.g., Prepare presentation deck") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("todo_title_input")
                        )
                        OutlinedTextField(
                            value = todoDue,
                            onValueChange = { todoDue = it },
                            label = { Text("Due Window (optional)") },
                            placeholder = { Text("e.g., Today 5:00 PM") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TodoPriority.entries.forEach { p ->
                                FilterChip(
                                    selected = todoPriority == p,
                                    onClick = { todoPriority = p },
                                    label = { Text(p.name) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    platformVm?.addTodo(
                                        title = todoTitle.trim(),
                                        priority = todoPriority,
                                        dueLabel = todoDue.trim().ifBlank { null }
                                    )
                                    todoTitle = ""
                                    todoDue = ""
                                },
                                enabled = platformVm != null && todoTitle.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("add_todo_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.size(4.dp))
                                Text("Add Task", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { platformVm?.generateDailyTaskSummary() },
                                enabled = platformVm != null,
                                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.65f)),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ai_daily_plan_btn")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MintSoft)
                                Spacer(Modifier.size(4.dp))
                                Text("AI Daily Plan", color = MintSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (dailySummary.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CosmicObsidian.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("AI Priority Summary", style = MaterialTheme.typography.labelLarge, color = MintSoft)
                                    FormattedMessageText(text = dailySummary, textColor = TextPrimary)
                                }
                            }
                        }
                    }
                }

                cloudTodos.forEach { task ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, if (task.completed) EmeraldGlow.copy(alpha = 0.5f) else CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { platformVm?.toggleTodo(task) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                val meta = buildString {
                                    append(task.priority)
                                    if (!task.dueLabel.isNullOrBlank()) append(" • ${task.dueLabel}")
                                    if (task.completed) append(" • Done")
                                }
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = if (task.completed) EmeraldGlow else CoralAccent)
                            }
                            IconButton(
                                onClick = { platformVm?.deleteTodo(task.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
