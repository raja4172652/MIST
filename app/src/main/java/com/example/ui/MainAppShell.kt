package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.StatusPill
import com.example.ui.screens.AiDeskScreen
import com.example.ui.screens.AppDestination
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.JournalRiskScreen
import com.example.ui.screens.LearnNewsSettingsScreen
import com.example.ui.screens.MarketsChartScreen
import com.example.ui.screens.PortfolioPaperScreen
import com.example.ui.theme.AiCyan
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.AiDeskViewModel
import com.example.ui.viewmodel.MarketViewModel
import com.example.ui.viewmodel.TradingWorkspaceViewModel

private data class NavMeta(
    val destination: AppDestination,
    val icon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavMeta(AppDestination.DASHBOARD, Icons.Default.Home, "nav_item_home"),
    NavMeta(AppDestination.MARKETS, Icons.Default.CandlestickChart, "nav_item_markets"),
    NavMeta(AppDestination.AI_DESK, Icons.Default.AutoAwesome, "nav_item_ai_desk"),
    NavMeta(AppDestination.PORTFOLIO, Icons.Default.AccountBalanceWallet, "nav_item_portfolio"),
    NavMeta(AppDestination.JOURNAL_RISK, Icons.Default.Book, "nav_item_journal"),
    NavMeta(AppDestination.LEARN_MORE, Icons.Default.School, "nav_item_learn")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    marketViewModel: MarketViewModel,
    aiDeskViewModel: AiDeskViewModel,
    workspaceViewModel: TradingWorkspaceViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var currentDest by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var aiSubTab by rememberSaveable { mutableIntStateOf(0) }
    var portfolioSubTab by rememberSaveable { mutableIntStateOf(0) }
    var journalSubTab by rememberSaveable { mutableIntStateOf(0) }
    var learnSubTab by rememberSaveable { mutableIntStateOf(0) }

    val selectedInstrument by marketViewModel.selectedInstrument.collectAsStateWithLifecycle()
    val searchQuery by marketViewModel.searchQuery.collectAsStateWithLifecycle()
    val timeframe by marketViewModel.selectedTimeframe.collectAsStateWithLifecycle()
    val activeOverlays by marketViewModel.activeOverlays.collectAsStateWithLifecycle()
    val activeSubPane by marketViewModel.activeSubPane.collectAsStateWithLifecycle()
    val marketState by marketViewModel.marketState.collectAsStateWithLifecycle()
    val scannerPreset by marketViewModel.selectedPreset.collectAsStateWithLifecycle()
    val scannerState by marketViewModel.scannerState.collectAsStateWithLifecycle()

    val setupState by aiDeskViewModel.setupState.collectAsStateWithLifecycle()
    val explanationState by aiDeskViewModel.explanationState.collectAsStateWithLifecycle()
    val chatMessages by aiDeskViewModel.chatMessages.collectAsStateWithLifecycle()
    val pendingBitmap by aiDeskViewModel.pendingChartBitmap.collectAsStateWithLifecycle()
    val isChatSending by aiDeskViewModel.isChatSending.collectAsStateWithLifecycle()
    val chatError by aiDeskViewModel.chatError.collectAsStateWithLifecycle()

    val userProfileState by workspaceViewModel.userProfile.collectAsStateWithLifecycle()
    val watchlistState by workspaceViewModel.watchlist.collectAsStateWithLifecycle()
    val paperAccountState by workspaceViewModel.paperAccount.collectAsStateWithLifecycle()
    val paperPositionsState by workspaceViewModel.paperPositions.collectAsStateWithLifecycle()
    val paperOrdersState by workspaceViewModel.paperOrders.collectAsStateWithLifecycle()
    val journalState by workspaceViewModel.journalEntries.collectAsStateWithLifecycle()
    val alertsState by workspaceViewModel.priceAlerts.collectAsStateWithLifecycle()
    val educationState by workspaceViewModel.educationProgress.collectAsStateWithLifecycle()
    val newsState by workspaceViewModel.newsState.collectAsStateWithLifecycle()
    val newsAiSummary by workspaceViewModel.newsAiSummary.collectAsStateWithLifecycle()
    val isSummarizingNews by workspaceViewModel.isSummarizingNews.collectAsStateWithLifecycle()
    val journalAiAudit by workspaceViewModel.journalAiAudit.collectAsStateWithLifecycle()
    val isAuditingJournal by workspaceViewModel.isAuditingJournal.collectAsStateWithLifecycle()
    val brokerProfiles by workspaceViewModel.brokerProfiles.collectAsStateWithLifecycle()
    val actionFeedback by workspaceViewModel.actionFeedback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionFeedback) {
        val msg = actionFeedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        workspaceViewModel.clearFeedback()
    }

    BackHandler(enabled = currentDest != AppDestination.DASHBOARD) {
        currentDest = AppDestination.DASHBOARD
    }

    val navigateTo: (AppDestination, Int) -> Unit = { dest, sub ->
        currentDest = dest
        when (dest) {
            AppDestination.AI_DESK -> aiSubTab = sub
            AppDestination.PORTFOLIO -> portfolioSubTab = sub
            AppDestination.JOURNAL_RISK -> journalSubTab = sub
            AppDestination.LEARN_MORE -> learnSubTab = sub
            else -> {}
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CharcoalSurface,
                        titleContentColor = TextPrimary
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "ArthaAI",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = " • ${currentDest.label}",
                                style = MaterialTheme.typography.titleMedium,
                                color = AiCyan
                            )
                        }
                    },
                    actions = {
                        StatusPill(
                            text = "${selectedInstrument.symbol} ${selectedInstrument.exchange.name}",
                            tint = BullishEmerald,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = CharcoalSurface) {
                        navItems.forEach { item ->
                            NavigationBarItem(
                                selected = currentDest == item.destination,
                                onClick = { currentDest = item.destination },
                                icon = { Icon(item.icon, contentDescription = item.destination.label) },
                                label = { Text(item.destination.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BullishEmerald,
                                    selectedTextColor = BullishEmerald,
                                    indicatorColor = BullishEmerald.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = CharcoalSurface) {
                        navItems.forEach { item ->
                            NavigationRailItem(
                                selected = currentDest == item.destination,
                                onClick = { currentDest = item.destination },
                                icon = { Icon(item.icon, contentDescription = item.destination.label) },
                                label = { Text(item.destination.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BullishEmerald,
                                    selectedTextColor = BullishEmerald,
                                    indicatorColor = BullishEmerald.copy(alpha = 0.16f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 920.dp).fillMaxSize()) {
                        when (currentDest) {
                            AppDestination.DASHBOARD -> DashboardScreen(
                                selectedInstrument = selectedInstrument,
                                marketState = marketState,
                                userProfileState = userProfileState,
                                paperAccountState = paperAccountState,
                                watchlistState = watchlistState,
                                newsState = newsState,
                                onRetryMarket = { marketViewModel.refreshMarketData() },
                                onSelectInstrument = { marketViewModel.selectInstrument(it) },
                                onAddWatchlist = { workspaceViewModel.addToWatchlist(it) },
                                onRemoveWatchlist = { workspaceViewModel.removeFromWatchlist(it) },
                                onNavigateModule = navigateTo
                            )

                            AppDestination.MARKETS -> MarketsChartScreen(
                                selectedInstrument = selectedInstrument,
                                searchQuery = searchQuery,
                                timeframe = timeframe,
                                activeOverlays = activeOverlays,
                                activeSubPane = activeSubPane,
                                marketState = marketState,
                                explanationState = explanationState,
                                onSearchChange = { marketViewModel.updateSearchQuery(it) },
                                onSelectInstrument = { marketViewModel.selectInstrument(it) },
                                onSelectTimeframe = { marketViewModel.selectTimeframe(it) },
                                onToggleOverlay = { marketViewModel.toggleOverlay(it) },
                                onSelectSubPane = { marketViewModel.selectSubPane(it) },
                                onRefresh = { marketViewModel.refreshMarketData() },
                                onAddToWatchlist = { workspaceViewModel.addToWatchlist(it) },
                                onGenerateAiSetup = {
                                    aiDeskViewModel.generateSetup(marketState, timeframe)
                                    navigateTo(AppDestination.AI_DESK, 0)
                                },
                                onExplainMarket = {
                                    val live = marketState as? com.example.data.model.MarketDataState.VerifiedLive
                                    if (live != null) {
                                        aiDeskViewModel.generateMarketExplanation(live.quote, timeframe, live.technicals)
                                    }
                                },
                                onOpenPaperTrade = { navigateTo(AppDestination.PORTFOLIO, 0) }
                            )

                            AppDestination.AI_DESK -> AiDeskScreen(
                                subTab = aiSubTab,
                                onSelectSubTab = { aiSubTab = it },
                                selectedInstrument = selectedInstrument,
                                timeframe = timeframe,
                                marketState = marketState,
                                setupState = setupState,
                                scannerPreset = scannerPreset,
                                scannerState = scannerState,
                                chatMessages = chatMessages,
                                pendingBitmap = pendingBitmap,
                                isChatSending = isChatSending,
                                chatError = chatError,
                                onGenerateSetup = { aiDeskViewModel.generateSetup(marketState, timeframe) },
                                onRunScanner = { marketViewModel.runScanner(it) },
                                onSelectScannedInstrument = {
                                    marketViewModel.selectInstrument(it)
                                    navigateTo(AppDestination.MARKETS, 0)
                                },
                                onAttachImageUri = { uri -> aiDeskViewModel.attachChartImage(context, uri) },
                                onClearPendingImage = { aiDeskViewModel.clearPendingImage() },
                                onSendChat = { msg -> aiDeskViewModel.sendChatMessage(msg, marketState, timeframe) },
                                onRetryMarket = { marketViewModel.refreshMarketData() }
                            )

                            AppDestination.PORTFOLIO -> PortfolioPaperScreen(
                                subTab = portfolioSubTab,
                                onSelectSubTab = { portfolioSubTab = it },
                                selectedInstrument = selectedInstrument,
                                marketState = marketState,
                                paperAccountState = paperAccountState,
                                positionsState = paperPositionsState,
                                ordersState = paperOrdersState,
                                brokerProfiles = brokerProfiles,
                                onPlaceSimulatedOrder = { sym, ex, side, type, qty, price, sl, tgt ->
                                    workspaceViewModel.placeSimulatedOrder(sym, ex, side, type, qty, price, sl, tgt)
                                },
                                onResetPaperAccount = { workspaceViewModel.resetPaperAccount() },
                                onToggleBrokerConnection = { workspaceViewModel.toggleSimulatedBrokerConnection(it) },
                                onImportSimulatedBroker = { workspaceViewModel.importSimulatedBrokerToJournal() },
                                onSelectInstrumentForMarket = { marketViewModel.selectInstrument(it) }
                            )

                            AppDestination.JOURNAL_RISK -> JournalRiskScreen(
                                subTab = journalSubTab,
                                onSelectSubTab = { journalSubTab = it },
                                selectedInstrument = selectedInstrument,
                                userProfileState = userProfileState,
                                journalState = journalState,
                                journalAiAudit = journalAiAudit,
                                isAuditingJournal = isAuditingJournal,
                                alertsState = alertsState,
                                onAddJournalEntry = { sym, ex, dir, strat, entry, exit, sl, qty, emo, notes, mistake ->
                                    workspaceViewModel.addJournalEntry(sym, ex, dir, strat, entry, exit, sl, qty, emo, notes, mistake)
                                },
                                onDeleteJournalEntry = { workspaceViewModel.deleteJournalEntry(it) },
                                onRunJournalAudit = { workspaceViewModel.runJournalAiAudit(it) },
                                onCreateAlert = { sym, ex, cond, threshold, note ->
                                    workspaceViewModel.createAlert(sym, ex, cond, threshold, note)
                                },
                                onToggleAlert = { id, active -> workspaceViewModel.toggleAlert(id, active) },
                                onDeleteAlert = { workspaceViewModel.deleteAlert(it) }
                            )

                            AppDestination.LEARN_MORE -> LearnNewsSettingsScreen(
                                subTab = learnSubTab,
                                onSelectSubTab = { learnSubTab = it },
                                userProfileState = userProfileState,
                                educationProgressState = educationState,
                                newsState = newsState,
                                newsAiSummary = newsAiSummary,
                                isSummarizingNews = isSummarizingNews,
                                onCompleteLesson = { id, score -> workspaceViewModel.completeLesson(id, score) },
                                onRefreshNews = { workspaceViewModel.refreshNews() },
                                onSummarizeNews = { workspaceViewModel.summarizeNews(it) },
                                onSaveRiskSettings = { risk, cap, loss -> workspaceViewModel.updateRiskSettings(risk, cap, loss) },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}
