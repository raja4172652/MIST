package com.example.data.remote

import com.example.core.Formatters
import com.example.data.model.ExchangeCode
import com.example.data.model.LiveQuote
import com.example.data.model.MarketDataState
import com.example.data.model.MarketNewsItem
import com.example.data.model.NewsFeedState
import com.example.data.model.NseBseInstrument
import com.example.data.model.OhlcvCandle
import com.example.data.model.Timeframe
import com.example.domain.engine.TechnicalAnalysisEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class MarketDataRepository(
    private val twelveDataApi: TwelveDataApi = NetworkModule.twelveDataApi,
    private val alphaVantageApi: AlphaVantageApi = NetworkModule.alphaVantageApi,
    private val gNewsApi: GNewsApi = NetworkModule.gNewsApi
) {

    suspend fun fetchMarketSnapshot(
        instrument: NseBseInstrument,
        timeframe: Timeframe
    ): MarketDataState = withContext(Dispatchers.IO) {
        if (!ApiKeyConfig.hasAnyMarketDataKey()) {
            return@withContext MarketDataState.MissingApiKey(
                missingKeys = ApiKeyConfig.missingMarketKeysList(),
                reason = "Strict live data mode is active. Add TWELVE_DATA_API_KEY (recommended for NSE/BSE) or ALPHA_VANTAGE_API_KEY in AI Studio Secrets to view live charts, scanner rankings, and AI setups."
            )
        }

        val tdKey = ApiKeyConfig.twelveDataKey
        if (tdKey != null) {
            return@withContext fetchFromTwelveData(instrument, timeframe, tdKey)
        }

        val avKey = ApiKeyConfig.alphaVantageKey!!
        return@withContext fetchFromAlphaVantage(instrument, avKey)
    }

    suspend fun fetchQuoteOnly(instrument: NseBseInstrument): Result<LiveQuote> = withContext(Dispatchers.IO) {
        if (!ApiKeyConfig.hasAnyMarketDataKey()) {
            return@withContext Result.failure(IllegalStateException("Live market data API key not configured."))
        }
        try {
            val tdKey = ApiKeyConfig.twelveDataKey
            if (tdKey != null) {
                val exchangeParam = if (instrument.exchange == ExchangeCode.NSE) "NSE" else "BSE"
                val resp = twelveDataApi.getQuote(instrument.symbol, exchangeParam, tdKey)
                if (resp.status == "error" || resp.close == null) {
                    return@withContext Result.failure(IllegalStateException(resp.message ?: "Quote unavailable for ${instrument.symbol}"))
                }
                val price = resp.close.toDoubleOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Invalid quote price"))
                val open = resp.open?.toDoubleOrNull() ?: price
                val high = resp.high?.toDoubleOrNull() ?: price
                val low = resp.low?.toDoubleOrNull() ?: price
                val prevClose = resp.previousClose?.toDoubleOrNull() ?: price
                val change = resp.change?.toDoubleOrNull() ?: (price - prevClose)
                val changePct = resp.percentChange?.toDoubleOrNull()
                    ?: if (prevClose > 0) ((price - prevClose) / prevClose) * 100.0 else 0.0
                val vol = resp.volume?.toLongOrNull() ?: 0L
                val (_, sessionLive) = Formatters.nseSessionStatus()
                Result.success(
                    LiveQuote(
                        symbol = instrument.symbol,
                        exchange = instrument.exchange,
                        companyName = resp.name ?: instrument.companyName,
                        price = price,
                        open = open,
                        high = high,
                        low = low,
                        previousClose = prevClose,
                        change = change,
                        changePercent = changePct,
                        volume = vol,
                        timestampLabel = resp.datetime ?: "Latest",
                        fetchedAtMillis = System.currentTimeMillis(),
                        providerName = "Twelve Data (${exchangeParam})",
                        isMarketOpen = resp.isMarketOpen ?: sessionLive
                    )
                )
            } else {
                val avKey = ApiKeyConfig.alphaVantageKey!!
                val avSymbol = "${instrument.symbol}.BSE"
                val resp = alphaVantageApi.getGlobalQuote(symbol = avSymbol, apiKey = avKey)
                val msg = resp.errorMessage ?: resp.note ?: resp.information
                if (msg != null) {
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                val q = resp.globalQuote ?: return@withContext Result.failure(IllegalStateException("Empty Alpha Vantage quote"))
                val price = q["05. price"]?.toDoubleOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Missing price in Alpha Vantage response"))
                val open = q["02. open"]?.toDoubleOrNull() ?: price
                val high = q["03. high"]?.toDoubleOrNull() ?: price
                val low = q["04. low"]?.toDoubleOrNull() ?: price
                val prevClose = q["08. previous close"]?.toDoubleOrNull() ?: price
                val change = q["09. change"]?.toDoubleOrNull() ?: (price - prevClose)
                val pctStr = q["10. change percent"]?.replace("%", "")?.trim()
                val changePct = pctStr?.toDoubleOrNull() ?: 0.0
                val vol = q["06. volume"]?.toLongOrNull() ?: 0L
                val (_, sessionLive) = Formatters.nseSessionStatus()
                Result.success(
                    LiveQuote(
                        symbol = instrument.symbol,
                        exchange = ExchangeCode.BSE,
                        companyName = instrument.companyName,
                        price = price,
                        open = open,
                        high = high,
                        low = low,
                        previousClose = prevClose,
                        change = change,
                        changePercent = changePct,
                        volume = vol,
                        timestampLabel = q["07. latest trading day"] ?: "Latest",
                        fetchedAtMillis = System.currentTimeMillis(),
                        providerName = "Alpha Vantage (BSE)",
                        isMarketOpen = sessionLive
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchFromTwelveData(
        instrument: NseBseInstrument,
        timeframe: Timeframe,
        apiKey: String
    ): MarketDataState = coroutineScope {
        try {
            val exchangeParam = if (instrument.exchange == ExchangeCode.NSE) "NSE" else "BSE"
            val quoteDeferred = async { twelveDataApi.getQuote(instrument.symbol, exchangeParam, apiKey) }
            val seriesDeferred = async {
                twelveDataApi.getTimeSeries(
                    symbol = instrument.symbol,
                    exchange = exchangeParam,
                    interval = timeframe.twelveDataInterval,
                    outputSize = timeframe.outputSize,
                    apiKey = apiKey
                )
            }
            val quoteResp = quoteDeferred.await()
            val seriesResp = seriesDeferred.await()

            if (quoteResp.status == "error" || seriesResp.status == "error") {
                val errMsg = quoteResp.message ?: seriesResp.message ?: "Twelve Data API returned an error."
                return@coroutineScope MarketDataState.Error(errMsg)
            }

            val candles = seriesResp.values
                .orEmpty()
                .mapNotNull { dto ->
                    val o = dto.open.toDoubleOrNull() ?: return@mapNotNull null
                    val h = dto.high.toDoubleOrNull() ?: return@mapNotNull null
                    val l = dto.low.toDoubleOrNull() ?: return@mapNotNull null
                    val c = dto.close.toDoubleOrNull() ?: return@mapNotNull null
                    val v = dto.volume?.toLongOrNull() ?: 0L
                    OhlcvCandle(
                        timestampLabel = dto.datetime,
                        epochMillis = parseDateMillis(dto.datetime),
                        open = o,
                        high = h,
                        low = l,
                        close = c,
                        volume = v
                    )
                }
                .reversed() // Twelve Data returns newest first

            if (candles.size < 20) {
                return@coroutineScope MarketDataState.StaleWarning(
                    reason = "Incomplete historical series (${candles.size} bars returned). Technical indicators require at least 20 verified bars.",
                    quote = null,
                    candles = candles
                )
            }

            val lastPrice = quoteResp.close?.toDoubleOrNull() ?: candles.last().close
            val prevClose = quoteResp.previousClose?.toDoubleOrNull() ?: candles[candles.size - 2].close
            val change = quoteResp.change?.toDoubleOrNull() ?: (lastPrice - prevClose)
            val changePct = quoteResp.percentChange?.toDoubleOrNull()
                ?: if (prevClose > 0) ((lastPrice - prevClose) / prevClose) * 100.0 else 0.0
            val (_, sessionLive) = Formatters.nseSessionStatus()

            val quote = LiveQuote(
                symbol = instrument.symbol,
                exchange = instrument.exchange,
                companyName = quoteResp.name ?: instrument.companyName,
                price = lastPrice,
                open = quoteResp.open?.toDoubleOrNull() ?: candles.last().open,
                high = quoteResp.high?.toDoubleOrNull() ?: candles.last().high,
                low = quoteResp.low?.toDoubleOrNull() ?: candles.last().low,
                previousClose = prevClose,
                change = change,
                changePercent = changePct,
                volume = quoteResp.volume?.toLongOrNull() ?: candles.last().volume,
                timestampLabel = quoteResp.datetime ?: candles.last().timestampLabel,
                fetchedAtMillis = System.currentTimeMillis(),
                providerName = "Twelve Data ($exchangeParam)",
                isMarketOpen = quoteResp.isMarketOpen ?: sessionLive
            )

            val technicals = TechnicalAnalysisEngine.analyze(candles)
            MarketDataState.VerifiedLive(quote = quote, candles = candles, technicals = technicals)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MarketDataState.Error(e.localizedMessage ?: "Failed to fetch Twelve Data market feed.")
        }
    }

    private suspend fun fetchFromAlphaVantage(
        instrument: NseBseInstrument,
        apiKey: String
    ): MarketDataState {
        return try {
            val avSymbol = "${instrument.symbol}.BSE"
            val seriesResp = alphaVantageApi.getDailyTimeSeries(symbol = avSymbol, apiKey = apiKey)
            val apiError = seriesResp.errorMessage ?: seriesResp.note ?: seriesResp.information
            if (apiError != null) {
                return MarketDataState.Error("Alpha Vantage: $apiError")
            }
            val rawSeries = seriesResp.timeSeries
                ?: return MarketDataState.Error("No time-series bars returned for $avSymbol.")

            val candles = rawSeries.entries
                .sortedBy { it.key }
                .takeLast(120)
                .mapNotNull { (date, fields) ->
                    val o = fields["1. open"]?.toDoubleOrNull() ?: return@mapNotNull null
                    val h = fields["2. high"]?.toDoubleOrNull() ?: return@mapNotNull null
                    val l = fields["3. low"]?.toDoubleOrNull() ?: return@mapNotNull null
                    val c = fields["4. close"]?.toDoubleOrNull() ?: return@mapNotNull null
                    val v = fields["5. volume"]?.toLongOrNull() ?: 0L
                    OhlcvCandle(
                        timestampLabel = date,
                        epochMillis = parseDateMillis(date),
                        open = o,
                        high = h,
                        low = l,
                        close = c,
                        volume = v
                    )
                }

            if (candles.size < 20) {
                return MarketDataState.StaleWarning(
                    reason = "Alpha Vantage returned only ${candles.size} daily bars. Minimum 20 bars required.",
                    quote = null,
                    candles = candles
                )
            }

            val latest = candles.last()
            val prev = candles[candles.size - 2]
            val change = latest.close - prev.close
            val changePct = if (prev.close > 0) (change / prev.close) * 100.0 else 0.0
            val (_, sessionLive) = Formatters.nseSessionStatus()

            val quote = LiveQuote(
                symbol = instrument.symbol,
                exchange = ExchangeCode.BSE,
                companyName = instrument.companyName,
                price = latest.close,
                open = latest.open,
                high = latest.high,
                low = latest.low,
                previousClose = prev.close,
                change = change,
                changePercent = changePct,
                volume = latest.volume,
                timestampLabel = latest.timestampLabel,
                fetchedAtMillis = System.currentTimeMillis(),
                providerName = "Alpha Vantage (BSE Daily)",
                isMarketOpen = sessionLive
            )

            val technicals = TechnicalAnalysisEngine.analyze(candles)
            MarketDataState.VerifiedLive(quote = quote, candles = candles, technicals = technicals)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MarketDataState.Error(e.localizedMessage ?: "Failed to fetch Alpha Vantage feed.")
        }
    }

    suspend fun fetchIndianMarketNews(query: String = "NSE OR BSE OR Nifty OR Sensex"): NewsFeedState =
        withContext(Dispatchers.IO) {
            val newsKey = ApiKeyConfig.newsApiKey
            if (newsKey == null) {
                return@withContext NewsFeedState.MissingApiKey(
                    "Add NEWS_API_KEY (GNews API) in AI Studio Secrets to stream live Indian equity headlines and sentiment."
                )
            }
            try {
                val resp = gNewsApi.searchNews(query = query, apiKey = newsKey)
                if (!resp.errors.isNullOrEmpty()) {
                    return@withContext NewsFeedState.Error(resp.errors.joinToString())
                }
                val articles = resp.articles.orEmpty().mapNotNull { dto ->
                    val title = dto.title?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val desc = dto.description.orEmpty()
                    val sentiment = inferHeadlineSentiment("$title $desc")
                    MarketNewsItem(
                        title = title,
                        description = desc,
                        sourceName = dto.source?.name ?: "Financial News",
                        publishedAt = dto.publishedAt ?: "",
                        url = dto.url.orEmpty(),
                        sentimentTag = sentiment
                    )
                }
                NewsFeedState.Loaded(articles)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                NewsFeedState.Error(e.localizedMessage ?: "Failed to fetch financial news.")
            }
        }

    private fun inferHeadlineSentiment(text: String): String {
        val lower = text.lowercase()
        val bullWords = listOf("surge", "rally", "gain", "profit", "beat", "upgrade", "record high", "bullish", "growth")
        val bearWords = listOf("drop", "fall", "slump", "loss", "miss", "downgrade", "crash", "bearish", "decline", "warn")
        val bullCount = bullWords.count { it in lower }
        val bearCount = bearWords.count { it in lower }
        return when {
            bullCount > bearCount -> "POSITIVE"
            bearCount > bullCount -> "NEGATIVE"
            else -> "NEUTRAL"
        }
    }

    private fun parseDateMillis(raw: String): Long {
        val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd")
        for (p in patterns) {
            try {
                val fmt = SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("Asia/Kolkata")
                }
                val parsed = fmt.parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }
}
