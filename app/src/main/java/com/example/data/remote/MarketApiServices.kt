package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

object ApiKeyConfig {
    private fun isRealKey(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        val trimmed = value.trim()
        return !trimmed.startsWith("MY_") && !trimmed.contains("DEFAULT_VALUE")
    }

    val twelveDataKey: String?
        get() = BuildConfig.TWELVE_DATA_API_KEY.takeIf { isRealKey(it) }

    val alphaVantageKey: String?
        get() = BuildConfig.ALPHA_VANTAGE_API_KEY.takeIf { isRealKey(it) }

    val newsApiKey: String?
        get() = BuildConfig.NEWS_API_KEY.takeIf { isRealKey(it) }

    fun hasAnyMarketDataKey(): Boolean = twelveDataKey != null || alphaVantageKey != null

    fun missingMarketKeysList(): List<String> = buildList {
        if (twelveDataKey == null) add("TWELVE_DATA_API_KEY")
        if (alphaVantageKey == null) add("ALPHA_VANTAGE_API_KEY")
    }
}

@JsonClass(generateAdapter = true)
data class TwelveDataQuoteResponse(
    val symbol: String? = null,
    val name: String? = null,
    val exchange: String? = null,
    val datetime: String? = null,
    val open: String? = null,
    val high: String? = null,
    val low: String? = null,
    val close: String? = null,
    @Json(name = "previous_close") val previousClose: String? = null,
    val change: String? = null,
    @Json(name = "percent_change") val percentChange: String? = null,
    val volume: String? = null,
    @Json(name = "is_market_open") val isMarketOpen: Boolean? = null,
    val status: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class TwelveDataCandleDto(
    val datetime: String = "",
    val open: String = "",
    val high: String = "",
    val low: String = "",
    val close: String = "",
    val volume: String? = null
)

@JsonClass(generateAdapter = true)
data class TwelveDataTimeSeriesResponse(
    val values: List<TwelveDataCandleDto>? = null,
    val status: String? = null,
    val message: String? = null
)

interface TwelveDataApi {
    @GET("quote")
    suspend fun getQuote(
        @Query("symbol") symbol: String,
        @Query("exchange") exchange: String,
        @Query("apikey") apiKey: String
    ): TwelveDataQuoteResponse

    @GET("time_series")
    suspend fun getTimeSeries(
        @Query("symbol") symbol: String,
        @Query("exchange") exchange: String,
        @Query("interval") interval: String,
        @Query("outputsize") outputSize: Int,
        @Query("apikey") apiKey: String
    ): TwelveDataTimeSeriesResponse
}

@JsonClass(generateAdapter = true)
data class AlphaVantageGlobalQuoteResponse(
    @Json(name = "Global Quote") val globalQuote: Map<String, String>? = null,
    @Json(name = "Error Message") val errorMessage: String? = null,
    @Json(name = "Note") val note: String? = null,
    @Json(name = "Information") val information: String? = null
)

@JsonClass(generateAdapter = true)
data class AlphaVantageDailyResponse(
    @Json(name = "Time Series (Daily)") val timeSeries: Map<String, Map<String, String>>? = null,
    @Json(name = "Error Message") val errorMessage: String? = null,
    @Json(name = "Note") val note: String? = null,
    @Json(name = "Information") val information: String? = null
)

interface AlphaVantageApi {
    @GET("query")
    suspend fun getGlobalQuote(
        @Query("function") function: String = "GLOBAL_QUOTE",
        @Query("symbol") symbol: String,
        @Query("apikey") apiKey: String
    ): AlphaVantageGlobalQuoteResponse

    @GET("query")
    suspend fun getDailyTimeSeries(
        @Query("function") function: String = "TIME_SERIES_DAILY",
        @Query("symbol") symbol: String,
        @Query("outputsize") outputSize: String = "compact",
        @Query("apikey") apiKey: String
    ): AlphaVantageDailyResponse
}

@JsonClass(generateAdapter = true)
data class GNewsSourceDto(val name: String? = null)

@JsonClass(generateAdapter = true)
data class GNewsArticleDto(
    val title: String? = null,
    val description: String? = null,
    val url: String? = null,
    val publishedAt: String? = null,
    val source: GNewsSourceDto? = null
)

@JsonClass(generateAdapter = true)
data class GNewsResponse(
    val articles: List<GNewsArticleDto>? = null,
    val errors: List<String>? = null
)

interface GNewsApi {
    @GET("search")
    suspend fun searchNews(
        @Query("q") query: String,
        @Query("lang") lang: String = "en",
        @Query("country") country: String = "in",
        @Query("max") max: Int = 12,
        @Query("apikey") apiKey: String
    ): GNewsResponse
}

object NetworkModule {
    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    val twelveDataApi: TwelveDataApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.twelvedata.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(TwelveDataApi::class.java)
    }

    val alphaVantageApi: AlphaVantageApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.alphavantage.co/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(AlphaVantageApi::class.java)
    }

    val gNewsApi: GNewsApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://gnews.io/api/v4/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GNewsApi::class.java)
    }
}
