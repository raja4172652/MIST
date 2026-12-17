package com.example

import com.example.core.Formatters
import com.example.data.model.OhlcvCandle
import com.example.data.model.TrendDirection
import com.example.data.remote.ApiKeyConfig
import com.example.domain.engine.RiskEngine
import com.example.domain.engine.TechnicalAnalysisEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TradingEnginesUnitTest {

    @Test
    fun riskEngine_calculatesPositionSizeAndWarningsCorrectly() {
        val result = RiskEngine.calculate(
            capitalInr = 100_000.0,
            riskPerTradePct = 1.0,
            entryPrice = 1_000.0,
            stopLossPrice = 980.0,
            targetPrice = 1_050.0,
            maxDailyLossPct = 2.0
        )
        assertEquals(1_000.0, result.riskAmountInr, 0.01)
        assertEquals(20.0, result.riskPerShareInr, 0.01)
        assertEquals(50, result.recommendedQty)
        assertEquals(2.5, result.riskRewardRatio, 0.01)
        assertFalse(result.exceedsDailyLossLimit)
    }

    @Test
    fun riskEngine_flagsExceedingMaxDailyLossLimit() {
        val result = RiskEngine.calculate(
            capitalInr = 100_000.0,
            riskPerTradePct = 3.5,
            entryPrice = 500.0,
            stopLossPrice = 490.0,
            targetPrice = 520.0,
            maxDailyLossPct = 2.0
        )
        assertTrue(result.exceedsDailyLossLimit)
        assertTrue(result.warnings.any { "Max Daily Loss" in it })
    }

    @Test
    fun technicalAnalysisEngine_detectsBullishTrendAndIndicators() {
        val candles = (1..80).map { idx ->
            val base = 1000.0 + idx * 4.5
            OhlcvCandle(
                timestampLabel = "Day $idx",
                epochMillis = idx * 86_400_000L,
                open = base - 2.0,
                high = base + 5.0,
                low = base - 4.0,
                close = base + 1.5,
                volume = 100_000L + idx * 1_500L
            )
        }
        val snapshot = TechnicalAnalysisEngine.analyze(candles)
        assertEquals(TrendDirection.BULLISH, snapshot.trend)
        assertNotNull(snapshot.rsi14)
        assertNotNull(snapshot.ema20)
        assertNotNull(snapshot.ema50)
        assertNotNull(snapshot.macdLine)
        assertNotNull(snapshot.vwap)
        assertTrue(snapshot.fibonacciLevels.containsKey("61.8%"))
    }

    @Test
    fun placeholderApiKeys_areRejectedInStrictLiveMode() {
        assertFalse(ApiKeyConfig.hasAnyMarketDataKey())
        assertTrue(ApiKeyConfig.missingMarketKeysList().contains("TWELVE_DATA_API_KEY"))
        assertTrue(ApiKeyConfig.missingMarketKeysList().contains("ALPHA_VANTAGE_API_KEY"))
    }

    @Test
    fun formatters_formatIndianRupeesProperly() {
        assertEquals("₹10,00,000.00", Formatters.formatInr(1_000_000.0))
        assertEquals("₹1.50 Cr", Formatters.formatInrCompact(15_000_000.0))
    }
}
