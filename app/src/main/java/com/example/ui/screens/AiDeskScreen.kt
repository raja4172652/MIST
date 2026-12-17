package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.data.model.ChatMessage
import com.example.data.model.MarketDataState
import com.example.data.model.NseBseInstrument
import com.example.data.model.ScannerPreset
import com.example.data.model.Timeframe
import com.example.data.model.TrendDirection
import com.example.ui.components.ApiKeyRequiredCard
import com.example.ui.components.MetricTile
import com.example.ui.components.RiskDisclosureFooter
import com.example.ui.components.StatusPill
import com.example.ui.theme.AiCyan
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ScannerUiState
import com.example.ui.viewmodel.SetupUiState

@Composable
fun AiDeskScreen(
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    selectedInstrument: NseBseInstrument,
    timeframe: Timeframe,
    marketState: MarketDataState,
    setupState: SetupUiState,
    scannerPreset: ScannerPreset,
    scannerState: ScannerUiState,
    chatMessages: List<ChatMessage>,
    pendingBitmap: android.graphics.Bitmap?,
    isChatSending: Boolean,
    chatError: String?,
    onGenerateSetup: () -> Unit,
    onRunScanner: (ScannerPreset) -> Unit,
    onSelectScannedInstrument: (NseBseInstrument) -> Unit,
    onAttachImageUri: (Uri) -> Unit,
    onClearPendingImage: () -> Unit,
    onSendChat: (String) -> Unit,
    onRetryMarket: () -> Unit
) {
    val tabs = listOf("AI Signals", "Scanner", "AI Chatbot")
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onAttachImageUri(uri)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = subTab == idx,
                    onClick = { onSelectSubTab(idx) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size)
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        when (subTab) {
            0 -> AiSignalTab(
                selectedInstrument = selectedInstrument,
                timeframe = timeframe,
                marketState = marketState,
                setupState = setupState,
                onGenerateSetup = onGenerateSetup,
                onRetryMarket = onRetryMarket
            )
            1 -> SmartScannerTab(
                selectedPreset = scannerPreset,
                scannerState = scannerState,
                onRunScanner = onRunScanner,
                onSelectInstrument = onSelectScannedInstrument,
                onRetryMarket = onRetryMarket
            )
            else -> AiChatbotTab(
                messages = chatMessages,
                pendingBitmap = pendingBitmap,
                isSending = isChatSending,
                errorMessage = chatError,
                onPickChartImage = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onClearPendingImage = onClearPendingImage,
                onSend = onSendChat
            )
        }
    }
}

@Composable
private fun AiSignalTab(
    selectedInstrument: NseBseInstrument,
    timeframe: Timeframe,
    marketState: MarketDataState,
    setupState: SetupUiState,
    onGenerateSetup: () -> Unit,
    onRetryMarket: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI Research Setup Engine", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Target: ${selectedInstrument.symbol} (${selectedInstrument.exchange.name}) • ${timeframe.label}. Evaluates verified live OHLCV + 13 deterministic indicators before invoking Gemini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onGenerateSetup,
                        colors = ButtonDefaults.buttonColors(containerColor = BullishEmerald, contentColor = ObsidianBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_desk_generate_setup_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Analyze & Generate Research Setup", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (marketState is MarketDataState.MissingApiKey) {
            item {
                ApiKeyRequiredCard(
                    title = "Signal Engine Locked — Live Key Needed",
                    reason = marketState.reason,
                    missingKeys = marketState.missingKeys,
                    onRetry = onRetryMarket
                )
            }
        }

        item {
            when (setupState) {
                SetupUiState.Idle -> {
                    Surface(color = SlateContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Tap Analyze above to inspect Entry Zone, Invalidation, Stop-Loss, Targets, Risk/Reward, Factors For & Against, and Confidence Calibration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                SetupUiState.Loading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = AiCyan, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.size(10.dp))
                        Text("Calibrating Gemini research setup...", color = TextSecondary)
                    }
                }
                is SetupUiState.BlockedMissingData -> {
                    Surface(
                        color = CautionAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CautionAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(setupState.reason, style = MaterialTheme.typography.bodySmall, color = CautionAmber, modifier = Modifier.padding(14.dp))
                    }
                }
                is SetupUiState.Error -> {
                    Surface(
                        color = BearishCrimson.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BearishCrimson),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(setupState.message, style = MaterialTheme.typography.bodySmall, color = BearishCrimson, modifier = Modifier.padding(14.dp))
                    }
                }
                is SetupUiState.Ready -> {
                    val s = setupState.setup
                    val dirColor = when {
                        "BULLISH" in s.direction -> BullishEmerald
                        "BEARISH" in s.direction -> BearishCrimson
                        else -> CautionAmber
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, dirColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${s.instrument} (${s.exchange}) • ${s.timeframe}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                StatusPill(text = s.direction.replace("_", " "), tint = dirColor)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("Entry Zone", s.entryZone, BullishEmerald, modifier = Modifier.weight(1f))
                                MetricTile("Invalidation", s.invalidationLevel, BearishCrimson, modifier = Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("R:R Ratio", s.riskToRewardRatio, AiCyan, modifier = Modifier.weight(1f))
                                MetricTile("Confidence", "${s.confidenceScore}/100", CautionAmber, modifier = Modifier.weight(1f))
                            }
                            Text("Stop-Loss Scenario: ${s.stopLossScenario}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            Text("Target Scenarios: ${s.targetScenarios.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall, color = BullishEmerald)
                            Text("Supporting Indicators: ${s.supportingIndicators.joinToString()}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("Reasons Supporting Setup:", style = MaterialTheme.typography.labelLarge, color = BullishEmerald)
                            s.reasonsFor.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary) }
                            Text("Factors Against Setup (Risks):", style = MaterialTheme.typography.labelLarge, color = BearishCrimson)
                            s.reasonsAgainst.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary) }
                            Text("Calibration: ${s.calibrationMethodology}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            Text("Data Timestamp: ${s.dataTimestamp}", style = MaterialTheme.typography.labelSmall, color = AiCyan)
                            Text(s.summaryDisclaimer, style = MaterialTheme.typography.labelSmall, color = CautionAmber)
                        }
                    }
                }
            }
        }
        item { RiskDisclosureFooter() }
    }
}

@Composable
private fun SmartScannerTab(
    selectedPreset: ScannerPreset,
    scannerState: ScannerUiState,
    onRunScanner: (ScannerPreset) -> Unit,
    onSelectInstrument: (NseBseInstrument) -> Unit,
    onRetryMarket: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("NSE/BSE Smart Market Scanner", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScannerPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = preset == selectedPreset,
                        onClick = { onRunScanner(preset) },
                        label = { Text(preset.label) },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onRunScanner(selectedPreset) },
                colors = ButtonDefaults.buttonColors(containerColor = AiCyan, contentColor = ObsidianBg),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_scanner_button")
            ) {
                Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Scan ${selectedPreset.label}", fontWeight = FontWeight.Bold)
            }
        }

        when (scannerState) {
            is ScannerUiState.MissingApiKey -> item {
                ApiKeyRequiredCard(
                    title = "Scanner Requires Live API Key",
                    reason = scannerState.reason,
                    onRetry = { onRunScanner(selectedPreset) }
                )
            }
            ScannerUiState.Idle -> item {
                Text(selectedPreset.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            ScannerUiState.Scanning -> item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = BullishEmerald, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(10.dp))
                    Text("Scanning live NSE/BSE feeds...", color = TextSecondary)
                }
            }
            is ScannerUiState.Error -> item {
                Text(scannerState.message, color = BearishCrimson, style = MaterialTheme.typography.bodySmall)
            }
            is ScannerUiState.Results -> {
                if (scannerState.hits.isEmpty()) {
                    item {
                        Text("No NSE/BSE leaders matched '${scannerState.preset.label}' in the current live snapshot.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                } else {
                    items(scannerState.hits) { hit ->
                        val tint = when (hit.signalBias) {
                            TrendDirection.BULLISH -> BullishEmerald
                            TrendDirection.BEARISH -> BearishCrimson
                            TrendDirection.SIDEWAYS -> CautionAmber
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectInstrument(hit.instrument) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${hit.quote.symbol} (${hit.quote.exchange.name})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(hit.matchedCriteria, style = MaterialTheme.typography.bodySmall, color = AiCyan)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Formatters.formatInr(hit.quote.price), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    StatusPill(Formatters.formatPercent(hit.quote.changePercent), tint)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiChatbotTab(
    messages: List<ChatMessage>,
    pendingBitmap: android.graphics.Bitmap?,
    isSending: Boolean,
    errorMessage: String?,
    onPickChartImage: () -> Unit,
    onClearPendingImage: () -> Unit,
    onSend: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Explain RSI vs MACD for beginners",
        "Analyze current stock setup & risks",
        "How do I place a safe stop-loss?",
        "Compare intraday vs swing trading"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPrompts.forEach { qp ->
                        FilterChip(
                            selected = false,
                            onClick = { onSend(qp) },
                            label = { Text(qp, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val bg = if (msg.isFromUser) IndigoPrimary.copy(alpha = 0.28f) else CharcoalSurface
                val border = if (msg.isFromUser) IndigoPrimary.copy(alpha = 0.6f) else HairlineBorder
                Surface(
                    color = bg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (msg.isFromUser) "You" else "ArthaAI Assistant",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.isFromUser) AiCyan else BullishEmerald
                        )
                        msg.attachedImage?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Uploaded Chart Screenshot",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Text(
                            text = if (msg.text.isBlank() && msg.isStreaming) "Thinking..." else msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = BearishCrimson,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (pendingBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    bitmap = pendingBitmap.asImageBitmap(),
                    contentDescription = "Pending Chart Screenshot",
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                )
                Text("Chart screenshot attached", style = MaterialTheme.typography.bodySmall, color = AiCyan, modifier = Modifier.weight(1f))
                IconButton(onClick = onClearPendingImage) {
                    Icon(Icons.Default.Close, contentDescription = "Remove chart image", tint = TextSecondary)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onPickChartImage,
                modifier = Modifier.testTag("attach_chart_image_button")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Upload Chart Screenshot", tint = AiCyan)
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask trading question or analyze chart...") },
                maxLines = 3,
                modifier = Modifier.weight(1f).testTag("ai_chat_input")
            )
            IconButton(
                onClick = {
                    val toSend = input
                    input = ""
                    onSend(toSend)
                },
                enabled = !isSending && (input.isNotBlank() || pendingBitmap != null),
                modifier = Modifier.testTag("send_chat_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = BullishEmerald)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Message", tint = BullishEmerald)
                }
            }
        }
    }
}
