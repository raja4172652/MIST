package com.example.core

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {

    private fun groupIndianDigits(integerPart: String): String {
        if (integerPart.length <= 3) return integerPart
        val lastThree = integerPart.takeLast(3)
        val remaining = integerPart.dropLast(3)
        val sb = StringBuilder()
        var i = remaining.length
        while (i > 0) {
            val start = (i - 2).coerceAtLeast(0)
            if (sb.isNotEmpty()) sb.insert(0, ',')
            sb.insert(0, remaining.substring(start, i))
            i = start
        }
        return "$sb,$lastThree"
    }

    fun formatInr(amount: Double, includeSign: Boolean = false): String {
        val absVal = abs(amount)
        val totalPaise = (absVal * 100.0).roundToLong()
        val rupees = totalPaise / 100L
        val paise = (totalPaise % 100L).toInt()
        val formatted = "${groupIndianDigits(rupees.toString())}.${String.format(Locale.US, "%02d", paise)}"
        return when {
            amount < 0 -> "-₹$formatted"
            includeSign && amount > 0 -> "+₹$formatted"
            else -> "₹$formatted"
        }
    }

    fun formatInrCompact(amount: Double): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 10_000_000.0 -> "${sign}₹${String.format(Locale.US, "%.2f Cr", absVal / 10_000_000.0)}"
            absVal >= 100_000.0 -> "${sign}₹${String.format(Locale.US, "%.2f L", absVal / 100_000.0)}"
            else -> "${sign}₹${groupIndianDigits(absVal.roundToLong().toString())}"
        }
    }

    fun formatPercent(value: Double, includeSign: Boolean = true): String {
        val formatted = String.format(Locale.US, "%.2f%%", abs(value))
        return when {
            value < 0 -> "-$formatted"
            includeSign && value > 0 -> "+$formatted"
            else -> formatted
        }
    }

    fun formatPrice(value: Double): String = String.format(Locale.US, "%.2f", value)

    fun formatVolume(volume: Long): String {
        return when {
            volume >= 10_000_000L -> String.format(Locale.US, "%.2fCr", volume / 10_000_000.0)
            volume >= 100_000L -> String.format(Locale.US, "%.2fL", volume / 100_000.0)
            volume >= 1_000L -> String.format(Locale.US, "%.1fK", volume / 1_000.0)
            else -> volume.toString()
        }
    }

    fun nseSessionStatus(): Pair<String, Boolean> {
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val cal = Calendar.getInstance(ist)
        val day = cal.get(Calendar.DAY_OF_WEEK)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val totalMinutes = hour * 60 + minute

        if (day == Calendar.SATURDAY || day == Calendar.SUNDAY) {
            return "NSE/BSE Closed (Weekend)" to false
        }
        return when {
            totalMinutes in 540 until 555 -> "Pre-Open Session (09:00–09:15 IST)" to false
            totalMinutes in 555..930 -> "NSE/BSE Live Session (09:15–15:30 IST)" to true
            else -> "NSE/BSE After Hours (IST)" to false
        }
    }
}
