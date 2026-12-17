package com.example.domain.engine

import com.example.data.model.OhlcvCandle
import com.example.data.model.TechnicalSnapshot
import com.example.data.model.TrendDirection
import com.example.data.model.VolumeProfileBin
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object TechnicalAnalysisEngine {

    fun analyze(candles: List<OhlcvCandle>): TechnicalSnapshot {
        require(candles.isNotEmpty()) { "Candles list must not be empty for technical analysis." }
        val closes = candles.map { it.close }
        val lastClose = closes.last()

        val ema9Series = computeEmaSeries(closes, 9)
        val ema20Series = computeEmaSeries(closes, 20)
        val ema50Series = computeEmaSeries(closes, 50)
        val ema200Series = computeEmaSeries(closes, 200)

        val sma20Series = computeSmaSeries(closes, 20)
        val sma50Series = computeSmaSeries(closes, 50)
        val sma200Series = computeSmaSeries(closes, 200)

        val rsiSeries = computeRsiSeries(closes, 14)
        val (macdLine, macdSignal, macdHist) = computeMacd(closes)
        val (bbUpper, bbMid, bbLower) = computeBollinger(closes, 20, 2.0)
        val vwapSeries = computeVwapSeries(candles)
        val atr14 = computeAtr(candles, 14)
        val atrPercent = if (atr14 != null && lastClose > 0.0) (atr14 / lastClose) * 100.0 else null
        val adx14 = computeAdx(candles, 14)
        val stochRsiK = computeStochRsi(rsiSeries, 14)

        val fibLevels = computeFibonacci(candles.takeLast(min(60, candles.size)))
        val (supports, resistances) = computeSupportResistance(candles)
        val volProfile = computeVolumeProfile(candles.takeLast(min(60, candles.size)), bins = 8)

        val avgVol = candles.takeLast(min(21, candles.size)).dropLast(1).map { it.volume }.average()
        val relVol = if (avgVol > 0.0) candles.last().volume / avgVol else 1.0

        val candlePatterns = detectCandlestickPatterns(candles)
        val chartPatterns = detectChartPatterns(candles, bbUpper, bbLower, bbMid)

        val ema20Last = ema20Series.lastOrNull()
        val ema50Last = ema50Series.lastOrNull()
        val sma200Last = sma200Series.lastOrNull()

        val trend = when {
            ema20Last != null && ema50Last != null && lastClose > ema20Last && ema20Last > ema50Last -> TrendDirection.BULLISH
            ema20Last != null && ema50Last != null && lastClose < ema20Last && ema20Last < ema50Last -> TrendDirection.BEARISH
            else -> TrendDirection.SIDEWAYS
        }

        val trendStrengthLabel = when {
            adx14 == null -> "Insufficient Bars"
            adx14 >= 30.0 -> "Strong Trend (ADX ${String.format("%.1f", adx14)})"
            adx14 >= 20.0 -> "Moderate Trend (ADX ${String.format("%.1f", adx14)})"
            else -> "Weak / Range-Bound (ADX ${String.format("%.1f", adx14)})"
        }

        val annVol = computeAnnualizedVolatility(closes)
        val regimeLabel = when {
            annVol >= 35.0 -> "High-Volatility Regime"
            trend == TrendDirection.SIDEWAYS -> "Mean-Reverting / Range Regime"
            trend == TrendDirection.BULLISH -> "Trending Expansion (Bullish)"
            else -> "Trending Distribution (Bearish)"
        }

        val lookbackReturn = if (closes.first() > 0.0) ((lastClose - closes.first()) / closes.first()) * 100.0 else 0.0
        val maxDrawdown = computeMaxDrawdown(closes)

        return TechnicalSnapshot(
            lastClose = lastClose,
            trend = trend,
            trendStrengthLabel = trendStrengthLabel,
            regimeLabel = regimeLabel,
            rsi14 = rsiSeries.lastOrNull(),
            rsiSeries = rsiSeries,
            macdLine = macdLine.lastOrNull(),
            macdSignal = macdSignal.lastOrNull(),
            macdHistogram = macdHist.lastOrNull(),
            macdLineSeries = macdLine,
            macdSignalSeries = macdSignal,
            macdHistSeries = macdHist,
            ema9 = ema9Series.lastOrNull(),
            ema20 = ema20Last,
            ema50 = ema50Last,
            ema200 = ema200Series.lastOrNull(),
            ema20Series = ema20Series,
            ema50Series = ema50Series,
            sma20 = sma20Series.lastOrNull(),
            sma50 = sma50Series.lastOrNull(),
            sma200 = sma200Last,
            sma200Series = sma200Series,
            bollingerUpper = bbUpper.lastOrNull(),
            bollingerMiddle = bbMid.lastOrNull(),
            bollingerLower = bbLower.lastOrNull(),
            bollingerUpperSeries = bbUpper,
            bollingerLowerSeries = bbLower,
            vwap = vwapSeries.lastOrNull(),
            vwapSeries = vwapSeries,
            atr14 = atr14,
            atrPercent = atrPercent,
            adx14 = adx14,
            stochRsiK = stochRsiK,
            fibonacciLevels = fibLevels,
            supportLevels = supports,
            resistanceLevels = resistances,
            volumeProfile = volProfile,
            relativeVolume = relVol,
            candlestickPatterns = candlePatterns,
            chartPatterns = chartPatterns,
            annualizedVolatilityPct = annVol,
            lookbackReturnPct = lookbackReturn,
            maxDrawdownPct = maxDrawdown
        )
    }

    fun computeSmaSeries(values: List<Double>, period: Int): List<Double?> {
        if (values.isEmpty() || period <= 0) return emptyList()
        val result = MutableList<Double?>(values.size) { null }
        var rollingSum = 0.0
        for (i in values.indices) {
            rollingSum += values[i]
            if (i >= period) {
                rollingSum -= values[i - period]
            }
            if (i >= period - 1) {
                result[i] = rollingSum / period
            }
        }
        return result
    }

    fun computeEmaSeries(values: List<Double>, period: Int): List<Double?> {
        if (values.size < period || period <= 0) return List(values.size) { null }
        val result = MutableList<Double?>(values.size) { null }
        val multiplier = 2.0 / (period + 1)
        val initialSma = values.subList(0, period).average()
        result[period - 1] = initialSma
        var prevEma = initialSma
        for (i in period until values.size) {
            val ema = (values[i] - prevEma) * multiplier + prevEma
            result[i] = ema
            prevEma = ema
        }
        return result
    }

    fun computeRsiSeries(closes: List<Double>, period: Int = 14): List<Double?> {
        if (closes.size <= period) return List(closes.size) { null }
        val result = MutableList<Double?>(closes.size) { null }
        var gainSum = 0.0
        var lossSum = 0.0
        for (i in 1..period) {
            val diff = closes[i] - closes[i - 1]
            if (diff > 0) gainSum += diff else lossSum += abs(diff)
        }
        var avgGain = gainSum / period
        var avgLoss = lossSum / period
        result[period] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))

        for (i in (period + 1) until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0) diff else 0.0
            val loss = if (diff < 0) abs(diff) else 0.0
            avgGain = (avgGain * (period - 1) + gain) / period
            avgLoss = (avgLoss * (period - 1) + loss) / period
            result[i] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        }
        return result
    }

    private fun computeMacd(closes: List<Double>): Triple<List<Double?>, List<Double?>, List<Double?>> {
        val ema12 = computeEmaSeries(closes, 12)
        val ema26 = computeEmaSeries(closes, 26)
        val macdLine = closes.indices.map { i ->
            val a = ema12[i]
            val b = ema26[i]
            if (a != null && b != null) a - b else null
        }
        val validMacd = macdLine.mapIndexedNotNull { idx, v -> if (v != null) idx to v else null }
        val signalSeries = MutableList<Double?>(closes.size) { null }
        if (validMacd.size >= 9) {
            val valuesOnly = validMacd.map { it.second }
            val sig = computeEmaSeries(valuesOnly, 9)
            validMacd.forEachIndexed { j, pair ->
                signalSeries[pair.first] = sig[j]
            }
        }
        val histSeries = closes.indices.map { i ->
            val m = macdLine[i]
            val s = signalSeries[i]
            if (m != null && s != null) m - s else null
        }
        return Triple(macdLine, signalSeries, histSeries)
    }

    private fun computeBollinger(
        closes: List<Double>,
        period: Int = 20,
        stdMult: Double = 2.0
    ): Triple<List<Double?>, List<Double?>, List<Double?>> {
        val mid = computeSmaSeries(closes, period)
        val upper = MutableList<Double?>(closes.size) { null }
        val lower = MutableList<Double?>(closes.size) { null }
        for (i in (period - 1) until closes.size) {
            val mean = mid[i] ?: continue
            val window = closes.subList(i - period + 1, i + 1)
            val variance = window.sumOf { (it - mean) * (it - mean) } / period
            val std = sqrt(variance)
            upper[i] = mean + stdMult * std
            lower[i] = mean - stdMult * std
        }
        return Triple(upper, mid, lower)
    }

    private fun computeVwapSeries(candles: List<OhlcvCandle>): List<Double?> {
        var cumTpVol = 0.0
        var cumVol = 0.0
        return candles.map { c ->
            val tp = (c.high + c.low + c.close) / 3.0
            val vol = max(c.volume, 1L).toDouble()
            cumTpVol += tp * vol
            cumVol += vol
            if (cumVol > 0.0) cumTpVol / cumVol else null
        }
    }

    private fun computeAtr(candles: List<OhlcvCandle>, period: Int = 14): Double? {
        if (candles.size <= period) return null
        val trs = mutableListOf<Double>()
        for (i in 1 until candles.size) {
            val curr = candles[i]
            val prevClose = candles[i - 1].close
            val tr = maxOf(
                curr.high - curr.low,
                abs(curr.high - prevClose),
                abs(curr.low - prevClose)
            )
            trs.add(tr)
        }
        if (trs.size < period) return null
        var atr = trs.take(period).average()
        for (i in period until trs.size) {
            atr = (atr * (period - 1) + trs[i]) / period
        }
        return atr
    }

    private fun computeAdx(candles: List<OhlcvCandle>, period: Int = 14): Double? {
        if (candles.size <= period * 2) return null
        val plusDm = mutableListOf<Double>()
        val minusDm = mutableListOf<Double>()
        val trList = mutableListOf<Double>()
        for (i in 1 until candles.size) {
            val upMove = candles[i].high - candles[i - 1].high
            val downMove = candles[i - 1].low - candles[i].low
            plusDm.add(if (upMove > downMove && upMove > 0) upMove else 0.0)
            minusDm.add(if (downMove > upMove && downMove > 0) downMove else 0.0)
            val prevClose = candles[i - 1].close
            trList.add(maxOf(candles[i].high - candles[i].low, abs(candles[i].high - prevClose), abs(candles[i].low - prevClose)))
        }
        var smTr = trList.take(period).sum()
        var smPlus = plusDm.take(period).sum()
        var smMinus = minusDm.take(period).sum()
        val dxList = mutableListOf<Double>()
        for (i in period until trList.size) {
            smTr = smTr - (smTr / period) + trList[i]
            smPlus = smPlus - (smPlus / period) + plusDm[i]
            smMinus = smMinus - (smMinus / period) + minusDm[i]
            if (smTr > 0.0) {
                val pdi = 100.0 * (smPlus / smTr)
                val mdi = 100.0 * (smMinus / smTr)
                val sum = pdi + mdi
                if (sum > 0.0) dxList.add(100.0 * abs(pdi - mdi) / sum)
            }
        }
        if (dxList.size < period) return dxList.lastOrNull()
        var adx = dxList.take(period).average()
        for (i in period until dxList.size) {
            adx = (adx * (period - 1) + dxList[i]) / period
        }
        return adx
    }

    private fun computeStochRsi(rsiSeries: List<Double?>, period: Int = 14): Double? {
        val valid = rsiSeries.filterNotNull()
        if (valid.size < period) return null
        val window = valid.takeLast(period)
        val minRsi = window.minOrNull() ?: return null
        val maxRsi = window.maxOrNull() ?: return null
        val curr = window.last()
        return if (maxRsi - minRsi < 1e-6) 50.0 else ((curr - minRsi) / (maxRsi - minRsi)) * 100.0
    }

    private fun computeFibonacci(window: List<OhlcvCandle>): Map<String, Double> {
        val high = window.maxOf { it.high }
        val low = window.minOf { it.low }
        val diff = high - low
        if (diff <= 0.0) return emptyMap()
        return linkedMapOf(
            "0.0%" to high,
            "23.6%" to high - 0.236 * diff,
            "38.2%" to high - 0.382 * diff,
            "50.0%" to high - 0.500 * diff,
            "61.8%" to high - 0.618 * diff,
            "78.6%" to high - 0.786 * diff,
            "100.0%" to low
        )
    }

    private fun computeSupportResistance(candles: List<OhlcvCandle>): Pair<List<Double>, List<Double>> {
        if (candles.size < 7) return emptyList<Double>() to emptyList()
        val lastClose = candles.last().close
        val pivotsLow = mutableListOf<Double>()
        val pivotsHigh = mutableListOf<Double>()
        for (i in 2 until candles.size - 2) {
            val c = candles[i]
            if (c.low <= candles[i - 1].low && c.low <= candles[i - 2].low &&
                c.low <= candles[i + 1].low && c.low <= candles[i + 2].low
            ) {
                pivotsLow.add(c.low)
            }
            if (c.high >= candles[i - 1].high && c.high >= candles[i - 2].high &&
                c.high >= candles[i + 1].high && c.high >= candles[i + 2].high
            ) {
                pivotsHigh.add(c.high)
            }
        }
        val supports = clusterLevels(pivotsLow.filter { it < lastClose }).sortedDescending().take(3)
        val resistances = clusterLevels(pivotsHigh.filter { it > lastClose }).sorted().take(3)
        return supports to resistances
    }

    private fun clusterLevels(levels: List<Double>): List<Double> {
        if (levels.isEmpty()) return emptyList()
        val sorted = levels.sorted()
        val clusters = mutableListOf<MutableList<Double>>()
        for (lvl in sorted) {
            val lastCluster = clusters.lastOrNull()
            if (lastCluster == null || abs(lvl - lastCluster.average()) / max(lvl, 1.0) > 0.012) {
                clusters.add(mutableListOf(lvl))
            } else {
                lastCluster.add(lvl)
            }
        }
        return clusters.map { it.average() }
    }

    private fun computeVolumeProfile(candles: List<OhlcvCandle>, bins: Int): List<VolumeProfileBin> {
        val low = candles.minOf { it.low }
        val high = candles.maxOf { it.high }
        val step = (high - low) / bins
        if (step <= 0.0) return emptyList()
        val buckets = LongArray(bins)
        for (c in candles) {
            val idx = ((c.close - low) / step).toInt().coerceIn(0, bins - 1)
            buckets[idx] += c.volume
        }
        val maxVol = max(buckets.maxOrNull() ?: 1L, 1L)
        return buckets.mapIndexed { idx, vol ->
            VolumeProfileBin(
                priceMid = low + (idx + 0.5) * step,
                volume = vol,
                ratioOfMax = (vol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
            )
        }
    }

    private fun detectCandlestickPatterns(candles: List<OhlcvCandle>): List<String> {
        val patterns = mutableListOf<String>()
        if (candles.isEmpty()) return patterns
        val c = candles.last()
        val body = abs(c.close - c.open)
        val range = max(c.high - c.low, 1e-6)
        val upperWick = c.high - max(c.open, c.close)
        val lowerWick = min(c.open, c.close) - c.low

        if (body / range <= 0.12) patterns.add("Doji (Indecision)")
        if (lowerWick >= body * 2.0 && upperWick <= body * 0.5 && body > 0) patterns.add("Hammer / Bullish Pin Bar")
        if (upperWick >= body * 2.0 && lowerWick <= body * 0.5 && body > 0) patterns.add("Shooting Star / Rejection Wick")

        if (candles.size >= 2) {
            val p = candles[candles.size - 2]
            if (p.close < p.open && c.close > c.open && c.open <= p.close && c.close >= p.open) {
                patterns.add("Bullish Engulfing")
            }
            if (p.close > p.open && c.close < c.open && c.open >= p.close && c.close <= p.open) {
                patterns.add("Bearish Engulfing")
            }
        }
        if (candles.size >= 3) {
            val a = candles[candles.size - 3]
            val b = candles[candles.size - 2]
            val midBodyA = abs(a.close - a.open)
            val smallB = abs(b.close - b.open) < midBodyA * 0.4
            if (a.close < a.open && smallB && c.close > c.open && c.close > (a.open + a.close) / 2.0) {
                patterns.add("Morning Star Reversal")
            }
            if (a.close > a.open && smallB && c.close < c.open && c.close < (a.open + a.close) / 2.0) {
                patterns.add("Evening Star Reversal")
            }
        }
        return if (patterns.isEmpty()) listOf("No dominant single-bar candle pattern") else patterns
    }

    private fun detectChartPatterns(
        candles: List<OhlcvCandle>,
        bbUpper: List<Double?>,
        bbLower: List<Double?>,
        bbMid: List<Double?>
    ): List<String> {
        val list = mutableListOf<String>()
        if (candles.size >= 21) {
            val prev20 = candles.dropLast(1).takeLast(20)
            val curr = candles.last()
            val prevHigh = prev20.maxOf { it.high }
            val prevLow = prev20.minOf { it.low }
            if (curr.close > prevHigh) list.add("20-Bar Resistance Breakout")
            if (curr.close < prevLow) list.add("20-Bar Support Breakdown")
        }
        val u = bbUpper.lastOrNull()
        val l = bbLower.lastOrNull()
        val m = bbMid.lastOrNull()
        if (u != null && l != null && m != null && m > 0.0) {
            val widthPct = ((u - l) / m) * 100.0
            if (widthPct < 4.0) list.add("Bollinger Volatility Squeeze (${String.format("%.1f", widthPct)}%)")
        }
        if (candles.size >= 12) {
            val firstHalf = candles.takeLast(12).take(6)
            val secondHalf = candles.takeLast(6)
            if (secondHalf.maxOf { it.high } > firstHalf.maxOf { it.high } &&
                secondHalf.minOf { it.low } > firstHalf.minOf { it.low }
            ) {
                list.add("Higher-High / Higher-Low Structure")
            } else if (secondHalf.maxOf { it.high } < firstHalf.maxOf { it.high } &&
                secondHalf.minOf { it.low } < firstHalf.minOf { it.low }
            ) {
                list.add("Lower-High / Lower-Low Structure")
            }
        }
        return if (list.isEmpty()) listOf("Consolidation / Neutral Range") else list
    }

    private fun computeAnnualizedVolatility(closes: List<Double>): Double {
        if (closes.size < 3) return 0.0
        val returns = mutableListOf<Double>()
        for (i in 1 until closes.size) {
            if (closes[i - 1] > 0.0) {
                returns.add((closes[i] - closes[i - 1]) / closes[i - 1])
            }
        }
        if (returns.isEmpty()) return 0.0
        val mean = returns.average()
        val variance = returns.sumOf { (it - mean) * (it - mean) } / returns.size
        return sqrt(variance) * sqrt(252.0) * 100.0
    }

    private fun computeMaxDrawdown(closes: List<Double>): Double {
        var peak = closes.firstOrNull() ?: return 0.0
        var maxDd = 0.0
        for (c in closes) {
            if (c > peak) peak = c
            if (peak > 0.0) {
                val dd = ((peak - c) / peak) * 100.0
                if (dd > maxDd) maxDd = dd
            }
        }
        return maxDd
    }
}
