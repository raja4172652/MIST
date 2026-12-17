package com.example.data.model

data class NseBseInstrument(
    val symbol: String,
    val exchange: ExchangeCode,
    val companyName: String,
    val sector: String,
    val bseCode: String = "",
    val isIndex: Boolean = false
) {
    val key: String get() = "${symbol}_${exchange.name}"
}

object IndianMarketCatalog {
    val instruments: List<NseBseInstrument> = listOf(
        NseBseInstrument("NIFTY", ExchangeCode.NSE, "NIFTY 50 Index", "Index", isIndex = true),
        NseBseInstrument("SENSEX", ExchangeCode.BSE, "S&P BSE SENSEX", "Index", bseCode = "1", isIndex = true),
        NseBseInstrument("RELIANCE", ExchangeCode.NSE, "Reliance Industries Ltd", "Energy & Telecom", "500325"),
        NseBseInstrument("TCS", ExchangeCode.NSE, "Tata Consultancy Services", "IT Services", "532540"),
        NseBseInstrument("INFY", ExchangeCode.NSE, "Infosys Limited", "IT Services", "500209"),
        NseBseInstrument("HDFCBANK", ExchangeCode.NSE, "HDFC Bank Limited", "Banking", "500180"),
        NseBseInstrument("ICICIBANK", ExchangeCode.NSE, "ICICI Bank Limited", "Banking", "532174"),
        NseBseInstrument("SBIN", ExchangeCode.NSE, "State Bank of India", "Banking", "500112"),
        NseBseInstrument("BHARTIARTL", ExchangeCode.NSE, "Bharti Airtel Limited", "Telecom", "532454"),
        NseBseInstrument("ITC", ExchangeCode.NSE, "ITC Limited", "FMCG", "500875"),
        NseBseInstrument("LT", ExchangeCode.NSE, "Larsen & Toubro Ltd", "Infrastructure", "500510"),
        NseBseInstrument("TATAMOTORS", ExchangeCode.NSE, "Tata Motors Limited", "Automobiles", "500570"),
        NseBseInstrument("SUNPHARMA", ExchangeCode.NSE, "Sun Pharmaceutical Ind", "Healthcare", "524715"),
        NseBseInstrument("BAJFINANCE", ExchangeCode.NSE, "Bajaj Finance Limited", "Financials", "500034"),
        NseBseInstrument("MARUTI", ExchangeCode.NSE, "Maruti Suzuki India Ltd", "Automobiles", "532500"),
        NseBseInstrument("AXISBANK", ExchangeCode.NSE, "Axis Bank Limited", "Banking", "532215"),
        NseBseInstrument("WIPRO", ExchangeCode.NSE, "Wipro Limited", "IT Services", "507685"),
        NseBseInstrument("TITAN", ExchangeCode.NSE, "Titan Company Limited", "Consumer", "500114"),
        NseBseInstrument("RELIANCE", ExchangeCode.BSE, "Reliance Industries (BSE)", "Energy & Telecom", "500325"),
        NseBseInstrument("INFY", ExchangeCode.BSE, "Infosys Limited (BSE)", "IT Services", "500209")
    )

    val defaultWatchlist: List<NseBseInstrument> = instruments.subList(2, 8)
}

enum class Timeframe(val label: String, val twelveDataInterval: String, val outputSize: Int) {
    M5("5m", "5min", 90),
    M15("15m", "15min", 90),
    H1("1h", "1h", 90),
    D1("1D", "1day", 120),
    W1("1W", "1week", 90)
}

data class OhlcvCandle(
    val timestampLabel: String,
    val epochMillis: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

data class LiveQuote(
    val symbol: String,
    val exchange: ExchangeCode,
    val companyName: String,
    val price: Double,
    val open: Double,
    val high: Double,
    val low: Double,
    val previousClose: Double,
    val change: Double,
    val changePercent: Double,
    val volume: Long,
    val timestampLabel: String,
    val fetchedAtMillis: Long,
    val providerName: String,
    val isMarketOpen: Boolean
)

sealed interface MarketDataState {
    data class MissingApiKey(val missingKeys: List<String>, val reason: String) : MarketDataState
    data object Loading : MarketDataState
    data class Error(val message: String, val canRetry: Boolean = true) : MarketDataState
    data class StaleWarning(
        val reason: String,
        val quote: LiveQuote?,
        val candles: List<OhlcvCandle>
    ) : MarketDataState
    data class VerifiedLive(
        val quote: LiveQuote,
        val candles: List<OhlcvCandle>,
        val technicals: TechnicalSnapshot
    ) : MarketDataState
}

data class MarketNewsItem(
    val title: String,
    val description: String,
    val sourceName: String,
    val publishedAt: String,
    val url: String,
    val sentimentTag: String = "NEUTRAL"
)

sealed interface NewsFeedState {
    data class MissingApiKey(val reason: String) : NewsFeedState
    data object Loading : NewsFeedState
    data class Error(val message: String) : NewsFeedState
    data class Loaded(val articles: List<MarketNewsItem>) : NewsFeedState
}

data class EconomicEvent(
    val dateLabel: String,
    val title: String,
    val category: String,
    val impact: String,
    val description: String
)
