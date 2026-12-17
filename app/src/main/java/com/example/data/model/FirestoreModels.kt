package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RiskAppetite { CONSERVATIVE, MODERATE, AGGRESSIVE }
enum class ExchangeCode { NSE, BSE }
enum class AlertConditionType(val label: String) {
    PRICE_ABOVE("Price Above"),
    PRICE_BELOW("Price Below"),
    RSI_OVERBOUGHT("RSI >= 70"),
    RSI_OVERSOLD("RSI <= 30"),
    VOLUME_SPIKE("Volume > 2x Avg"),
    BREAKOUT("20-Bar High Breakout")
}

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val riskAppetite: String = RiskAppetite.MODERATE.name,
    val defaultCapitalInr: Double = 1_000_000.0,
    val maxDailyLossPct: Double = 2.0,
    val subscriptionTier: String = "FREE",
    val acceptedDisclosure: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val exchange: String = ExchangeCode.NSE.name,
    val companyName: String = "",
    val sector: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaperAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val startingCapitalInr: Double = 1_000_000.0,
    val cashBalanceInr: Double = 1_000_000.0,
    val realizedPnlInr: Double = 0.0,
    val totalTrades: Long = 0L,
    val winningTrades: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaperPosition(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val exchange: String = ExchangeCode.NSE.name,
    val side: String = "LONG",
    val quantity: Long = 0L,
    val avgEntryPrice: Double = 0.0,
    val stopLoss: Double = 0.0,
    val targetPrice: Double = 0.0,
    val simulated: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaperOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val exchange: String = ExchangeCode.NSE.name,
    val side: String = "BUY",
    val orderType: String = "MARKET",
    val quantity: Long = 0L,
    val fillPrice: Double = 0.0,
    val realizedPnl: Double = 0.0,
    val status: String = "FILLED_SIMULATED",
    val simulated: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val exchange: String = ExchangeCode.NSE.name,
    val direction: String = "LONG",
    val strategy: String = "",
    val entryPrice: Double = 0.0,
    val exitPrice: Double = 0.0,
    val stopLoss: Double = 0.0,
    val quantity: Long = 0L,
    val pnlInr: Double = 0.0,
    val riskRewardRatio: Double = 0.0,
    val emotionTag: String = "CALM",
    val notes: String = "",
    val mistakeTag: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlertRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val exchange: String = ExchangeCode.NSE.name,
    val conditionType: String = AlertConditionType.PRICE_ABOVE.name,
    val threshold: Double = 0.0,
    val active: Boolean = true,
    val triggered: Boolean = false,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EducationProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonId: String = "",
    val completed: Boolean = false,
    val quizScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
