package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.example.ui.theme.AutoAwesome
import com.example.ui.theme.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.NehastyleBrandHeader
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
import com.example.ui.viewmodel.ModulesViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockMarketScreen(
    viewModel: ModulesViewModel,
    onBack: () -> Unit,
    onOpenTradingTools: () -> Unit = {}
) {
    val context = LocalContext.current
    val quote by viewModel.selectedQuote.collectAsStateWithLifecycle()
    val news by viewModel.marketNews.collectAsStateWithLifecycle()
    val aiReport by viewModel.stockAiReport.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingStock.collectAsStateWithLifecycle()
    val stockError by viewModel.stockError.collectAsStateWithLifecycle()
    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val holdings by viewModel.holdings.collectAsStateWithLifecycle()
    val orders by viewModel.tradeOrders.collectAsStateWithLifecycle()
    val tradeFeedback by viewModel.tradeFeedback.collectAsStateWithLifecycle()

    var tickerInput by remember { mutableStateOf("AAPL") }
    var sharesInput by remember { mutableStateOf("5") }
    var pendingTradeSide by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.ensureInitialStockLoaded()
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
                subtitle = "Stock Market AI",
                showBackButton = true,
                onBackClick = onBack,
                showApiSettingsButton = false
            )

            Surface(
                onClick = onOpenTradingTools,
                shape = RoundedCornerShape(14.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_trading_tools_shortcut")
            ) {
                Text(
                    text = "Open Risk Calculator, Voice Journal & FX Tools →",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldGlow,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            // Search Ticker Bar + Quick Watchlist Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = tickerInput,
                    onValueChange = { tickerInput = it.uppercase() },
                    label = { Text("Ticker Symbol") },
                    placeholder = { Text("AAPL, NVDA, RELIANCE.NS") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stock_ticker_input")
                )
                Button(
                    onClick = { viewModel.loadStock(tickerInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("stock_search_btn")
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Lookup stock")
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AAPL", "NVDA", "TSLA", "MSFT", "RELIANCE.NS", "TCS.NS").forEach { sym ->
                    FilterChip(
                        selected = quote?.symbol == sym,
                        onClick = {
                            tickerInput = sym
                            viewModel.loadStock(sym)
                        },
                        label = { Text(sym, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = RosePrimary, modifier = Modifier.size(28.dp))
                }
            }

            stockError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonAlert.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CrimsonAlert)
                ) {
                    Text(err, color = CrimsonAlert, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }

            // Live Quote & Interactive 30-Day Canvas Chart
            quote?.let { q ->
                val isPositive = q.changeAmount >= 0.0
                val trendColor = if (isPositive) EmeraldGlow else CrimsonAlert

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, trendColor.copy(alpha = 0.55f)),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.symbol, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text("${q.companyName} • ${q.exchange}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            IconButton(onClick = { viewModel.loadStock(q.symbol) }) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh quote", tint = MintSoft)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${q.currency} ${String.format("%.2f", q.currentPrice)}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${String.format("%+.2f", q.changeAmount)} (${String.format("%+.2f", q.changePercent)}%)",
                                style = MaterialTheme.typography.titleMedium,
                                color = trendColor
                            )
                        }

                        Text(
                            text = "Day Low: ${String.format("%.2f", q.dayLow)} • Day High: ${String.format("%.2f", q.dayHigh)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )

                        if (q.chartPoints.size >= 2) {
                            StockSparklineCanvas(
                                points = q.chartPoints,
                                lineColor = trendColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                            )
                        }

                        Button(
                            onClick = { viewModel.analyzeSelectedStockWithAi() },
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stock_ai_analyze_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Generate AI Stock & Risk Analysis", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (aiReport.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CosmicCard,
                    border = BorderStroke(1.dp, EmeraldGlow.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AI Research & Risk Analysis", style = MaterialTheme.typography.titleMedium, color = MintSoft)
                        Text(aiReport, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }

            // Paper Trading Simulator Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicCard,
                border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.55f)),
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
                        Column {
                            Text("Paper Trading Simulator", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Virtual Cash: $${String.format("%,.2f", wallet?.cashBalanceUsd ?: 100_000.0)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldGlow
                            )
                        }
                        TextButton(onClick = { viewModel.resetPaperPortfolio() }) {
                            Text("Reset", color = TextSecondary)
                        }
                    }

                    quote?.let { q ->
                        OutlinedTextField(
                            value = sharesInput,
                            onValueChange = { sharesInput = it },
                            label = { Text("Shares of ${q.symbol}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { pendingTradeSide = "BUY" },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGlow, contentColor = CosmicObsidian),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("paper_buy_btn")
                            ) {
                                Text("Buy (Simulated)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { pendingTradeSide = "SELL" },
                                border = BorderStroke(1.dp, CrimsonAlert),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("paper_sell_btn")
                            ) {
                                Text("Sell (Simulated)", color = CrimsonAlert, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    tradeFeedback?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.labelLarge, color = MintSoft)
                    }

                    if (holdings.isNotEmpty()) {
                        Text("Portfolio Holdings", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        holdings.forEach { h ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${h.symbol} • ${String.format("%.2f", h.shares)} sh", color = TextPrimary)
                                Text("Avg $${String.format("%.2f", h.averageCostUsd)}", style = MaterialTheme.typography.labelSmall, color = MintSoft)
                            }
                        }
                    }

                    if (orders.isNotEmpty()) {
                        Text("Recent Orders (${orders.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        orders.take(4).forEach { ord ->
                            Text(
                                text = "${ord.side} ${ord.shares} ${ord.symbol} @ $${String.format("%.2f", ord.priceUsd)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ord.side == "BUY") EmeraldGlow else CrimsonAlert
                            )
                        }
                    }
                }
            }

            // Market News Section
            if (news.isNotEmpty()) {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Newspaper, contentDescription = null, tint = MintSoft)
                            Text("Latest Market News", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        news.forEach { item ->
                            Surface(
                                onClick = {
                                    if (item.link.startsWith("http")) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link)))
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = CosmicObsidian.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, CosmicCardBorder)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    Text(item.publisher, style = MaterialTheme.typography.labelSmall, color = MintSoft)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    // Explicit User Authorization Confirmation before Paper Trade Execution
    pendingTradeSide?.let { side ->
        val q = quote
        val qty = sharesInput.toDoubleOrNull() ?: 0.0
        val total = qty * (q?.currentPrice ?: 0.0)
        AlertDialog(
            onDismissRequest = { pendingTradeSide = null },
            containerColor = CosmicCard,
            title = { Text("Authorize $side Order") },
            text = {
                Text(
                    "Confirm simulated $side of $qty shares of ${q?.symbol} at $${String.format("%.2f", q?.currentPrice ?: 0.0)} (Est. $${String.format("%,.2f", total)}). Real trades always require explicit user authorization."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.executePaperTrade(side, sharesInput)
                        pendingTradeSide = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary, contentColor = TextPrimary)
                ) {
                    Text("Authorize & Execute")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTradeSide = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StockSparklineCanvas(
    points: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val minVal = points.minOrNull() ?: return@Canvas
        val maxVal = points.maxOrNull() ?: return@Canvas
        val range = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalizedY = ((value - minVal) / range).toFloat()
            val y = size.height - (normalizedY * size.height * 0.85f + size.height * 0.08f)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        val lastY = size.height - (((points.last() - minVal) / range).toFloat() * size.height * 0.85f + size.height * 0.08f)
        drawCircle(color = lineColor, radius = 8f, center = Offset(size.width, lastY))
    }
}
