package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.data.model.IndicatorOverlay
import com.example.data.model.OhlcvCandle
import com.example.data.model.SubPaneIndicator
import com.example.data.model.TechnicalSnapshot
import com.example.ui.theme.AiCyan
import com.example.ui.theme.BearishCrimson
import com.example.ui.theme.BullishEmerald
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MonoNumericSmall
import com.example.ui.theme.SlateContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun InteractiveCandlestickChart(
    candles: List<OhlcvCandle>,
    technicals: TechnicalSnapshot,
    activeOverlays: Set<IndicatorOverlay>,
    subPane: SubPaneIndicator,
    modifier: Modifier = Modifier
) {
    if (candles.isEmpty()) return

    val visibleCount = min(60, candles.size)
    val startIndex = candles.size - visibleCount
    val visibleCandles = candles.subList(startIndex, candles.size)
    var selectedIdx by remember(candles) { mutableIntStateOf(visibleCandles.lastIndex) }

    val selectedCandle = visibleCandles.getOrElse(selectedIdx) { visibleCandles.last() }

    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Crosshair OHLCV Readout Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedCandle.timestampLabel,
                    style = MonoNumericSmall,
                    color = TextSecondary
                )
                Text(
                    text = "Vol ${Formatters.formatVolume(selectedCandle.volume)}",
                    style = MonoNumericSmall,
                    color = AiCyan
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("O ${Formatters.formatPrice(selectedCandle.open)}", style = MonoNumericSmall, color = TextPrimary)
                Text("H ${Formatters.formatPrice(selectedCandle.high)}", style = MonoNumericSmall, color = BullishEmerald)
                Text("L ${Formatters.formatPrice(selectedCandle.low)}", style = MonoNumericSmall, color = BearishCrimson)
                Text(
                    "C ${Formatters.formatPrice(selectedCandle.close)}",
                    style = MonoNumericSmall,
                    color = if (selectedCandle.close >= selectedCandle.open) BullishEmerald else BearishCrimson
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Candlestick + Overlay Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .pointerInput(visibleCandles) {
                        detectTapGestures { offset ->
                            val step = size.width.toFloat() / max(visibleCandles.size, 1)
                            selectedIdx = (offset.x / step).roundToInt().coerceIn(0, visibleCandles.lastIndex)
                        }
                    }
                    .pointerInput(visibleCandles) {
                        detectHorizontalDragGestures { change, _ ->
                            val step = size.width.toFloat() / max(visibleCandles.size, 1)
                            selectedIdx = (change.position.x / step).roundToInt().coerceIn(0, visibleCandles.lastIndex)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                var minPrice = visibleCandles.minOf { it.low }
                var maxPrice = visibleCandles.maxOf { it.high }
                if (IndicatorOverlay.BOLLINGER in activeOverlays) {
                    technicals.bollingerUpperSeries.subList(startIndex, candles.size).filterNotNull().maxOrNull()?.let {
                        maxPrice = max(maxPrice, it)
                    }
                    technicals.bollingerLowerSeries.subList(startIndex, candles.size).filterNotNull().minOrNull()?.let {
                        minPrice = min(minPrice, it)
                    }
                }
                val pad = (maxPrice - minPrice) * 0.06
                minPrice -= pad
                maxPrice += pad
                val range = max(maxPrice - minPrice, 1e-4)

                fun priceToY(p: Double): Float = h - (((p - minPrice) / range).toFloat() * h)

                // Horizontal grid lines
                val gridStroke = Color(0xFF1E293B)
                for (i in 1..4) {
                    val y = h * (i / 5f)
                    drawLine(gridStroke, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }

                // Support & Resistance levels
                if (IndicatorOverlay.SUPPORT_RESISTANCE in activeOverlays) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    technicals.supportLevels.forEach { lvl ->
                        val y = priceToY(lvl)
                        if (y in 0f..h) {
                            drawLine(BullishEmerald.copy(alpha = 0.55f), Offset(0f, y), Offset(w, y), 1.5f, pathEffect = dash)
                        }
                    }
                    technicals.resistanceLevels.forEach { lvl ->
                        val y = priceToY(lvl)
                        if (y in 0f..h) {
                            drawLine(BearishCrimson.copy(alpha = 0.55f), Offset(0f, y), Offset(w, y), 1.5f, pathEffect = dash)
                        }
                    }
                }

                // Fibonacci Retracement lines
                if (IndicatorOverlay.FIBONACCI in activeOverlays) {
                    val fibDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    technicals.fibonacciLevels.values.forEach { lvl ->
                        val y = priceToY(lvl)
                        if (y in 0f..h) {
                            drawLine(CautionAmber.copy(alpha = 0.45f), Offset(0f, y), Offset(w, y), 1.2f, pathEffect = fibDash)
                        }
                    }
                }

                val stepX = w / visibleCandles.size
                val candleBodyW = (stepX * 0.62f).coerceIn(3f, 16f)

                // Candlesticks
                visibleCandles.forEachIndexed { i, c ->
                    val cx = i * stepX + stepX / 2f
                    val color = if (c.close >= c.open) BullishEmerald else BearishCrimson
                    val highY = priceToY(c.high)
                    val lowY = priceToY(c.low)
                    val openY = priceToY(c.open)
                    val closeY = priceToY(c.close)
                    drawLine(color, Offset(cx, highY), Offset(cx, lowY), strokeWidth = 2f)
                    val topY = min(openY, closeY)
                    val bodyH = max(kotlin.math.abs(closeY - openY), 2f)
                    drawRect(
                        color = color,
                        topLeft = Offset(cx - candleBodyW / 2f, topY),
                        size = Size(candleBodyW, bodyH)
                    )
                }

                fun drawOverlayLine(series: List<Double?>, color: Color, width: Float = 2.2f) {
                    val sliced = series.subList(startIndex, candles.size)
                    val path = Path()
                    var started = false
                    sliced.forEachIndexed { i, v ->
                        if (v != null) {
                            val x = i * stepX + stepX / 2f
                            val y = priceToY(v)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                    }
                    if (started) drawPath(path, color = color, style = Stroke(width = width))
                }

                if (IndicatorOverlay.EMA_20 in activeOverlays) drawOverlayLine(technicals.ema20Series, AiCyan)
                if (IndicatorOverlay.EMA_50 in activeOverlays) drawOverlayLine(technicals.ema50Series, CautionAmber)
                if (IndicatorOverlay.SMA_200 in activeOverlays) drawOverlayLine(technicals.sma200Series, IndigoPrimary)
                if (IndicatorOverlay.VWAP in activeOverlays) drawOverlayLine(technicals.vwapSeries, Color(0xFFE879F9))
                if (IndicatorOverlay.BOLLINGER in activeOverlays) {
                    drawOverlayLine(technicals.bollingerUpperSeries, TextSecondary.copy(alpha = 0.65f), 1.5f)
                    drawOverlayLine(technicals.bollingerLowerSeries, TextSecondary.copy(alpha = 0.65f), 1.5f)
                }

                // Crosshair vertical line
                val selX = selectedIdx * stepX + stepX / 2f
                drawLine(
                    color = TextPrimary.copy(alpha = 0.45f),
                    start = Offset(selX, 0f),
                    end = Offset(selX, h),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sub-pane Header + Canvas (Volume / RSI / MACD)
            Surface(
                color = SlateContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = when (subPane) {
                            SubPaneIndicator.VOLUME -> "Volume (${Formatters.formatVolume(selectedCandle.volume)})"
                            SubPaneIndicator.RSI -> "RSI (14): ${technicals.rsi14?.let { String.format("%.1f", it) } ?: "N/A"}"
                            SubPaneIndicator.MACD -> "MACD: ${technicals.macdLine?.let { String.format("%.2f", it) } ?: "N/A"} | Sig: ${technicals.macdSignal?.let { String.format("%.2f", it) } ?: "N/A"}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val stepX = w / visibleCandles.size

                        when (subPane) {
                            SubPaneIndicator.VOLUME -> {
                                val maxVol = max(visibleCandles.maxOf { it.volume }, 1L).toFloat()
                                val barW = (stepX * 0.6f).coerceIn(2f, 14f)
                                visibleCandles.forEachIndexed { i, c ->
                                    val barH = (c.volume / maxVol) * h
                                    val color = if (c.close >= c.open) BullishEmerald.copy(alpha = 0.65f) else BearishCrimson.copy(alpha = 0.65f)
                                    drawRect(
                                        color = color,
                                        topLeft = Offset(i * stepX + stepX / 2f - barW / 2f, h - barH),
                                        size = Size(barW, barH)
                                    )
                                }
                            }
                            SubPaneIndicator.RSI -> {
                                val y70 = h * 0.30f
                                val y30 = h * 0.70f
                                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                drawLine(BearishCrimson.copy(alpha = 0.5f), Offset(0f, y70), Offset(w, y70), 1f, pathEffect = dash)
                                drawLine(BullishEmerald.copy(alpha = 0.5f), Offset(0f, y30), Offset(w, y30), 1f, pathEffect = dash)
                                val rsiSlice = technicals.rsiSeries.subList(startIndex, candles.size)
                                val path = Path()
                                var started = false
                                rsiSlice.forEachIndexed { i, v ->
                                    if (v != null) {
                                        val x = i * stepX + stepX / 2f
                                        val y = h - ((v.toFloat() / 100f) * h)
                                        if (!started) {
                                            path.moveTo(x, y); started = true
                                        } else {
                                            path.lineTo(x, y)
                                        }
                                    }
                                }
                                if (started) drawPath(path, color = AiCyan, style = Stroke(width = 2f))
                            }
                            SubPaneIndicator.MACD -> {
                                val histSlice = technicals.macdHistSeries.subList(startIndex, candles.size)
                                val maxAbs = max(histSlice.filterNotNull().maxOfOrNull { kotlin.math.abs(it) } ?: 1.0, 0.01)
                                val midY = h / 2f
                                val barW = (stepX * 0.55f).coerceIn(2f, 12f)
                                histSlice.forEachIndexed { i, v ->
                                    if (v != null) {
                                        val barH = ((kotlin.math.abs(v) / maxAbs) * (h * 0.45)).toFloat()
                                        val top = if (v >= 0) midY - barH else midY
                                        val col = if (v >= 0) BullishEmerald.copy(alpha = 0.7f) else BearishCrimson.copy(alpha = 0.7f)
                                        drawRect(col, Offset(i * stepX + stepX / 2f - barW / 2f, top), Size(barW, barH))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
