package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.IndianMarketCatalog
import com.example.data.model.IndicatorOverlay
import com.example.data.model.MarketDataState
import com.example.data.model.NseBseInstrument
import com.example.data.model.ScannerHit
import com.example.data.model.ScannerPreset
import com.example.data.model.SubPaneIndicator
import com.example.data.model.Timeframe
import com.example.data.model.TrendDirection
import com.example.data.remote.ApiKeyConfig
import com.example.data.remote.MarketDataRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ScannerUiState {
    data class MissingApiKey(val reason: String) : ScannerUiState
    data object Idle : ScannerUiState
    data object Scanning : ScannerUiState
    data class Results(val preset: ScannerPreset, val hits: List<ScannerHit>) : ScannerUiState
    data class Error(val message: String) : ScannerUiState
}

class MarketViewModel(
    private val marketRepository: MarketDataRepository = MarketDataRepository()
) : ViewModel() {

    private val _selectedInstrument = MutableStateFlow(IndianMarketCatalog.instruments[2]) // RELIANCE NSE
    val selectedInstrument: StateFlow<NseBseInstrument> = _selectedInstrument.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow(Timeframe.D1)
    val selectedTimeframe: StateFlow<Timeframe> = _selectedTimeframe.asStateFlow()

    private val _activeOverlays = MutableStateFlow(
        setOf(IndicatorOverlay.EMA_20, IndicatorOverlay.EMA_50, IndicatorOverlay.SUPPORT_RESISTANCE)
    )
    val activeOverlays: StateFlow<Set<IndicatorOverlay>> = _activeOverlays.asStateFlow()

    private val _activeSubPane = MutableStateFlow(SubPaneIndicator.VOLUME)
    val activeSubPane: StateFlow<SubPaneIndicator> = _activeSubPane.asStateFlow()

    private val _marketState = MutableStateFlow<MarketDataState>(MarketDataState.Loading)
    val marketState: StateFlow<MarketDataState> = _marketState.asStateFlow()

    private val _selectedPreset = MutableStateFlow(ScannerPreset.TOP_GAINERS)
    val selectedPreset: StateFlow<ScannerPreset> = _selectedPreset.asStateFlow()

    private val _scannerState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val scannerState: StateFlow<ScannerUiState> = _scannerState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        refreshMarketData()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectInstrument(instrument: NseBseInstrument) {
        _selectedInstrument.value = instrument
        refreshMarketData()
    }

    fun selectTimeframe(timeframe: Timeframe) {
        _selectedTimeframe.value = timeframe
        refreshMarketData()
    }

    fun toggleOverlay(overlay: IndicatorOverlay) {
        val current = _activeOverlays.value.toMutableSet()
        if (!current.add(overlay)) current.remove(overlay)
        _activeOverlays.value = current
    }

    fun selectSubPane(subPane: SubPaneIndicator) {
        _activeSubPane.value = subPane
    }

    fun refreshMarketData() {
        viewModelScope.launch {
            _marketState.value = MarketDataState.Loading
            try {
                _marketState.value = marketRepository.fetchMarketSnapshot(
                    instrument = _selectedInstrument.value,
                    timeframe = _selectedTimeframe.value
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _marketState.value = MarketDataState.Error(e.localizedMessage ?: "Failed to load market data.")
            }
        }
    }

    fun runScanner(preset: ScannerPreset = _selectedPreset.value) {
        _selectedPreset.value = preset
        viewModelScope.launch {
            if (!ApiKeyConfig.hasAnyMarketDataKey()) {
                _scannerState.value = ScannerUiState.MissingApiKey(
                    "Strict live mode active: configure TWELVE_DATA_API_KEY or ALPHA_VANTAGE_API_KEY in AI Studio Secrets to scan live NSE/BSE equities."
                )
                return@launch
            }

            _scannerState.value = ScannerUiState.Scanning
            try {
                val universe = IndianMarketCatalog.defaultWatchlist
                val hits = mutableListOf<ScannerHit>()
                for (inst in universe) {
                    val res = marketRepository.fetchMarketSnapshot(inst, Timeframe.D1)
                    if (res is MarketDataState.VerifiedLive) {
                        val q = res.quote
                        val t = res.technicals
                        val matchReason = when (preset) {
                            ScannerPreset.TOP_GAINERS -> if (q.changePercent > 0) "+${String.format("%.2f", q.changePercent)}%" else null
                            ScannerPreset.TOP_LOSERS -> if (q.changePercent < 0) "${String.format("%.2f", q.changePercent)}%" else null
                            ScannerPreset.UNUSUAL_VOLUME -> if (t.relativeVolume >= 1.5) "Vol ${String.format("%.2f", t.relativeVolume)}x avg" else null
                            ScannerPreset.HIGH_VOLATILITY -> if ((t.atrPercent ?: 0.0) >= 2.0) "ATR ${String.format("%.2f", t.atrPercent ?: 0.0)}%" else null
                            ScannerPreset.BREAKOUTS -> if (t.chartPatterns.any { "Breakout" in it }) "20-Bar Breakout" else null
                            ScannerPreset.BREAKDOWNS -> if (t.chartPatterns.any { "Breakdown" in it }) "20-Bar Breakdown" else null
                            ScannerPreset.RSI_EXTREMES -> {
                                val r = t.rsi14
                                when {
                                    r != null && r >= 70.0 -> "Overbought RSI ${String.format("%.1f", r)}"
                                    r != null && r <= 30.0 -> "Oversold RSI ${String.format("%.1f", r)}"
                                    else -> null
                                }
                            }
                            ScannerPreset.MA_CROSSOVER -> if (t.ema20 != null && t.ema50 != null) {
                                if (t.ema20 > t.ema50) "EMA20 > EMA50 Bullish" else "EMA20 < EMA50 Bearish"
                            } else null
                            ScannerPreset.TREND_REVERSAL -> if (t.candlestickPatterns.any { "Engulfing" in it || "Star" in it || "Hammer" in it }) {
                                t.candlestickPatterns.first()
                            } else null
                        }
                        if (matchReason != null) {
                            hits.add(ScannerHit(inst, q, t, matchReason, t.trend))
                        }
                    } else if (res is MarketDataState.MissingApiKey) {
                        _scannerState.value = ScannerUiState.MissingApiKey(res.reason)
                        return@launch
                    }
                }
                val sorted = when (preset) {
                    ScannerPreset.TOP_GAINERS -> hits.sortedByDescending { it.quote.changePercent }
                    ScannerPreset.TOP_LOSERS -> hits.sortedBy { it.quote.changePercent }
                    else -> hits
                }
                _scannerState.value = ScannerUiState.Results(preset, sorted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _scannerState.value = ScannerUiState.Error(e.localizedMessage ?: "Scanner failed.")
            }
        }
    }
}
