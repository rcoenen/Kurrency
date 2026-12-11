package com.kurrency.app.data

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class FetchResult(
    val rates: Map<String, Double>,
    val timestampMs: Long,
    val sourceUsed: RateSource
)

class RatesFetcher(
    private val httpGet: (String, Int) -> String = ::defaultHttpGet
) {
    companion object {
        const val TIMEOUT_MS = 5000
        const val URL_OPEN_ER_API = "https://open.er-api.com/v6/latest/USD"
        const val URL_COINBASE = "https://api.coinbase.com/v2/exchange-rates?currency=USD"
        const val URL_FRANKFURTER = "https://api.frankfurter.dev/v1/latest?base=USD"

        fun urlFor(source: RateSource): String = when (source) {
            RateSource.AUTO, RateSource.OPEN_ER_API -> URL_OPEN_ER_API
            RateSource.COINBASE -> URL_COINBASE
            RateSource.FRANKFURTER -> URL_FRANKFURTER
        }

        fun defaultHttpGet(urlString: String, timeoutMs: Int): String {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Kurrency-Android/1.0")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw RuntimeException("HTTP $code from $urlString")
                }
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    return reader.readText()
                }
            } finally {
                conn.disconnect()
            }
        }

        fun parseOpenErApi(json: String, nowMs: Long = System.currentTimeMillis()): Map<String, Double> {
            val root = JSONObject(json)
            if (root.optString("result") != "success") {
                throw IllegalArgumentException("Open ER-API returned non-success result")
            }
            val ratesObj = root.getJSONObject("rates")
            return parseNumericMap(ratesObj)
        }

        fun parseCoinbase(json: String): Map<String, Double> {
            val root = JSONObject(json)
            val data = root.getJSONObject("data")
            val ratesObj = data.getJSONObject("rates")
            val result = LinkedHashMap<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next().uppercase()
                val raw = ratesObj.optString(k, "")
                val v = raw.toDoubleOrNull()
                if (v != null && v.isFinite() && v > 0.0) {
                    result[k] = v
                }
            }
            result["USD"] = 1.0
            if (result.size <= 1) throw IllegalArgumentException("Coinbase returned empty rates")
            return result
        }

        fun parseFrankfurter(json: String): Map<String, Double> {
            val root = JSONObject(json)
            val ratesObj = root.getJSONObject("rates")
            return parseNumericMap(ratesObj)
        }

        private fun parseNumericMap(ratesObj: JSONObject): Map<String, Double> {
            val result = LinkedHashMap<String, Double>()
            val keys = ratesObj.keys()
            while (keys.hasNext()) {
                val k = keys.next().uppercase()
                val v = ratesObj.optDouble(k, Double.NaN)
                if (v.isFinite() && v > 0.0) {
                    result[k] = v
                }
            }
            result["USD"] = 1.0
            if (result.size <= 1) throw IllegalArgumentException("Rates payload was empty")
            return result
        }
    }

    fun fetch(source: RateSource, nowMs: Long = System.currentTimeMillis()): FetchResult {
        return when (source) {
            RateSource.AUTO -> fetchAuto(nowMs)
            RateSource.OPEN_ER_API -> fetchWithFallback(
                listOf(RateSource.OPEN_ER_API, RateSource.COINBASE, RateSource.FRANKFURTER),
                nowMs
            )
            RateSource.COINBASE -> fetchWithFallback(
                listOf(RateSource.COINBASE, RateSource.OPEN_ER_API, RateSource.FRANKFURTER),
                nowMs
            )
            RateSource.FRANKFURTER -> fetchWithFallback(
                listOf(RateSource.FRANKFURTER, RateSource.OPEN_ER_API, RateSource.COINBASE),
                nowMs
            )
        }
    }

    private fun fetchAuto(nowMs: Long): FetchResult {
        val merged = LinkedHashMap<String, Double>()
        var primarySuccess = false
        var coinbaseSuccess = false

        try {
            merged.putAll(parseOpenErApi(httpGet(URL_OPEN_ER_API, TIMEOUT_MS), nowMs))
            primarySuccess = true
        } catch (_: Exception) {
        }

        try {
            val cbRates = parseCoinbase(httpGet(URL_COINBASE, TIMEOUT_MS))
            // Overlay Coinbase rates so crypto + live major pairs stay fresh while preserving all 160+ fiat from ER-API.
            for ((k, v) in cbRates) {
                if (!primarySuccess || !merged.containsKey(k)) {
                    merged[k] = v
                }
            }
            coinbaseSuccess = true
        } catch (_: Exception) {
        }

        if (primarySuccess || coinbaseSuccess) {
            merged["USD"] = 1.0
            val used = if (primarySuccess) RateSource.OPEN_ER_API else RateSource.COINBASE
            return FetchResult(merged, nowMs, used)
        }

        // Final institutional fallback: Frankfurter (ECB)
        val ecbRates = parseFrankfurter(httpGet(URL_FRANKFURTER, TIMEOUT_MS))
        return FetchResult(ecbRates, nowMs, RateSource.FRANKFURTER)
    }

    private fun fetchWithFallback(order: List<RateSource>, nowMs: Long): FetchResult {
        var lastError: Exception? = null
        for (candidate in order) {
            try {
                val rates = when (candidate) {
                    RateSource.OPEN_ER_API, RateSource.AUTO ->
                        parseOpenErApi(httpGet(URL_OPEN_ER_API, TIMEOUT_MS), nowMs)
                    RateSource.COINBASE ->
                        parseCoinbase(httpGet(URL_COINBASE, TIMEOUT_MS))
                    RateSource.FRANKFURTER ->
                        parseFrankfurter(httpGet(URL_FRANKFURTER, TIMEOUT_MS))
                }
                return FetchResult(rates, nowMs, candidate)
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: RuntimeException("All rate sources failed")
    }

    fun ping(source: RateSource): Long? {
        val target = if (source == RateSource.AUTO) RateSource.OPEN_ER_API else source
        val start = System.currentTimeMillis()
        return try {
            httpGet(urlFor(target), TIMEOUT_MS)
            (System.currentTimeMillis() - start).coerceAtLeast(1L)
        } catch (_: Exception) {
            null
        }
    }
}
