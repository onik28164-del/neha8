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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.example.ui.theme.Calculate
import com.example.ui.theme.CurrencyExchange
import androidx.compose.material.icons.filled.Delete
import com.example.ui.theme.Mic
import com.example.ui.theme.Psychology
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
import com.example.ui.viewmodel.WorkspaceViewModel
import kotlin.math.abs
import kotlin.math.floor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradingToolsScreen(
    viewModel: WorkspaceViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val journal by viewModel.tradingJournal.collectAsStateWithLifecycle()
    val watchlistNotes by viewModel.watchlistNotes.collectAsStateWithLifecycle()
    val fxResult by viewModel.fxResult.collectAsStateWithLifecycle()
    val isLoadingFx by viewModel.isLoadingFx.collectAsStateWithLifecycle()
    val isAnalyzingJournal by viewModel.isAnalyzingJournal.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Risk Calc, 1 = Voice Journal, 2 = FX & Watchlist

    // Risk Calculator inputs
    var capitalStr by remember { mutableStateOf("10000") }
    var riskPctStr by remember { mutableStateOf("1.0") }
    var entryStr by remember { mutableStateOf("185.00") }
    var stopLossStr by remember { mutableStateOf("180.00") }
    var targetStr by remember { mutableStateOf("195.00") }

    // Journal inputs
    var jSymbol by remember { mutableStateOf("AAPL") }
    var jSetup by remember { mutableStateOf("") }
    var jMistakes by remember { mutableStateOf("") }
    var jEmotion by remember { mutableStateOf("Disciplined") }
    var jRiskPct by remember { mutableStateOf("1.0") }
    var jRr by remember { mutableStateOf("2.0") }

    // FX & Watchlist inputs
    var fxAmount by remember { mutableStateOf("100") }
    var fxFrom by remember { mutableStateOf("USD") }
    var fxTo by remember { mutableStateOf("INR") }
    var watchSymbol by remember { mutableStateOf("NVDA") }
    var watchNote by remember { mutableStateOf("") }
    var watchTarget by remember { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceRecognizer.startListening("en-US", { spoken ->
                jSetup = if (jSetup.isBlank()) spoken else "$jSetup $spoken"
            }, {})
        }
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
                subtitle = "Risk, Journal & FX",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Risk Calc", "Voice Journal", "FX & Watchlist").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f).testTag("trading_tab_$idx")
                    )
                }
            }

            if (selectedTab == 0) {
                val capital = capitalStr.toDoubleOrNull() ?: 0.0
                val riskPct = riskPctStr.toDoubleOrNull() ?: 0.0
                val entry = entryStr.toDoubleOrNull() ?: 0.0
                val stop = stopLossStr.toDoubleOrNull() ?: 0.0
                val target = targetStr.toDoubleOrNull() ?: 0.0

                val maxRiskUsd = capital * (riskPct / 100.0)
                val riskPerShare = abs(entry - stop)
                val shares = if (riskPerShare > 0.0001) floor(maxRiskUsd / riskPerShare).toInt() else 0
                val positionCost = shares * entry
                val rewardPerShare = abs(target - entry)
                val rrRatio = if (riskPerShare > 0.0001) rewardPerShare / riskPerShare else 0.0

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Calculate, contentDescription = null, tint = EmeraldGlow)
                            Text("Position-Size & Risk-per-Trade Calculator", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = capitalStr, onValueChange = { capitalStr = it }, label = { Text("Capital ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = riskPctStr, onValueChange = { riskPctStr = it }, label = { Text("Risk (%)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = entryStr, onValueChange = { entryStr = it }, label = { Text("Entry ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = stopLossStr, onValueChange = { stopLossStr = it }, label = { Text("Stop-Loss ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = targetStr, onValueChange = { targetStr = it }, label = { Text("Target ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CosmicObsidian.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("risk_calc_result")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Recommended Size: $shares shares", style = MaterialTheme.typography.titleMedium, color = MintSoft)
                                Text("Max Dollar Risk: $${String.format("%.2f", maxRiskUsd)} (${riskPctStr}%)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("Total Position Value: $${String.format("%.2f", positionCost)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("Planned Reward : Risk = ${String.format("%.2f", rrRatio)}R", style = MaterialTheme.typography.labelLarge, color = if (rrRatio >= 2.0) EmeraldGlow else AmberGlow)
                                if (riskPct > 2.5 || (capital > 0 && positionCost > capital)) {
                                    Text(
                                        "Risk Alert: Position exceeds conservative limits (${if (riskPct > 2.5) "high % risk" else "exceeds capital"}).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonAlert
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTab == 1) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Voice Post-Session Trading Journal", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "For disciplined process self-review only — never personalized financial advice.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = jSymbol, onValueChange = { jSymbol = it.uppercase() }, label = { Text("Symbol") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = jRiskPct, onValueChange = { jRiskPct = it }, label = { Text("Risk %") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = jRr, onValueChange = { jRr = it }, label = { Text("R:R") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Disciplined", "Calm", "FOMO", "Hesitant", "Overconfident").forEach { emo ->
                                FilterChip(selected = jEmotion == emo, onClick = { jEmotion = emo }, label = { Text(emo) })
                            }
                        }
                        OutlinedTextField(
                            value = jSetup,
                            onValueChange = { jSetup = it },
                            label = { Text("Setup Notes & Execution") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("journal_setup_input")
                        )
                        OutlinedTextField(
                            value = jMistakes,
                            onValueChange = { jMistakes = it },
                            label = { Text("Mistakes / Discipline Lessons") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        viewModel.voiceRecognizer.startListening("en-US", {
                                            jSetup = if (jSetup.isBlank()) it else "$jSetup $it"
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
                                    viewModel.saveJournalEntry(
                                        symbol = jSymbol,
                                        setupNotes = jSetup,
                                        mistakes = jMistakes,
                                        emotionTag = jEmotion,
                                        riskPercent = jRiskPct.toDoubleOrNull() ?: 1.0,
                                        plannedRr = jRr.toDoubleOrNull() ?: 2.0,
                                        runAiSelfReview = true
                                    )
                                    jSetup = ""
                                    jMistakes = ""
                                },
                                enabled = !isAnalyzingJournal && jSetup.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("save_journal_btn")
                            ) {
                                if (isAnalyzingJournal) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                                } else {
                                    Icon(Icons.Filled.Psychology, contentDescription = null)
                                    Spacer(Modifier.size(4.dp))
                                    Text("Log + AI Review", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                journal.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${entry.symbol} • ${entry.emotionTag}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Risk ${entry.riskPercent}% • Planned ${entry.plannedRr}R", style = MaterialTheme.typography.labelSmall, color = MintSoft)
                                }
                                IconButton(
                                    onClick = { viewModel.deleteJournalEntry(entry.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete entry", tint = CrimsonAlert)
                                }
                            }
                            Text(entry.setupNotes, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            if (entry.mistakes.isNotBlank()) {
                                Text("Lessons: ${entry.mistakes}", style = MaterialTheme.typography.bodySmall, color = AmberGlow)
                            }
                            if (entry.aiReflection.isNotBlank()) {
                                Text("Self-Review Coach:\n${entry.aiReflection}", style = MaterialTheme.typography.bodySmall, color = EmeraldGlow)
                            }
                        }
                    }
                }
            }

            if (selectedTab == 2) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.CurrencyExchange, contentDescription = null, tint = MintSoft)
                            Text("Live Currency Converter", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = fxAmount, onValueChange = { fxAmount = it }, label = { Text("Amount") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = fxFrom, onValueChange = { fxFrom = it.uppercase().take(3) }, label = { Text("From") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = fxTo, onValueChange = { fxTo = it.uppercase().take(3) }, label = { Text("To") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = { viewModel.convertCurrency(fxAmount.toDoubleOrNull() ?: 1.0, fxFrom, fxTo) },
                            enabled = !isLoadingFx,
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("convert_fx_btn")
                        ) {
                            if (isLoadingFx) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
                            } else {
                                Text("Convert via Live Market Rate", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        fxResult?.let { fx ->
                            Text(
                                text = "${fx.pairSymbol}: ${String.format("%.2f", fx.convertedAmount)} (Rate: ${String.format("%.4f", fx.rate)})",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldGlow
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, CosmicCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Watchlist Research Notes", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = watchSymbol, onValueChange = { watchSymbol = it.uppercase() }, label = { Text("Ticker") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = watchTarget, onValueChange = { watchTarget = it }, label = { Text("Alert Target $") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = watchNote, onValueChange = { watchNote = it }, label = { Text("Thesis / Catalyst Note") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                viewModel.saveWatchlistNote(watchSymbol, watchNote, watchTarget.toDoubleOrNull())
                                watchNote = ""
                            },
                            enabled = watchSymbol.isNotBlank() && watchNote.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Save Watchlist Note", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                watchlistNotes.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CosmicCard,
                        border = BorderStroke(1.dp, CosmicCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                val tgt = item.targetPriceUsd?.let { " • Target $${String.format("%.2f", it)}" }.orEmpty()
                                Text("${item.symbol}$tgt", style = MaterialTheme.typography.titleMedium, color = MintSoft)
                                Text(item.note, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            }
                            IconButton(
                                onClick = { viewModel.deleteWatchlistNote(item.symbol) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
