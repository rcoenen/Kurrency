package com.kurrency.app.data

import com.kurrency.app.model.CurrencyCatalog
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class RateSource(val id: String, val label: String, val subtitle: String) {
    AUTO("auto", "Auto (Recommended)", "Open ER-API + Coinbase live & fallback"),
    OPEN_ER_API("open_er_api", "Open ER-API", "ExchangeRate-API • 160+ fiat currencies"),
    COINBASE("coinbase", "Coinbase", "Live fiat + crypto exchange rates"),
    FRANKFURTER("frankfurter", "Frankfurter (ECB)", "Official European Central Bank rates");

    companion object {
        fun fromId(id: String?): RateSource =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

data class SeedSnapshot(
    val timestampMs: Long,
    val rates: Map<String, Double>
)

data class PersistedState(
    val activeCurrencies: List<String> = CurrencyCatalog.DEFAULT_CURRENCIES,
    val activeIndex: Int = 0,
    val activeInput: String = "1",
    val rates: Map<String, Double> = mapOf("USD" to 1.0),
    val ratesTimestampMs: Long = 0L,
    val ownRates: Map<String, Double> = emptyMap(),
    val favorites: Set<String> = emptySet(),
    val selectedSource: RateSource = RateSource.AUTO,
    val soundEnabled: Boolean = true
)

class AppStateStore(
    private val stateFile: File,
    private val seedJsonProvider: () -> String?
) {
    fun load(): PersistedState {
        val seed = parseSeed(seedJsonProvider())
        val saved = readSavedState()

        if (saved == null) {
            return PersistedState(
                rates = seed?.rates ?: mapOf("USD" to 1.0),
                ratesTimestampMs = seed?.timestampMs ?: 0L
            )
        }

        // If bundled seed is newer than saved cache (or saved rates are empty), upgrade rates from seed.
        return if (seed != null && (saved.rates.isEmpty() || seed.timestampMs > saved.ratesTimestampMs)) {
            saved.copy(
                rates = seed.rates,
                ratesTimestampMs = seed.timestampMs
            )
        } else {
            saved
        }
    }

    @Synchronized
    fun save(state: PersistedState) {
        try {
            val parent = stateFile.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }
            val tmpFile = File(parent, "${stateFile.name}.tmp")
            tmpFile.writeText(serialize(state), Charsets.UTF_8)
            if (!tmpFile.renameTo(stateFile)) {
                // Fallback on filesystems where renameTo fails over an existing file.
                stateFile.writeText(tmpFile.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmpFile.delete()
            }
        } catch (_: Exception) {
            // Keep app resilient if disk is full or unavailable.
        }
    }

    private fun readSavedState(): PersistedState? {
        if (!stateFile.exists()) return null
        return try {
            deserialize(stateFile.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun parseSeed(json: String?): SeedSnapshot? {
            if (json.isNullOrBlank()) return null
            return try {
                val root = JSONObject(json)
                val tsSec = root.optLong("timestamp", 0L)
                val ratesObj = root.optJSONObject("rates") ?: return null
                val map = LinkedHashMap<String, Double>()
                val keys = ratesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next().uppercase()
                    val v = ratesObj.optDouble(key, Double.NaN)
                    if (v.isFinite() && v > 0.0) {
                        map[key] = v
                    }
                }
                if (!map.containsKey("USD")) map["USD"] = 1.0
                SeedSnapshot(timestampMs = tsSec * 1000L, rates = map)
            } catch (_: Exception) {
                null
            }
        }

        fun serialize(state: PersistedState): String {
            val obj = JSONObject()
            obj.put("activeCurrencies", JSONArray(state.activeCurrencies))
            obj.put("activeIndex", state.activeIndex)
            obj.put("activeInput", state.activeInput)
            obj.put("ratesTimestampMs", state.ratesTimestampMs)
            obj.put("selectedSource", state.selectedSource.id)
            obj.put("soundEnabled", state.soundEnabled)

            val ratesObj = JSONObject()
            for ((k, v) in state.rates) {
                if (v.isFinite() && v > 0.0) ratesObj.put(k, v)
            }
            obj.put("rates", ratesObj)

            val ownObj = JSONObject()
            for ((k, v) in state.ownRates) {
                if (v.isFinite() && v > 0.0) ownObj.put(k, v)
            }
            obj.put("ownRates", ownObj)

            obj.put("favorites", JSONArray(state.favorites.toList()))
            return obj.toString()
        }

        fun deserialize(json: String): PersistedState {
            val obj = JSONObject(json)
            val currenciesArr = obj.optJSONArray("activeCurrencies")
            val activeCurrencies = mutableListOf<String>()
            if (currenciesArr != null) {
                for (i in 0 until currenciesArr.length()) {
                    val code = currenciesArr.optString(i).trim().uppercase()
                    if (code.isNotEmpty()) activeCurrencies.add(code)
                }
            }
            val finalCurrencies = activeCurrencies.ifEmpty { CurrencyCatalog.DEFAULT_CURRENCIES }
            val activeIndex = obj.optInt("activeIndex", 0).coerceIn(0, finalCurrencies.lastIndex)
            val activeInput = obj.optString("activeInput", "1").ifEmpty { "0" }
            val ratesTimestampMs = obj.optLong("ratesTimestampMs", 0L)
            val selectedSource = RateSource.fromId(obj.optString("selectedSource"))
            val soundEnabled = obj.optBoolean("soundEnabled", true)

            val rates = LinkedHashMap<String, Double>()
            obj.optJSONObject("rates")?.let { ratesObj ->
                val keys = ratesObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next().uppercase()
                    val v = ratesObj.optDouble(k, Double.NaN)
                    if (v.isFinite() && v > 0.0) rates[k] = v
                }
            }

            val ownRates = LinkedHashMap<String, Double>()
            obj.optJSONObject("ownRates")?.let { ownObj ->
                val keys = ownObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next().uppercase()
                    val v = ownObj.optDouble(k, Double.NaN)
                    if (v.isFinite() && v > 0.0) ownRates[k] = v
                }
            }

            val favorites = LinkedHashSet<String>()
            obj.optJSONArray("favorites")?.let { favArr ->
                for (i in 0 until favArr.length()) {
                    val code = favArr.optString(i).trim().uppercase()
                    if (code.isNotEmpty()) favorites.add(code)
                }
            }

            return PersistedState(
                activeCurrencies = finalCurrencies,
                activeIndex = activeIndex,
                activeInput = activeInput,
                rates = rates,
                ratesTimestampMs = ratesTimestampMs,
                ownRates = ownRates,
                favorites = favorites,
                selectedSource = selectedSource,
                soundEnabled = soundEnabled
            )
        }
    }
}
