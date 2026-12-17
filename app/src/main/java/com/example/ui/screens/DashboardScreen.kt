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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.data.model.IndianMarketCatalog
import com.example.data.model.MarketDataState
import com.example.data.model.NewsFeedState
import com.example.data.model.NseBseInstrument
import com.example.data.model.PaperAccount
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.example.ui.components.ApiKeyRequiredCard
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
import com.example.ui.theme.MonoNumericLarge
import com.example.ui.theme.MonoNumericMedium
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.DataStreamState

enum class AppDestination(val label: String) {
    DASHBOARD("Home"),
    MARKETS("Markets"),
    AI_DESK("AI Desk"),
    PORTFOLIO("Portfolio"),
    JOURNAL_RISK("Journal"),
    LEARN_MORE("Learn")
}

@Composable
fun DashboardScreen(
    selectedInstrument: NseBseInstrument,
    marketState: MarketDataState,
    userProfileState: DataStreamState<UserProfile?>,
    paperAccountState: DataStreamState<PaperAccount?>,
    watchlistState: DataStreamState<List<WatchlistItem>>,
    newsState: NewsFeedState,
    onRetryMarket: () -> Unit,
    onSelectInstrument: (NseBseInstrument) -> Unit,
    onAddWatchlist: (NseBseInstrument) -> Unit,
    onRemoveWatchlist: (String) -> Unit,
    onNavigateModule: (AppDestination, Int) -> Unit
) {
    val (sessionText, sessionOpen) = Formatters.nseSessionStatus()
    val profile = (userProfileState as? DataStreamState.Success)?.data
    val paper = (paperAccountState as? DataStreamState.Success)?.data
    val watchlist = (watchlistState as? DataStreamState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Welcome, ${profile?.displayName?.ifBlank { "Trader" } ?: "Trader"}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = sessionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sessionOpen) BullishEmerald else TextSecondary
                    )
                }
                StatusPill(
                    text = if (sessionOpen) "NSE LIVE" else "AFTER HRS",
                    tint = if (sessionOpen) BullishEmerald else CautionAmber
                )
            }
        }

        // Market Overview / Selected Instrument Snapshot
        item {
            when (marketState) {
                is MarketDataState.MissingApiKey -> {
                    ApiKeyRequiredCard(
                        reason = marketState.reason,
                        missingKeys = marketState.missingKeys,
                        onRetry = onRetryMarket
                    )
                }
                MarketDataState.Loading -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = BullishEmerald, strokeWidth = 2.dp)
                            Text("Verifying live ${selectedInstrument.symbol} (${selectedInstrument.exchange.name}) quote...", color = TextSecondary)
                        }
                    }
                }
                is MarketDataState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, BearishCrimson.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Market Data Error (${selectedInstrument.symbol})", style = MaterialTheme.typography.titleMedium, color = BearishCrimson)
                            Text(marketState.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Button(
                                onClick = onRetryMarket,
                                colors = ButtonDefaults.buttonColors(containerColor = AiCyan, contentColor = ObsidianBg),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Retry Live Fetch") }
                        }
                    }
                }
                is MarketDataState.StaleWarning -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, CautionAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Incomplete / Stale Data Warning", style = MaterialTheme.typography.titleMedium, color = CautionAmber)
                            Text(marketState.reason, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                is MarketDataState.VerifiedLive -> {
                    val q = marketState.quote
                    val t = marketState.technicals
                    val isUp = q.change >= 0.0
                    val changeColor = if (isUp) BullishEmerald else BearishCrimson
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateModule(AppDestination.MARKETS, 0) }
                            .testTag("dashboard_live_quote_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${q.symbol} • ${q.exchange.name}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(q.companyName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                StatusPill(text = t.trend.name, tint = changeColor)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(Formatters.formatInr(q.price), style = MonoNumericLarge, color = TextPrimary)
                                Text(
                                    text = "${Formatters.formatInr(q.change, includeSign = true)} (${Formatters.formatPercent(q.changePercent)})",
                                    style = MonoNumericMedium,
                                    color = changeColor
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricTile("RSI(14)", t.rsi14?.let { String.format("%.1f", it) } ?: "N/A", modifier = Modifier.weight(1f))
                                MetricTile("Rel Vol", "${String.format("%.2f", t.relativeVolume)}x", modifier = Modifier.weight(1f))
                                MetricTile("Source", q.providerName.substringBefore(" "), AiCyan, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Paper Portfolio & Risk Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Paper Portfolio & Risk Guard", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        SimulatedBadge()
                    }
                    val cash = paper?.cashBalanceInr ?: 1_000_000.0
                    val realized = paper?.realizedPnlInr ?: 0.0
                    val total = paper?.totalTrades ?: 0L
                    val wins = paper?.winningTrades ?: 0L
                    val winRate = if (total > 0) (wins.toDouble() / total.toDouble()) * 100.0 else 0.0
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("Virtual Cash", Formatters.formatInrCompact(cash), TextPrimary, modifier = Modifier.weight(1f))
                        MetricTile(
                            "Realized P&L",
                            Formatters.formatInr(realized, includeSign = true),
                            if (realized >= 0) BullishEmerald else BearishCrimson,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile("Win Rate", "${String.format("%.0f", winRate)}% ($wins/$total)", AiCyan, modifier = Modifier.weight(1f))
                        MetricTile(
                            "Max Daily Loss",
                            "${String.format("%.1f", profile?.maxDailyLossPct ?: 2.0)}%",
                            CautionAmber,
                            subLabel = profile?.riskAppetite ?: "MODERATE",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // All 12 Modules Quick Launch Hub
        item {
            Text("Platform Modules", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            val modules = listOf(
                Triple("Charts & TA", Icons.Default.CandlestickChart, AppDestination.MARKETS to 0),
                Triple("AI Signals", Icons.Default.AutoAwesome, AppDestination.AI_DESK to 0),
                Triple("Scanner", Icons.Default.Radar, AppDestination.AI_DESK to 1),
                Triple("AI Chatbot", Icons.Default.Chat, AppDestination.AI_DESK to 2),
                Triple("Paper Trade", Icons.Default.AccountBalanceWallet, AppDestination.PORTFOLIO to 0),
                Triple("Broker Sim", Icons.Default.Link, AppDestination.PORTFOLIO to 2),
                Triple("Journal", Icons.Default.Book, AppDestination.JOURNAL_RISK to 0),
                Triple("Risk Calc", Icons.Default.Calculate, AppDestination.JOURNAL_RISK to 1),
                Triple("Alerts", Icons.Default.NotificationsActive, AppDestination.JOURNAL_RISK to 2),
                Triple("Academy", Icons.Default.School, AppDestination.LEARN_MORE to 0),
                Triple("News & Macro", Icons.Default.Newspaper, AppDestination.LEARN_MORE to 1),
                Triple("Settings", Icons.Default.Settings, AppDestination.LEARN_MORE to 2)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modules.chunked(3).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (title, icon, nav) ->
                            ModuleShortcutTile(
                                title = title,
                                icon = icon,
                                onClick = { onNavigateModule(nav.first, nav.second) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Cloud Watchlist Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("NSE/BSE Watchlist (${watchlist.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Tap to inspect chart", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (watchlist.isEmpty()) {
                Surface(
                    color = SlateContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your cloud watchlist is empty. Quick-add NSE leaders:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IndianMarketCatalog.defaultWatchlist.forEach { inst ->
                                Surface(
                                    color = CharcoalSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BullishEmerald.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clickable { onAddWatchlist(inst) }
                                        .height(48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add ${inst.symbol}", tint = BullishEmerald, modifier = Modifier.size(16.dp))
                                        Text(inst.symbol, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(watchlist, key = { it.id }) { item ->
                        val inst = IndianMarketCatalog.instruments.firstOrNull {
                            it.symbol == item.symbol && it.exchange.name == item.exchange
                        } ?: NseBseInstrument(item.symbol, com.example.data.model.ExchangeCode.NSE, item.companyName, item.sector)

                        Surface(
                            color = SlateContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .width(175.dp)
                                .clickable {
                                    onSelectInstrument(inst)
                                    onNavigateModule(AppDestination.MARKETS, 0)
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${item.symbol} (${item.exchange})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    IconButton(
                                        onClick = { onRemoveWatchlist(item.id) }
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove ${item.symbol}", tint = TextMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(item.companyName, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.sector, style = MaterialTheme.typography.labelSmall, color = AiCyan)
                            }
                        }
                    }
                }
            }
        }

        // Latest News Preview
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateModule(AppDestination.LEARN_MORE, 1) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Market News & Economic Calendar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Open ->", style = MaterialTheme.typography.labelMedium, color = AiCyan)
                    }
                    when (newsState) {
                        is NewsFeedState.Loaded -> {
                            newsState.articles.take(2).forEach { article ->
                                Text("• ${article.title}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        is NewsFeedState.MissingApiKey -> {
                            Text("Configure NEWS_API_KEY in Secrets for live headlines, or inspect the RBI/Nifty Economic Calendar.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        is NewsFeedState.Error -> {
                            Text("News unavailable: ${newsState.message}", style = MaterialTheme.typography.bodySmall, color = BearishCrimson)
                        }
                        NewsFeedState.Loading -> {
                            Text("Loading market news...", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                }
            }
        }

        item {
            RiskDisclosureFooter()
        }
    }
}

@Composable
private fun ModuleShortcutTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SlateContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
            .height(74.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = IndigoPrimary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
