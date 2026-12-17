package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.data.education.EducationCatalog
import com.example.data.model.ExchangeCode
import com.example.data.model.IndianMarketCatalog
import com.example.data.model.MarketDataState
import com.example.data.model.NseBseInstrument
import com.example.data.model.PaperAccount
import com.example.data.model.PaperOrder
import com.example.data.model.PaperPosition
import com.example.data.model.SimulatedBrokerProfile
import com.example.data.model.safeEnumValueOf
import com.example.ui.components.MetricTile
import com.example.ui.components.RiskDisclosureFooter
import com.example.ui.components.SimulatedBadge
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
fun PortfolioPaperScreen(
    subTab: Int,
    onSelectSubTab: (Int) -> Unit,
    selectedInstrument: NseBseInstrument,
    marketState: MarketDataState,
    paperAccountState: DataStreamState<PaperAccount?>,
    positionsState: DataStreamState<List<PaperPosition>>,
    ordersState: DataStreamState<List<PaperOrder>>,
    brokerProfiles: List<SimulatedBrokerProfile>,
    onPlaceSimulatedOrder: (
        symbol: String,
        exchange: ExchangeCode,
        side: String,
        orderType: String,
        quantity: Long,
        fillPrice: Double,
        stopLoss: Double,
        targetPrice: Double
    ) -> Unit,
    onResetPaperAccount: () -> Unit,
    onToggleBrokerConnection: (String) -> Unit,
    onImportSimulatedBroker: () -> Unit,
    onSelectInstrumentForMarket: (NseBseInstrument) -> Unit
) {
    val tabs = listOf("Paper Trade", "Exposure", "Broker Sim")
    val account = (paperAccountState as? DataStreamState.Success)?.data
    val positions = (positionsState as? DataStreamState.Success)?.data.orEmpty()
    val orders = (ordersState as? DataStreamState.Success)?.data.orEmpty()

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
            0 -> PaperTradingTab(
                selectedInstrument = selectedInstrument,
                marketState = marketState,
                account = account,
                positions = positions,
                orders = orders,
                onPlaceSimulatedOrder = onPlaceSimulatedOrder,
                onResetPaperAccount = onResetPaperAccount,
                onSelectInstrumentForMarket = onSelectInstrumentForMarket
            )
            1 -> PortfolioExposureTab(
                account = account,
                positions = positions,
                marketState = marketState
            )
            else -> SimulatedBrokerTab(
                brokerProfiles = brokerProfiles,
                onToggleBrokerConnection = onToggleBrokerConnection,
                onImportSimulatedBroker = onImportSimulatedBroker
            )
        }
    }
}

@Composable
private fun PaperTradingTab(
    selectedInstrument: NseBseInstrument,
    marketState: MarketDataState,
    account: PaperAccount?,
    positions: List<PaperPosition>,
    orders: List<PaperOrder>,
    onPlaceSimulatedOrder: (String, ExchangeCode, String, String, Long, Double, Double, Double) -> Unit,
    onResetPaperAccount: () -> Unit,
    onSelectInstrumentForMarket: (NseBseInstrument) -> Unit
) {
    var side by remember { mutableStateOf("BUY") }
    var orderType by remember { mutableStateOf("MARKET") }
    var qtyText by remember { mutableStateOf("10") }
    var limitPriceText by remember { mutableStateOf("") }
    var stopLossText by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val verifiedQuote = (marketState as? MarketDataState.VerifiedLive)?.quote
        ?.takeIf { it.symbol == selectedInstrument.symbol && it.exchange == selectedInstrument.exchange }

    val cash = account?.cashBalanceInr ?: 1_000_000.0
    val realized = account?.realizedPnlInr ?: 0.0
    val total = account?.totalTrades ?: 0L
    val wins = account?.winningTrades ?: 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Account Summary Header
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = BullishEmerald)
                            Text("Virtual Paper Account", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        SimulatedBadge()
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("Virtual Cash", Formatters.formatInrCompact(cash), TextPrimary, modifier = Modifier.weight(1f))
                        MetricTile(
                            "Realized P&L",
                            Formatters.formatInr(realized, includeSign = true),
                            if (realized >= 0) BullishEmerald else BearishCrimson,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile("Orders", "$total ($wins W)", AiCyan, modifier = Modifier.weight(1f))
                    }
                    OutlinedButton(
                        onClick = onResetPaperAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_paper_account_button")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Reset Virtual Balance (₹10,00,000)")
                    }
                }
            }
        }

        // Simulated Order Ticket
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
                        Text(
                            text = "Order Ticket • ${selectedInstrument.symbol} (${selectedInstrument.exchange.name})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        SimulatedBadge()
                    }

                    // Instrument quick-switch chips
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IndianMarketCatalog.defaultWatchlist.forEach { inst ->
                            FilterChip(
                                selected = inst.key == selectedInstrument.key,
                                onClick = { onSelectInstrumentForMarket(inst) },
                                label = { Text(inst.symbol) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    if (verifiedQuote != null) {
                        Text(
                            text = "Verified Live Price: ${Formatters.formatInr(verifiedQuote.price)} (${verifiedQuote.providerName})",
                            style = MaterialTheme.typography.bodySmall,
                            color = BullishEmerald
                        )
                    } else {
                        Surface(
                            color = CautionAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Live market feed unverified for ${selectedInstrument.symbol}. MARKET orders are locked to prevent fabricated fills—configure live API keys or switch to LIMIT and enter a manual simulation price.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CautionAmber,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("BUY", "SELL").forEach { option ->
                            val isBuy = option == "BUY"
                            FilterChip(
                                selected = side == option,
                                onClick = { side = option },
                                label = { Text(option, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            )
                        }
                        listOf("MARKET", "LIMIT").forEach { typeOption ->
                            FilterChip(
                                selected = orderType == typeOption,
                                onClick = { orderType = typeOption },
                                label = { Text(typeOption) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("paper_qty_input")
                        )
                        if (orderType == "LIMIT") {
                            OutlinedTextField(
                                value = limitPriceText,
                                onValueChange = { limitPriceText = it },
                                label = { Text("Sim Limit ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("paper_limit_price_input")
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = stopLossText,
                            onValueChange = { stopLossText = it },
                            label = { Text("Stop-Loss ₹ (opt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { targetText = it },
                            label = { Text("Target ₹ (opt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (validationError != null) {
                        Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = BearishCrimson)
                    }

                    Button(
                        onClick = {
                            val qty = qtyText.toLongOrNull() ?: 0L
                            val fillPrice = if (orderType == "MARKET") {
                                verifiedQuote?.price ?: 0.0
                            } else {
                                limitPriceText.toDoubleOrNull() ?: 0.0
                            }
                            if (qty <= 0L) {
                                validationError = "Enter a valid quantity > 0."
                                return@Button
                            }
                            if (orderType == "MARKET" && verifiedQuote == null) {
                                validationError = "MARKET execution requires a verified live quote. Use LIMIT or configure API key."
                                return@Button
                            }
                            if (fillPrice <= 0.0) {
                                validationError = "Enter a positive simulated price."
                                return@Button
                            }
                            validationError = null
                            onPlaceSimulatedOrder(
                                selectedInstrument.symbol,
                                selectedInstrument.exchange,
                                side,
                                orderType,
                                qty,
                                fillPrice,
                                stopLossText.toDoubleOrNull() ?: 0.0,
                                targetText.toDoubleOrNull() ?: 0.0
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (side == "BUY") BullishEmerald else BearishCrimson,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_paper_order_button")
                    ) {
                        Text("Submit Simulated $side Order", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Open Simulated Positions
        item {
            Text("Open Simulated Positions (${positions.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }

        if (positions.isEmpty()) {
            item {
                Surface(color = SlateContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No open simulated positions. Place a virtual BUY order above to start testing entries and stop-loss discipline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(positions, key = { it.id }) { pos ->
                val matchingLive = verifiedQuote?.takeIf { it.symbol == pos.symbol && it.exchange.name == pos.exchange }
                val unrealized = matchingLive?.let { (it.price - pos.avgEntryPrice) * pos.quantity }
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
                            Text("${pos.symbol} (${pos.exchange}) • ${pos.quantity} Qty", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            SimulatedBadge()
                        }
                        Text(
                            text = "Avg Entry: ${Formatters.formatInr(pos.avgEntryPrice)} | SL: ${if (pos.stopLoss > 0) Formatters.formatInr(pos.stopLoss) else "None"} | Target: ${if (pos.targetPrice > 0) Formatters.formatInr(pos.targetPrice) else "None"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        if (unrealized != null) {
                            Text(
                                text = "Live Unrealized P&L: ${Formatters.formatInr(unrealized, includeSign = true)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (unrealized >= 0) BullishEmerald else BearishCrimson
                            )
                        } else {
                            Text(
                                text = "Open ${pos.symbol} in Markets with live API key to mark-to-market unrealized P&L.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        if (matchingLive != null) {
                            OutlinedButton(
                                onClick = {
                                    onPlaceSimulatedOrder(
                                        pos.symbol,
                                        safeEnumValueOf(pos.exchange, ExchangeCode.NSE),
                                        "SELL",
                                        "MARKET",
                                        pos.quantity,
                                        matchingLive.price,
                                        0.0,
                                        0.0
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Close Position @ Live ₹${Formatters.formatPrice(matchingLive.price)}")
                            }
                        }
                    }
                }
            }
        }

        // Order Execution History
        item {
            Text("Simulated Order History (${orders.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        items(orders.take(15), key = { it.id }) { ord ->
            Surface(
                color = SlateContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${ord.side} ${ord.quantity} ${ord.symbol} (${ord.exchange})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("${ord.orderType} @ ${Formatters.formatInr(ord.fillPrice)} • ${ord.status}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (ord.side == "SELL") {
                        Text(
                            Formatters.formatInr(ord.realizedPnl, includeSign = true),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (ord.realizedPnl >= 0) BullishEmerald else BearishCrimson
                        )
                    }
                }
            }
        }

        item { RiskDisclosureFooter() }
    }
}

@Composable
private fun PortfolioExposureTab(
    account: PaperAccount?,
    positions: List<PaperPosition>,
    marketState: MarketDataState
) {
    val cash = account?.cashBalanceInr ?: 1_000_000.0
    val investedCost = positions.sumOf { it.quantity * it.avgEntryPrice }
    val totalBase = (cash + investedCost).coerceAtLeast(1.0)
    val deploymentPct = (investedCost / totalBase) * 100.0
    val verifiedQuote = (marketState as? MarketDataState.VerifiedLive)?.quote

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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Portfolio Exposure Analysis", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        SimulatedBadge()
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("Deployed Capital", Formatters.formatInrCompact(investedCost), AiCyan, modifier = Modifier.weight(1f))
                        MetricTile("Cash Reserve", Formatters.formatInrCompact(cash), BullishEmerald, modifier = Modifier.weight(1f))
                        MetricTile("Deployment", "${String.format("%.1f", deploymentPct)}%", CautionAmber, modifier = Modifier.weight(1f))
                    }
                    if (deploymentPct > 70.0) {
                        Text(
                            "Warning: Over 70% of virtual capital is deployed simultaneously. Maintain cash buffers against correlated NSE drawdowns.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CautionAmber
                        )
                    }
                }
            }
        }

        if (positions.isEmpty()) {
            item {
                Text("No active holdings to analyze exposure.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        } else {
            items(positions, key = { it.id }) { pos ->
                val notional = pos.quantity * pos.avgEntryPrice
                val weight = (notional / totalBase).toFloat().coerceIn(0f, 1f)
                val live = verifiedQuote?.takeIf { it.symbol == pos.symbol && it.exchange.name == pos.exchange }
                val stopRiskInr = if (pos.stopLoss > 0.0) (pos.avgEntryPrice - pos.stopLoss).coerceAtLeast(0.0) * pos.quantity else null
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateContainer),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${pos.symbol} (${pos.exchange})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${String.format("%.1f", weight * 100f)}% of Equity", style = MaterialTheme.typography.labelLarge, color = AiCyan)
                        }
                        LinearProgressIndicator(
                            progress = { weight },
                            color = if (weight > 0.35f) CautionAmber else BullishEmerald,
                            trackColor = ObsidianBg,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                        Text(
                            text = "Cost Basis: ${Formatters.formatInr(notional)} • Defined SL Risk: ${stopRiskInr?.let { Formatters.formatInr(it) } ?: "No Stop-Loss Set!"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (stopRiskInr == null) BearishCrimson else TextSecondary
                        )
                        if (live != null) {
                            val mtm = (live.price - pos.avgEntryPrice) * pos.quantity
                            Text("Mark-to-Market: ${Formatters.formatInr(mtm, includeSign = true)}", style = MaterialTheme.typography.labelMedium, color = if (mtm >= 0) BullishEmerald else BearishCrimson)
                        }
                    }
                }
            }
        }
        item { RiskDisclosureFooter() }
    }
}

@Composable
private fun SimulatedBrokerTab(
    brokerProfiles: List<SimulatedBrokerProfile>,
    onToggleBrokerConnection: (String) -> Unit,
    onImportSimulatedBroker: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = CautionAmber)
                        Text("Read-Only Broker Architecture Preview", style = MaterialTheme.typography.titleMedium, color = CautionAmber)
                    }
                    Text(
                        "Demonstrates OAuth 2.0 read-only portfolio synchronization for Indian brokers (Zerodha Kite Connect & Upstox API). Live order execution is permanently locked here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        items(brokerProfiles, key = { it.id }) { profile ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, if (profile.isConnected) BullishEmerald.copy(alpha = 0.5f) else HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Auth: ${profile.authProtocol}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        StatusPill(
                            text = if (profile.isConnected) "SIM CONNECTED" else "DISCONNECTED",
                            tint = if (profile.isConnected) BullishEmerald else TextMuted
                        )
                    }
                    Text("Read-Only Scopes: ${profile.supportedScopes.joinToString()}", style = MaterialTheme.typography.bodySmall, color = AiCyan)
                    Text(profile.liveExecutionDisabledReason, style = MaterialTheme.typography.labelSmall, color = CautionAmber)
                    OutlinedButton(
                        onClick = { onToggleBrokerConnection(profile.id) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(if (profile.isConnected) "Disconnect Simulated Feed" else "Simulate OAuth Read-Only Connect")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateContainer),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sample Synced Holdings Preview", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        SimulatedBadge()
                    }
                    EducationCatalog.sampleSimulatedHoldings.forEach { h ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${h.symbol} (${h.exchange.name}) • ${h.quantity} qty", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            Text("Avg ₹${Formatters.formatPrice(h.averagePrice)} • ${h.productType}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Button(
                        onClick = onImportSimulatedBroker,
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary, contentColor = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("import_simulated_holdings_button")
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Import Simulated Holdings to Journal")
                    }
                }
            }
        }
    }
}
