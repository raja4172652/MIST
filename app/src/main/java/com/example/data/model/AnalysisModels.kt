package com.example.data.model

import android.graphics.Bitmap

enum class TrendDirection { BULLISH, BEARISH, SIDEWAYS }

enum class IndicatorOverlay(val label: String) {
    EMA_20("EMA 20"),
    EMA_50("EMA 50"),
    SMA_200("SMA 200"),
    BOLLINGER("Bollinger"),
    VWAP("VWAP"),
    FIBONACCI("Fibonacci"),
    SUPPORT_RESISTANCE("S/R Levels")
}

enum class SubPaneIndicator(val label: String) {
    VOLUME("Volume"),
    RSI("RSI (14)"),
    MACD("MACD")
}

data class VolumeProfileBin(
    val priceMid: Double,
    val volume: Long,
    val ratioOfMax: Float
)

data class TechnicalSnapshot(
    val lastClose: Double,
    val trend: TrendDirection,
    val trendStrengthLabel: String,
    val regimeLabel: String,
    val rsi14: Double?,
    val rsiSeries: List<Double?>,
    val macdLine: Double?,
    val macdSignal: Double?,
    val macdHistogram: Double?,
    val macdLineSeries: List<Double?>,
    val macdSignalSeries: List<Double?>,
    val macdHistSeries: List<Double?>,
    val ema9: Double?,
    val ema20: Double?,
    val ema50: Double?,
    val ema200: Double?,
    val ema20Series: List<Double?>,
    val ema50Series: List<Double?>,
    val sma20: Double?,
    val sma50: Double?,
    val sma200: Double?,
    val sma200Series: List<Double?>,
    val bollingerUpper: Double?,
    val bollingerMiddle: Double?,
    val bollingerLower: Double?,
    val bollingerUpperSeries: List<Double?>,
    val bollingerLowerSeries: List<Double?>,
    val vwap: Double?,
    val vwapSeries: List<Double?>,
    val atr14: Double?,
    val atrPercent: Double?,
    val adx14: Double?,
    val stochRsiK: Double?,
    val fibonacciLevels: Map<String, Double>,
    val supportLevels: List<Double>,
    val resistanceLevels: List<Double>,
    val volumeProfile: List<VolumeProfileBin>,
    val relativeVolume: Double,
    val candlestickPatterns: List<String>,
    val chartPatterns: List<String>,
    val annualizedVolatilityPct: Double,
    val lookbackReturnPct: Double,
    val maxDrawdownPct: Double
)

data class AiTradeSetup(
    val instrument: String,
    val exchange: String,
    val direction: String,
    val timeframe: String,
    val entryZone: String,
    val invalidationLevel: String,
    val stopLossScenario: String,
    val targetScenarios: List<String>,
    val riskToRewardRatio: String,
    val supportingIndicators: List<String>,
    val reasonsFor: List<String>,
    val reasonsAgainst: List<String>,
    val confidenceScore: Int,
    val calibrationMethodology: String,
    val dataTimestamp: String,
    val summaryDisclaimer: String
)

enum class ScannerPreset(val label: String, val description: String) {
    TOP_GAINERS("Top Gainers", "Strongest positive % change in verified feed"),
    TOP_LOSERS("Top Losers", "Largest negative % change in verified feed"),
    UNUSUAL_VOLUME("Unusual Volume", "Relative volume >= 1.5x 20-bar average"),
    HIGH_VOLATILITY("High Volatility", "Elevated ATR% relative to price"),
    BREAKOUTS("Breakouts", "Price clearing 20-bar resistance high"),
    BREAKDOWNS("Breakdowns", "Price breaching 20-bar support low"),
    RSI_EXTREMES("RSI Overbought/Sold", "RSI(14) >= 70 or <= 30"),
    MA_CROSSOVER("EMA 20/50 Cross", "Recent EMA 20 above/below EMA 50"),
    TREND_REVERSAL("Trend Reversal", "Candlestick reversal + Stoch RSI extreme")
}

data class ScannerHit(
    val instrument: NseBseInstrument,
    val quote: LiveQuote,
    val technicals: TechnicalSnapshot,
    val matchedCriteria: String,
    val signalBias: TrendDirection
)

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val attachedImage: Bitmap? = null,
    val isStreaming: Boolean = false,
    val timestampLabel: String = ""
)

data class RiskCalculationResult(
    val riskAmountInr: Double,
    val riskPerShareInr: Double,
    val recommendedQty: Int,
    val positionValueInr: Double,
    val capitalAllocationPct: Double,
    val rewardPerShareInr: Double,
    val riskRewardRatio: Double,
    val stopLossPct: Double,
    val exceedsDailyLossLimit: Boolean,
    val warnings: List<String>
)

data class LessonModule(
    val id: String,
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val difficulty: String,
    val summary: String,
    val keyTakeaways: List<String>,
    val exampleScenario: String,
    val quiz: List<QuizQuestion>
)

data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GlossaryTerm(
    val term: String,
    val category: String,
    val definition: String,
    val example: String
)

data class SimulatedBrokerProfile(
    val id: String,
    val name: String,
    val authProtocol: String,
    val supportedScopes: List<String>,
    val isConnected: Boolean,
    val liveExecutionDisabledReason: String
)

data class SimulatedBrokerHolding(
    val symbol: String,
    val exchange: ExchangeCode,
    val quantity: Int,
    val averagePrice: Double,
    val productType: String
)
