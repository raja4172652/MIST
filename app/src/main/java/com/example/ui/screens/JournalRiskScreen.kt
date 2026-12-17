package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.Formatters
import com.example.data.model.AlertConditionType
import com.example.data.model.AlertRule
import com.example.data.model.ExchangeCode
import com.example.data.model.JournalEntry
import com.example.data.model.NseBseInstrument
import com.example.data.model.UserProfile
import com.example.domain.engine.RiskEngine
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
import com.example.ui.viewmodel.DataStreamState

@Composable
fun JournalRiskScreen(
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    selectedInstrument: NseBseInstrument,
    userProfileState: DataStreamState<UserProfile?>,
    journalState: DataStreamState<List<JournalEntry>>,
    journalAiAudit: String?,
    isAuditingJournal: Boolean,
    alertsState: DataStreamState<List<AlertRule>>,
    onAddJournalEntry: (
        symbol: String,
        exchange: ExchangeCode,
        direction: String,
        strategy: String,
        entryPrice: Double,
        exitPrice: Double,
        stopLoss: Double,
        quantity: Long,
        emotionTag: String,
        notes: String,
        mistakeTag: String
    ) -> Unit,
    onDeleteJournalEntry: (String) -> Unit,
    onRunJournalAudit: (List<JournalEntry>) -> Unit,
    onCreateAlert: (String, ExchangeCode, AlertConditionType, Double, String) -> Unit,
    onToggleAlert: (String, Boolean) -> Unit,
    onDeleteAlert: (String) -> Unit
) {
    val tabs = listOf("Journal", "Risk Suite", "Alerts")
    val entries = (journalState as? DataStreamState.Success)?.data.orEmpty()
    val alerts = (alertsState as? DataStreamState.Success)?.data.orEmpty()
    val profile = (userProfileState as? DataStreamState.Success)?.data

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
            0 -> TradingJournalTab(
                defaultSymbol = selectedInstrument.symbol,
                defaultExchange = selectedInstrument.exchange,
                entries = entries,
                journalAiAudit = journalAiAudit,
                isAuditing = isAuditingJournal,
                onAddJournalEntry = onAddJournalEntry,
                onDeleteJournalEntry = onDeleteJournalEntry,
                onRunJournalAudit = onRunJournalAudit
            )
            1 -> RiskSuiteTab(profile = profile)
            else -> AlertsTab(
                defaultSymbol = selectedInstrument.symbol,
                defaultExchange = selectedInstrument.exchange,
                alerts = alerts,
                onCreateAlert = onCreateAlert,
                onToggleAlert = onToggleAlert,
                onDeleteAlert = onDeleteAlert
            )
        }
    }
}

@Composable
private fun TradingJournalTab(
    defaultSymbol: String,
    defaultExchange: ExchangeCode,
    entries: List<JournalEntry>,
    journalAiAudit: String?,
    isAuditing: Boolean,
    onAddJournalEntry: (String, ExchangeCode, String, String, Double, Double, Double, Long, String, String, String) -> Unit,
    onDeleteJournalEntry: (String) -> Unit,
    onRunJournalAudit: (List<JournalEntry>) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var symbol by remember(defaultSymbol) { mutableStateOf(defaultSymbol) }
    var exchange by remember(defaultExchange) { mutableStateOf(defaultExchange) }
    var direction by remember { mutableStateOf("LONG") }
    var strategy by remember { mutableStateOf("EMA Pullback") }
    var entryPriceText by remember { mutableStateOf("") }
    var exitPriceText by remember { mutableStateOf("") }
    var stopLossText by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("10") }
    var emotion by remember { mutableStateOf("DISCIPLINED") }
    var mistakeTag by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val closed = entries.filter { it.status == "CLOSED" }
    val wins = closed.count { it.pnlInr > 0.0 }
    val winRate = if (closed.isNotEmpty()) (wins.toDouble() / closed.size) * 100.0 else 0.0
    val netPnl = closed.sumOf { it.pnlInr }
    val avgRr = if (closed.isNotEmpty()) closed.map { it.riskRewardRatio }.average() else 0.0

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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Trading Journal & Analytics", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("Win Rate", "${String.format("%.0f", winRate)}%", BullishEmerald, "$wins/${closed.size} closed", Modifier.weight(1f))
                        MetricTile("Net P&L", Formatters.formatInrCompact(netPnl), if (netPnl >= 0) BullishEmerald else BearishCrimson, modifier = Modifier.weight(1f))
                        MetricTile("Avg R:R", "${String.format("%.2f", avgRr)}:1", AiCyan, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showForm = !showForm },
                            colors = ButtonDefaults.buttonColors(containerColor = BullishEmerald, contentColor = ObsidianBg),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("toggle_journal_form_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (showForm) "Hide Form" else "Log Trade")
                        }
                        OutlinedButton(
                            onClick = { onRunJournalAudit(entries) },
                            enabled = !isAuditing,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("run_journal_audit_button")
                        ) {
                            if (isAuditing) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = AiCyan)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("AI Mistake Audit")
                            }
                        }
                    }
                }
            }
        }

        if (showForm) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateContainer),
                    border = BorderStroke(1.dp, AiCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("New Trade Journal Record", style = MaterialTheme.typography.titleSmall, color = AiCyan)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = symbol,
                                onValueChange = { symbol = it.uppercase() },
                                label = { Text("Symbol") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = strategy,
                                onValueChange = { strategy = it },
                                label = { Text("Strategy") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("LONG", "SHORT").forEach { dir ->
                                FilterChip(
                                    selected = direction == dir,
                                    onClick = { direction = dir },
                                    label = { Text(dir) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                )
                            }
                            ExchangeCode.entries.forEach { ex ->
                                FilterChip(
                                    selected = exchange == ex,
                                    onClick = { exchange = ex },
                                    label = { Text(ex.name) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = entryPriceText,
                                onValueChange = { entryPriceText = it },
                                label = { Text("Entry ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = exitPriceText,
                                onValueChange = { exitPriceText = it },
                                label = { Text("Exit ₹ (0=Open)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = stopLossText,
                                onValueChange = { stopLossText = it },
                                label = { Text("Stop-Loss ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = qtyText,
                                onValueChange = { qtyText = it.filter { c -> c.isDigit() } },
                                label = { Text("Qty") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("DISCIPLINED", "CALM", "FOMO", "ANXIOUS", "REVENGE").forEach { tag ->
                                FilterChip(
                                    selected = emotion == tag,
                                    onClick = { emotion = tag },
                                    label = { Text(tag) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = mistakeTag,
                            onValueChange = { mistakeTag = it },
                            label = { Text("Mistake Tag (optional, e.g., Moved SL / Overleveraged)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Execution Notes & Lessons") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (formError != null) {
                            Text(formError!!, color = BearishCrimson, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                val entry = entryPriceText.toDoubleOrNull() ?: 0.0
                                val exit = exitPriceText.toDoubleOrNull() ?: 0.0
                                val sl = stopLossText.toDoubleOrNull() ?: 0.0
                                val qty = qtyText.toLongOrNull() ?: 0L
                                if (symbol.isBlank() || strategy.isBlank() || entry <= 0.0 || qty <= 0L) {
                                    formError = "Enter symbol, strategy, positive entry price, and quantity."
                                    return@Button
                                }
                                formError = null
                                onAddJournalEntry(symbol, exchange, direction, strategy, entry, exit, sl, qty, emotion, notes, mistakeTag)
                                showForm = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary, contentColor = TextPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_journal_entry_button")
                        ) {
                            Text("Save Entry to Cloud Journal")
                        }
                    }
                }
            }
        }

        if (journalAiAudit != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, AiCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AI Behavioral & Performance Audit", style = MaterialTheme.typography.titleSmall, color = AiCyan)
                        Text(journalAiAudit, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Text("No trades logged yet. Record your setups, emotions, and outcomes to detect repeated patterns.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                val pnlColor = if (entry.pnlInr >= 0.0) BullishEmerald else BearishCrimson
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${entry.symbol} (${entry.exchange}) • ${entry.direction}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${entry.strategy} • ${entry.emotionTag}", style = MaterialTheme.typography.labelSmall, color = AiCyan)
                            }
                            if (entry.status == "CLOSED") {
                                Text(Formatters.formatInr(entry.pnlInr, includeSign = true), style = MaterialTheme.typography.titleSmall, color = pnlColor)
                            } else {
                                StatusPill("OPEN", CautionAmber)
                            }
                            IconButton(onClick = { onDeleteJournalEntry(entry.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete journal entry", tint = TextMuted)
                            }
                        }
                        Text(
                            text = "Entry: ${Formatters.formatInr(entry.entryPrice)} | Exit: ${if (entry.exitPrice > 0) Formatters.formatInr(entry.exitPrice) else "Open"} | Qty: ${entry.quantity} | R:R ${String.format("%.2f", entry.riskRewardRatio)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (entry.mistakeTag.isNotBlank()) {
                            Text("Mistake: ${entry.mistakeTag}", style = MaterialTheme.typography.labelSmall, color = BearishCrimson)
                        }
                        if (entry.notes.isNotBlank()) {
                            Text(entry.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskSuiteTab(profile: UserProfile?) {
    var capitalText by remember(profile?.defaultCapitalInr) {
        mutableStateOf((profile?.defaultCapitalInr ?: 1_000_000.0).toLong().toString())
    }
    var riskPctText by remember { mutableStateOf("1.0") }
    var entryText by remember { mutableStateOf("1500") }
    var stopLossText by remember { mutableStateOf("1455") }
    var targetText by remember { mutableStateOf("1610") }
    var maxDailyLossText by remember(profile?.maxDailyLossPct) {
        mutableStateOf((profile?.maxDailyLossPct ?: 2.0).toString())
    }

    val result = RiskEngine.calculate(
        capitalInr = capitalText.toDoubleOrNull() ?: 0.0,
        riskPerTradePct = riskPctText.toDoubleOrNull() ?: 0.0,
        entryPrice = entryText.toDoubleOrNull() ?: 0.0,
        stopLossPrice = stopLossText.toDoubleOrNull() ?: 0.0,
        targetPrice = targetText.toDoubleOrNull() ?: 0.0,
        maxDailyLossPct = maxDailyLossText.toDoubleOrNull() ?: 2.0
    )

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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Position Size & Risk-Reward Calculator", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = capitalText,
                            onValueChange = { capitalText = it },
                            label = { Text("Capital ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("risk_capital_input")
                        )
                        OutlinedTextField(
                            value = riskPctText,
                            onValueChange = { riskPctText = it },
                            label = { Text("Risk/Trade %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("risk_pct_input")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = entryText,
                            onValueChange = { entryText = it },
                            label = { Text("Entry ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = stopLossText,
                            onValueChange = { stopLossText = it },
                            label = { Text("Stop-Loss ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { targetText = it },
                            label = { Text("Target ₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxDailyLossText,
                            onValueChange = { maxDailyLossText = it },
                            label = { Text("Max Daily Loss %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateContainer),
                border = BorderStroke(1.dp, AiCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Calculated Sizing & Guardrails", style = MaterialTheme.typography.titleMedium, color = AiCyan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("Recommended Qty", "${result.recommendedQty} sh", BullishEmerald, modifier = Modifier.weight(1f))
                        MetricTile("Max Loss ₹", Formatters.formatInr(result.riskAmountInr), BearishCrimson, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("Position Value", Formatters.formatInrCompact(result.positionValueInr), TextPrimary, "${String.format("%.1f", result.capitalAllocationPct)}% alloc", Modifier.weight(1f))
                        MetricTile("Risk : Reward", "${String.format("%.2f", result.riskRewardRatio)} : 1", if (result.riskRewardRatio >= 1.5) BullishEmerald else CautionAmber, "SL ${String.format("%.2f", result.stopLossPct)}%", Modifier.weight(1f))
                    }

                    result.warnings.forEach { warn ->
                        Surface(
                            color = CautionAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = CautionAmber, modifier = Modifier.size(18.dp))
                                Text(warn, style = MaterialTheme.typography.bodySmall, color = CautionAmber)
                            }
                        }
                    }
                }
            }
        }

        item { RiskDisclosureFooter() }
    }
}

@Composable
private fun AlertsTab(
    defaultSymbol: String,
    defaultExchange: ExchangeCode,
    alerts: List<AlertRule>,
    onCreateAlert: (String, ExchangeCode, AlertConditionType, Double, String) -> Unit,
    onToggleAlert: (String, Boolean) -> Unit,
    onDeleteAlert: (String) -> Unit
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotificationPermission = granted
    }

    var symbol by remember(defaultSymbol) { mutableStateOf(defaultSymbol) }
    var exchange by remember(defaultExchange) { mutableStateOf(defaultExchange) }
    var condition by remember { mutableStateOf(AlertConditionType.PRICE_ABOVE) }
    var thresholdText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enable Alert Notifications", style = MaterialTheme.typography.titleSmall, color = CautionAmber)
                        Text("Grant Android notification permission to receive price & technical threshold alerts.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        OutlinedButton(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Allow Notifications")
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create Technical or Price Alert", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = symbol,
                            onValueChange = { symbol = it.uppercase() },
                            label = { Text("Symbol") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = thresholdText,
                            onValueChange = { thresholdText = it },
                            label = { Text("Threshold (₹ / RSI)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AlertConditionType.entries.forEach { cond ->
                            FilterChip(
                                selected = condition == cond,
                                onClick = { condition = cond },
                                label = { Text(cond.label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Alert Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val t = thresholdText.toDoubleOrNull() ?: 0.0
                            onCreateAlert(symbol, exchange, condition, t, note)
                            thresholdText = ""
                            note = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AiCyan, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_alert_button")
                    ) {
                        Text("Save Cloud Alert Rule", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(alerts, key = { it.id }) { alert ->
            Surface(
                color = SlateContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${alert.symbol} (${alert.exchange})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("${alert.conditionType.replace("_", " ")} • ${Formatters.formatPrice(alert.threshold)}", style = MaterialTheme.typography.bodySmall, color = AiCyan)
                        if (alert.note.isNotBlank()) {
                            Text(alert.note, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Switch(
                        checked = alert.active,
                        onCheckedChange = { onToggleAlert(alert.id, it) }
                    )
                    IconButton(onClick = { onDeleteAlert(alert.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete alert", tint = TextMuted)
                    }
                }
            }
        }
    }
}
