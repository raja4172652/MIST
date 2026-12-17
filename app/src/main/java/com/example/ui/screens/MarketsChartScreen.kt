package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.data.model.IndianMarketCatalog
import com.example.data.model.IndicatorOverlay
import com.example.data.model.MarketDataState
import com.example.data.model.NseBseInstrument
import com.example.data.model.SubPaneIndicator
import com.example.data.model.Timeframe
import com.example.data.model.TrendDirection
import com.example.ui.components.ApiKeyRequiredCard
import com.example.ui.components.InteractiveCandlestickChart
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AiCyan
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoNumericLarge
import com.example.ui.theme.MonoNumericMedium
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ExplanationUiState

@Composable
fun MarketsChartScreen(
    selectedInstrument: NseBseInstrument,
    searchQuery: String,
    timeframe: Timeframe,
    activeOverlays: Set<IndicatorOverlay>,
    activeSubPane: SubPaneIndicator,
    marketState: MarketDataState,
    explanationState: ExplanationUiState,
    onSearchChange: (String) -> Unit,
    onSelectInstrument: (NseBseInstrument) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onToggleOverlay: (IndicatorOverlay) -> Unit,
    onSelectSubPane: (SubPaneIndicator) -> Unit,
    onRefresh: () -> Unit,
    onAddToWatchlist: (NseBseInstrument) -> Unit,
    onGenerateAiSetup: () -> Unit,
    onExplainMarket: () -> Unit,
    onOpenPaperTrade: () -> Unit
) {
    val filteredInstruments = IndianMarketCatalog.instruments.filter {
        searchQuery.isBlank() ||
            it.symbol.contains(searchQuery, ignoreCase = true) ||
            it.companyName.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // NSE/BSE Search & Instrument Selector
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search NSE/BSE symbol (e.g. RELIANCE, TCS, INFY)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("market_symbol_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredInstruments, key = { it.key }) { inst ->
                    val isSelected = inst.key == selectedInstrument.key
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectInstrument(inst) },
                        label = { Text("${inst.symbol} (${inst.exchange.name})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BullishEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = BullishEmerald
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Strict Live Data Gate & Chart Area
        when (marketState) {
            is MarketDataState.MissingApiKey -> {
                item {
                    ApiKeyRequiredCard(
                        reason = marketState.reason,
                        missingKeys = marketState.missingKeys,
                        onRetry = onRefresh
                    )
                }
            }
            MarketDataState.Loading -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = BullishEmerald)
                            Text("Fetching verified ${selectedInstrument.symbol} (${selectedInstrument.exchange.name}) ${timeframe.label} OHLCV...", color = TextSecondary)
                        }
                    }
                }
            }
            is MarketDataState.Error -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, BearishCrimson.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Unable to load verified market feed", style = MaterialTheme.typography.titleMedium, color = BearishCrimson)
                            Text(marketState.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Button(onClick = onRefresh, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
            }
            is MarketDataState.StaleWarning -> {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, CautionAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Stale / Incomplete Data Warning", style = MaterialTheme.typography.titleMedium, color = CautionAmber)
                            Text(marketState.reason, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Button(onClick = onRefresh, modifier = Modifier.height(48.dp)) { Text("Refresh") }
                        }
                    }
                }
            }
            is MarketDataState.VerifiedLive -> {
                val quote = marketState.quote
                val tech = marketState.technicals
                val isPositive = quote.change >= 0.0
                val quoteColor = if (isPositive) BullishEmerald else BearishCrimson

                // Live Quote Header
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${quote.symbol} • ${quote.exchange.name}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text("${quote.companyName} | ${quote.providerName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                IconButton(onClick = { onAddToWatchlist(selectedInstrument) }) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = "Save to Watchlist", tint = AiCyan)
                                }
                                IconButton(onClick = onRefresh) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Quote", tint = TextSecondary)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(Formatters.formatInr(quote.price), style = MonoNumericLarge, color = TextPrimary)
                                Text(
                                    "${Formatters.formatInr(quote.change, includeSign = true)} (${Formatters.formatPercent(quote.changePercent)})",
                                    style = MonoNumericMedium,
                                    color = quoteColor
                                )
                            }
                            Text("Verified Timestamp: ${quote.timestampLabel}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }

                // Timeframe + Indicator Overlays + Sub-Pane Selectors
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Timeframe.entries.forEach { tf ->
                            FilterChip(
                                selected = tf == timeframe,
                                onClick = { onSelectTimeframe(tf) },
                                label = { Text(tf.label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IndicatorOverlay.entries.forEach { ov ->
                            FilterChip(
                                selected = ov in activeOverlays,
                                onClick = { onToggleOverlay(ov) },
                                label = { Text(ov.label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SubPaneIndicator.entries.forEach { sp ->
                            FilterChip(
                                selected = sp == activeSubPane,
                                onClick = { onSelectSubPane(sp) },
                                label = { Text(sp.label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                // Interactive Candlestick Canvas
                item {
                    InteractiveCandlestickChart(
                        candles = marketState.candles,
                        technicals = tech,
                        activeOverlays = activeOverlays,
                        subPane = activeSubPane
                    )
                }

                // Action Buttons: AI Setup, AI Explain, Paper Trade
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onGenerateAiSetup,
                            colors = ButtonDefaults.buttonColors(containerColor = BullishEmerald, contentColor = ObsidianBg),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("generate_ai_setup_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("AI Setup", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenPaperTrade,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Paper Trade")
                        }
                    }
                }

                // Streaming AI Market Explanation Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, AiCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("AI Market Structure Explanation", style = MaterialTheme.typography.titleSmall, color = AiCyan)
                                Text(
                                    text = "Analyze",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BullishEmerald,
                                    modifier = Modifier
                                        .clickable(onClick = onExplainMarket)
                                        .padding(8.dp)
                                )
                            }
                            when (explanationState) {
                                ExplanationUiState.Idle -> Text("Tap 'Analyze' for a Gemini breakdown separating verified technical facts from educational interpretation.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                ExplanationUiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), color = AiCyan, strokeWidth = 2.dp)
                                is ExplanationUiState.Ready -> Text(explanationState.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                is ExplanationUiState.Error -> Text(explanationState.message, style = MaterialTheme.typography.bodySmall, color = BearishCrimson)
                            }
                        }
                    }
                }

                // Full 13-Indicator & Quant Regime Breakdown
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Deterministic Technicals & Regime", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusPill(
                                    text = tech.trend.name,
                                    tint = when (tech.trend) {
                                        TrendDirection.BULLISH -> BullishEmerald
                                        TrendDirection.BEARISH -> BearishCrimson
                                        TrendDirection.SIDEWAYS -> CautionAmber
                                    }
                                )
                            }
                            Text("${tech.trendStrengthLabel} • ${tech.regimeLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("RSI (14)", tech.rsi14?.let { String.format("%.1f", it) } ?: "N/A", modifier = Modifier.weight(1f))
                                MetricTile("StochRSI %K", tech.stochRsiK?.let { String.format("%.1f", it) } ?: "N/A", modifier = Modifier.weight(1f))
                                MetricTile("ADX (14)", tech.adx14?.let { String.format("%.1f", it) } ?: "N/A", modifier = Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("EMA 20", tech.ema20?.let { Formatters.formatPrice(it) } ?: "N/A", AiCyan, modifier = Modifier.weight(1f))
                                MetricTile("EMA 50", tech.ema50?.let { Formatters.formatPrice(it) } ?: "N/A", CautionAmber, modifier = Modifier.weight(1f))
                                MetricTile("VWAP", tech.vwap?.let { Formatters.formatPrice(it) } ?: "N/A", modifier = Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("ATR (14)", tech.atr14?.let { Formatters.formatPrice(it) } ?: "N/A", modifier = Modifier.weight(1f))
                                MetricTile("Ann. Vol", "${String.format("%.1f", tech.annualizedVolatilityPct)}%", modifier = Modifier.weight(1f))
                                MetricTile("Max DD", "${String.format("%.1f", tech.maxDrawdownPct)}%", BearishCrimson, modifier = Modifier.weight(1f))
                            }

                            Surface(color = SlateContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Patterns & Key Levels", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text("Candles: ${tech.candlestickPatterns.joinToString()}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("Structure: ${tech.chartPatterns.joinToString()}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("Supports: ${tech.supportLevels.joinToString { "₹${Formatters.formatPrice(it)}" }.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall, color = BullishEmerald)
                                    Text("Resistances: ${tech.resistanceLevels.joinToString { "₹${Formatters.formatPrice(it)}" }.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall, color = BearishCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
