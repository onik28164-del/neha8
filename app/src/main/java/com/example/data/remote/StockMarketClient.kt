package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class StockQuote(
    val symbol: String,
    val companyName: String,
    val currency: String,
    val exchange: String,
    val currentPrice: Double,
    val previousClose: Double,
    val changeAmount: Double,
    val changePercent: Double,
    val dayHigh: Double,
    val dayLow: Double,
    val chartPoints: List<Double>
)

data class MarketNewsItem(
    val title: String,
    val publisher: String,
    val link: String
)

class StockMarketClient {
    private data class CachedEntry<T>(val data: T, val timestampMs: Long)

    private val cacheTtlMs = 60_000L
    private val quoteCache = ConcurrentHashMap<String, CachedEntry<StockQuote>>()
    private val newsCache = ConcurrentHashMap<String, CachedEntry<List<MarketNewsItem>>>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    suspend fun fetchQuote(symbolQuery: String): Result<StockQuote> = withContext(Dispatchers.IO) {
        val cleanSymbol = symbolQuery.trim().uppercase()
        if (cleanSymbol.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a stock ticker symbol (e.g. AAPL, NVDA, RELIANCE.NS)."))
        }
        val now = System.currentTimeMillis()
        quoteCache[cleanSymbol]?.let { cached ->
            if ((now - cached.timestampMs) < cacheTtlMs) {
                return@withContext Result.success(cached.data)
            }
        }
        try {
            val encoded = URLEncoder.encode(cleanSymbol, "UTF-8")
            val request = Request.Builder()
                .url("https://query1.finance.yahoo.com/v8/finance/chart/$encoded?range=1mo&interval=1d")
                .addHeader("User-Agent", "Mozilla/5.0 (Android 14; Mobile) NehastyleAI/1.0")
                .get()
                .build()

            NetworkResilience.executeGetWithRetry(client, request).use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Market API returned HTTP ${response.code} for $cleanSymbol"))
                }
                val chart = JSONObject(body).optJSONObject("chart")
                val errorObj = chart?.optJSONObject("error")
                if (errorObj != null) {
                    return@withContext Result.failure(IllegalStateException(errorObj.optString("description", "Ticker not found.")))
                }
                val result = chart?.optJSONArray("result")?.optJSONObject(0)
                    ?: return@withContext Result.failure(IllegalStateException("No market data found for $cleanSymbol."))

                val meta = result.getJSONObject("meta")
                val price = meta.optDouble("regularMarketPrice", 0.0)
                val prevClose = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", price))
                val change = price - prevClose
                val pct = if (prevClose > 0.0) (change / prevClose) * 100.0 else 0.0

                val closes = mutableListOf<Double>()
                val quoteObj = result.optJSONObject("indicators")?.optJSONArray("quote")?.optJSONObject(0)
                val closeArr = quoteObj?.optJSONArray("close")
                if (closeArr != null) {
                    for (i in 0 until closeArr.length()) {
                        val v = closeArr.optDouble(i, Double.NaN)
                        if (!v.isNaN() && v > 0.0) closes.add(v)
                    }
                }
                if (closes.isEmpty() && price > 0.0) closes.add(price)

                val quote = StockQuote(
                    symbol = meta.optString("symbol", cleanSymbol),
                    companyName = meta.optString("longName", meta.optString("shortName", cleanSymbol)),
                    currency = meta.optString("currency", "USD"),
                    exchange = meta.optString("fullExchangeName", meta.optString("exchangeName", "Market")),
                    currentPrice = price,
                    previousClose = prevClose,
                    changeAmount = change,
                    changePercent = pct,
                    dayHigh = meta.optDouble("regularMarketDayHigh", price),
                    dayLow = meta.optDouble("regularMarketDayLow", price),
                    chartPoints = closes
                )
                quoteCache[cleanSymbol] = CachedEntry(quote, System.currentTimeMillis())
                Result.success(quote)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "Market API")))
        }
    }

    suspend fun fetchMarketNews(query: String = "stock market technology"): Result<List<MarketNewsItem>> =
        withContext(Dispatchers.IO) {
            val cleanQuery = query.ifBlank { "stock market" }.trim()
            val now = System.currentTimeMillis()
            newsCache[cleanQuery]?.let { cached ->
                if ((now - cached.timestampMs) < cacheTtlMs) {
                    return@withContext Result.success(cached.data)
                }
            }
            try {
                val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
                val request = Request.Builder()
                    .url("https://query1.finance.yahoo.com/v1/finance/search?q=$encoded&quotesCount=0&newsCount=6")
                    .addHeader("User-Agent", "Mozilla/5.0 (Android 14; Mobile) NehastyleAI/1.0")
                    .get()
                    .build()

                NetworkResilience.executeGetWithRetry(client, request).use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("News API HTTP ${response.code}"))
                    }
                    val newsArr = JSONObject(body).optJSONArray("news")
                    val list = mutableListOf<MarketNewsItem>()
                    if (newsArr != null) {
                        for (i in 0 until newsArr.length()) {
                            val item = newsArr.getJSONObject(i)
                            val title = item.optString("title", "")
                            val publisher = item.optString("publisher", "Market Wire")
                            val link = item.optString("link", "")
                            if (title.isNotBlank()) {
                                list.add(MarketNewsItem(title, publisher, link))
                            }
                        }
                    }
                    newsCache[cleanQuery] = CachedEntry(list, System.currentTimeMillis())
                    Result.success(list)
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException(NetworkResilience.toFriendlyErrorMessage(e, "Market News API")))
            }
        }
}
