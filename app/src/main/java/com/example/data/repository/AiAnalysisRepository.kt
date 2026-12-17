package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiTradeSetup
import com.example.data.model.JournalEntry
import com.example.data.model.LiveQuote
import com.example.data.model.MarketNewsItem
import com.example.data.model.TechnicalSnapshot
import com.example.data.model.Timeframe
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiAnalysisRepository {

    companion object {
        private const val TAG = "AiAnalysisRepo"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val traderSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are ArthaAI, an institutional-grade educational trading research assistant focused on Indian markets (NSE & BSE) and disciplined risk management.
                STRICT RULES:
                1. Never promise guaranteed profits, never guarantee AI accuracy, and never provide personalized investment advice. Frame every setup as educational research.
                2. Explicitly distinguish VERIFIED MARKET DATA / DETERMINISTIC INDICATORS provided in the prompt from AI INTERPRETATION.
                3. Never invent or fabricate stock prices, timestamps, or indicator readings. If data is missing, state that explicitly.
                4. Always highlight invalidation levels, stop-loss risk, and counter-arguments against a setup.
                """.trimIndent()
            )
        }
    }

    private fun createGeneralModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = traderSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryChatModel by lazy { createGeneralModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackChatModel by lazy { createGeneralModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private val setupSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "instrument" to Schema.string("Ticker symbol"),
                "exchange" to Schema.string("Exchange code (NSE or BSE)"),
                "direction" to Schema.enumeration(listOf("BULLISH_RESEARCH", "BEARISH_RESEARCH", "NEUTRAL_WAIT"), "Setup bias"),
                "timeframe" to Schema.string("Chart timeframe"),
                "entryZone" to Schema.string("Potential entry zone grounded in verified prices"),
                "invalidationLevel" to Schema.string("Exact price level invalidating thesis"),
                "stopLossScenario" to Schema.string("Suggested stop-loss placement rationale"),
                "targetScenarios" to Schema.array(Schema.string(), "Potential target levels"),
                "riskToRewardRatio" to Schema.string("Estimated R:R ratio e.g. 1 : 2.1"),
                "supportingIndicators" to Schema.array(Schema.string(), "Verified indicators supporting view"),
                "reasonsFor" to Schema.array(Schema.string(), "Evidence supporting the setup"),
                "reasonsAgainst" to Schema.array(Schema.string(), "Risks and counter-arguments against the setup"),
                "confidenceScore" to Schema.integer("Calibrated confidence 0-100"),
                "calibrationMethodology" to Schema.string("How the score was weighted across trend, momentum, volume, and regime"),
                "summaryDisclaimer" to Schema.string("Educational risk disclaimer")
            )
        )
    }

    private fun createSetupModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = traderSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = setupSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primarySetupModel by lazy { createSetupModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackSetupModel by lazy { createSetupModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryChatModel,
        fallback: GenerativeModel = fallbackChatModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateStructuredSetup(
        quote: LiveQuote,
        timeframe: Timeframe,
        technicals: TechnicalSnapshot
    ): Result<AiTradeSetup> {
        return try {
            val prompt = buildVerifiedContextPrompt(quote, timeframe, technicals) +
                "\nGenerate a balanced, research-based trade setup JSON strictly grounded in the verified values above. Do not fabricate any numbers outside these levels."

            val rawJson = runWithFallback(primarySetupModel, fallbackSetupModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString()
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty setup response."))
            }

            val obj = JSONObject(rawJson)
            val targetsArr = obj.optJSONArray("targetScenarios")
            val targets = (0 until (targetsArr?.length() ?: 0)).map { targetsArr!!.getString(it) }
            val suppArr = obj.optJSONArray("supportingIndicators")
            val supporting = (0 until (suppArr?.length() ?: 0)).map { suppArr!!.getString(it) }
            val forArr = obj.optJSONArray("reasonsFor")
            val reasonsFor = (0 until (forArr?.length() ?: 0)).map { forArr!!.getString(it) }
            val againstArr = obj.optJSONArray("reasonsAgainst")
            val reasonsAgainst = (0 until (againstArr?.length() ?: 0)).map { againstArr!!.getString(it) }

            Result.success(
                AiTradeSetup(
                    instrument = obj.optString("instrument", quote.symbol),
                    exchange = obj.optString("exchange", quote.exchange.name),
                    direction = obj.optString("direction", "NEUTRAL_WAIT"),
                    timeframe = obj.optString("timeframe", timeframe.label),
                    entryZone = obj.optString("entryZone", "N/A"),
                    invalidationLevel = obj.optString("invalidationLevel", "N/A"),
                    stopLossScenario = obj.optString("stopLossScenario", "N/A"),
                    targetScenarios = targets,
                    riskToRewardRatio = obj.optString("riskToRewardRatio", "N/A"),
                    supportingIndicators = supporting,
                    reasonsFor = reasonsFor,
                    reasonsAgainst = reasonsAgainst,
                    confidenceScore = obj.optInt("confidenceScore", 50).coerceIn(0, 100),
                    calibrationMethodology = obj.optString("calibrationMethodology", ""),
                    dataTimestamp = "${quote.timestampLabel} (${quote.providerName})",
                    summaryDisclaimer = obj.optString(
                        "summaryDisclaimer",
                        "Educational research only. Not SEBI-registered investment advice."
                    )
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Setup generation timed out", e)
            Result.failure(IllegalStateException("AI setup generation timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate structured setup", e)
            Result.failure(e)
        }
    }

    fun streamMarketExplanation(
        quote: LiveQuote,
        timeframe: Timeframe,
        technicals: TechnicalSnapshot
    ): Flow<String> = flow {
        val prompt = buildVerifiedContextPrompt(quote, timeframe, technicals) +
            """
            Provide a concise, structured explanation under 220 words with two clearly labeled sections:
            1) VERIFIED MARKET FACTS (citing exact numbers above)
            2) AI EDUCATIONAL INTERPRETATION (market structure, volatility regime, key S/R levels, and risks).
            """.trimIndent()

        val text = runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString()
        }
        emit(text.ifBlank { "No explanation generated." })
    }

    suspend fun streamChatTurn(
        historyPairs: List<Pair<Boolean, String>>,
        userMessage: String,
        chartBitmap: Bitmap?,
        verifiedContext: String?,
        onChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val chatHistory = historyPairs.takeLast(8).map { (isUser, msg) ->
                content(if (isUser) "user" else "model") { text(msg) }
            }

            val contextualPrompt = buildString {
                if (!verifiedContext.isNullOrBlank()) {
                    append("ATTACHED VERIFIED MARKET SNAPSHOT:\n")
                    append(verifiedContext)
                    append("\n\n")
                }
                append("USER QUESTION: ")
                append(userMessage)
                append("\nRemember: Separate VERIFIED DATA from AI INTERPRETATION.")
            }

            val fullReply = runWithFallback { model ->
                val sb = StringBuilder()
                if (chartBitmap != null) {
                    val multimodalContent = content {
                        image(chartBitmap)
                        text(contextualPrompt)
                    }
                    model.generateContentStream(multimodalContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            onChunk(sb.toString())
                        }
                    }
                } else {
                    val chat = model.startChat(history = chatHistory)
                    chat.sendMessageStream(contextualPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                            onChunk(sb.toString())
                        }
                    }
                }
                sb.toString()
            }

            if (fullReply.isBlank()) {
                Result.failure(IllegalStateException("Gemini returned an empty reply."))
            } else {
                Result.success(fullReply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat timed out", e)
            Result.failure(IllegalStateException("AI request timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat turn failed", e)
            Result.failure(e)
        }
    }

    suspend fun summarizeNewsImpact(articles: List<MarketNewsItem>): Result<String> {
        if (articles.isEmpty()) return Result.failure(IllegalStateException("No news articles to summarize."))
        return try {
            val headlines = articles.take(8).joinToString("\n") {
                "- [${it.sourceName} | ${it.publishedAt}] ${it.title}: ${it.description.take(140)}"
            }
            val prompt = """
                Summarize the potential Indian equity market (NSE/BSE) impact of these verified headlines:
                $headlines

                Format clearly with:
                - Key Macro / Sector Themes
                - Bullish vs Bearish Catalysts
                - Caution & Event Risk Notes (educational only, no price guarantees).
            """.trimIndent()

            val result = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString()
            }
            Result.success(result.ifBlank { "Unable to summarize headlines." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "News summary failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeJournalMistakes(entries: List<JournalEntry>): Result<String> {
        if (entries.isEmpty()) return Result.failure(IllegalStateException("Log at least one trade in your journal first."))
        return try {
            val summaryLines = entries.take(20).joinToString("\n") { e ->
                "- ${e.symbol} (${e.exchange}) | ${e.direction} | Strategy: ${e.strategy} | P&L: ₹${String.format("%.2f", e.pnlInr)} | R:R ${String.format("%.2f", e.riskRewardRatio)} | Emotion: ${e.emotionTag} | Mistake: ${e.mistakeTag.ifBlank { "None" }} | Notes: ${e.notes.take(100)}"
            }
            val prompt = """
                Analyze this trader's recorded journal entries:
                $summaryLines

                Provide a constructive performance & behavioral audit:
                1) Strategy & Win/Loss Observations
                2) Repeated Mistakes & Emotional Patterns
                3) Actionable Risk-Discipline Checklist for Next Week.
            """.trimIndent()

            val result = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString()
            }
            Result.success(result.ifBlank { "No audit insights generated." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Journal audit failed", e)
            Result.failure(e)
        }
    }

    fun buildVerifiedContextPrompt(
        quote: LiveQuote,
        timeframe: Timeframe,
        t: TechnicalSnapshot
    ): String = """
        VERIFIED MARKET DATA (${quote.providerName} at ${quote.timestampLabel}):
        Instrument: ${quote.symbol} (${quote.exchange.name}) - ${quote.companyName}
        Timeframe: ${timeframe.label}
        Last Price: ₹${String.format("%.2f", quote.price)} (Change: ${String.format("%.2f", quote.changePercent)}%)
        OHLC: O ₹${String.format("%.2f", quote.open)} | H ₹${String.format("%.2f", quote.high)} | L ₹${String.format("%.2f", quote.low)} | Prev Close ₹${String.format("%.2f", quote.previousClose)}
        Volume: ${quote.volume} (Relative Vol: ${String.format("%.2f", t.relativeVolume)}x)
        DETERMINISTIC INDICATORS:
        Trend: ${t.trend.name} (${t.trendStrengthLabel}) | Regime: ${t.regimeLabel}
        RSI(14): ${t.rsi14?.let { String.format("%.2f", it) } ?: "N/A"} | StochRSI %K: ${t.stochRsiK?.let { String.format("%.2f", it) } ?: "N/A"}
        MACD: Line ${t.macdLine?.let { String.format("%.2f", it) } ?: "N/A"}, Signal ${t.macdSignal?.let { String.format("%.2f", it) } ?: "N/A"}, Hist ${t.macdHistogram?.let { String.format("%.2f", it) } ?: "N/A"}
        EMAs: EMA20 ₹${t.ema20?.let { String.format("%.2f", it) } ?: "N/A"}, EMA50 ₹${t.ema50?.let { String.format("%.2f", it) } ?: "N/A"}, SMA200 ₹${t.sma200?.let { String.format("%.2f", it) } ?: "N/A"}
        Bollinger(20,2): Upper ₹${t.bollingerUpper?.let { String.format("%.2f", it) } ?: "N/A"}, Lower ₹${t.bollingerLower?.let { String.format("%.2f", it) } ?: "N/A"}
        VWAP: ₹${t.vwap?.let { String.format("%.2f", it) } ?: "N/A"} | ATR(14): ₹${t.atr14?.let { String.format("%.2f", it) } ?: "N/A"} (${t.atrPercent?.let { String.format("%.2f", it) } ?: "N/A"}%)
        Supports: ${t.supportLevels.joinToString { "₹${String.format("%.2f", it)}" }.ifBlank { "None" }}
        Resistances: ${t.resistanceLevels.joinToString { "₹${String.format("%.2f", it)}" }.ifBlank { "None" }}
        Candlestick Patterns: ${t.candlestickPatterns.joinToString()}
        Chart Patterns: ${t.chartPatterns.joinToString()}
        Lookback Return: ${String.format("%.2f", t.lookbackReturnPct)}% | Max Drawdown: ${String.format("%.2f", t.maxDrawdownPct)}% | Annualized Vol: ${String.format("%.1f", t.annualizedVolatilityPct)}%
    """.trimIndent()
}
