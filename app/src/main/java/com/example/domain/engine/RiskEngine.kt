package com.example.domain.engine

import com.example.data.model.RiskCalculationResult
import kotlin.math.abs
import kotlin.math.floor

object RiskEngine {

    fun calculate(
        capitalInr: Double,
        riskPerTradePct: Double,
        entryPrice: Double,
        stopLossPrice: Double,
        targetPrice: Double,
        maxDailyLossPct: Double
    ): RiskCalculationResult {
        val safeCapital = capitalInr.coerceAtLeast(0.0)
        val safeRiskPct = riskPerTradePct.coerceIn(0.0, 25.0)
        val riskAmount = safeCapital * (safeRiskPct / 100.0)
        val riskPerShare = abs(entryPrice - stopLossPrice)
        val rewardPerShare = abs(targetPrice - entryPrice)

        val recommendedQty = if (riskPerShare > 0.0 && entryPrice > 0.0) {
            val qtyByRisk = floor(riskAmount / riskPerShare).toInt()
            val maxAffordable = floor(safeCapital / entryPrice).toInt()
            minOf(qtyByRisk, maxAffordable).coerceAtLeast(0)
        } else {
            0
        }

        val positionValue = recommendedQty * entryPrice
        val allocationPct = if (safeCapital > 0.0) (positionValue / safeCapital) * 100.0 else 0.0
        val riskReward = if (riskPerShare > 0.0) rewardPerShare / riskPerShare else 0.0
        val stopLossPct = if (entryPrice > 0.0) (riskPerShare / entryPrice) * 100.0 else 0.0
        val exceedsDailyLimit = safeRiskPct > maxDailyLossPct

        val warnings = mutableListOf<String>()
        if (entryPrice <= 0.0 || stopLossPrice <= 0.0) {
            warnings.add("Enter positive Entry and Stop-Loss prices to size the position.")
        }
        if (riskPerShare <= 0.0 && entryPrice > 0.0) {
            warnings.add("Stop-Loss cannot equal Entry Price.")
        }
        if (safeRiskPct > 2.0) {
            warnings.add("Risk per trade (${String.format("%.1f", safeRiskPct)}%) exceeds standard 1%–2% capital preservation guideline.")
        }
        if (exceedsDailyLimit) {
            warnings.add("Exceeds your configured Max Daily Loss guard (${String.format("%.1f", maxDailyLossPct)}%).")
        }
        if (riskReward in 0.01..1.49) {
            warnings.add("Risk-to-Reward ratio (${String.format("%.2f", riskReward)}:1) is below 1.5:1 asymmetric threshold.")
        }
        if (allocationPct > 35.0) {
            warnings.add("Single-stock capital allocation (${String.format("%.1f", allocationPct)}%) creates concentration risk.")
        }

        return RiskCalculationResult(
            riskAmountInr = riskAmount,
            riskPerShareInr = riskPerShare,
            recommendedQty = recommendedQty,
            positionValueInr = positionValue,
            capitalAllocationPct = allocationPct,
            rewardPerShareInr = rewardPerShare,
            riskRewardRatio = riskReward,
            stopLossPct = stopLossPct,
            exceedsDailyLossLimit = exceedsDailyLimit,
            warnings = warnings
        )
    }
}
