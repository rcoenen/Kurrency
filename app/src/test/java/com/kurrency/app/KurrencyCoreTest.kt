package com.kurrency.app

import com.kurrency.app.data.AppStateStore
import com.kurrency.app.data.FreshnessBucket
import com.kurrency.app.data.PersistedState
import com.kurrency.app.data.RateSource
import com.kurrency.app.data.RatesFetcher
import com.kurrency.app.data.RatesRepository
import com.kurrency.app.engine.ConverterEngine
import com.kurrency.app.engine.KeypadKey
import com.kurrency.app.model.CurrencyCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Calendar
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit

class KurrencyCoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val sampleSeedJson = """
        {
          "timestamp": 1700000000,
          "rates": { "USD": 1.0, "EUR": 0.9, "GBP": 0.8, "JPY": 150.0, "BTC": 0.00001 }
        }
    """.trimIndent()

    // --- Task 2.1: CurrencyCatalog ---

    @Test
    fun catalogResolvesAllDefaultsAndSearch() {
        for (code in CurrencyCatalog.DEFAULT_CURRENCIES) {
            val info = CurrencyCatalog.get(code)
            assertEquals(code, info.code)
            assertTrue(info.name.isNotBlank())
            assertTrue(info.flag.isNotBlank())
        }
        assertTrue(CurrencyCatalog.search("euro").any { it.code == "EUR" })
        assertTrue(CurrencyCatalog.search("btc").any { it.code == "BTC" })
        assertTrue(CurrencyCatalog.search("zzzzzz").isEmpty())
    }

    // --- Task 2.2: AppStateStore ---

    @Test
    fun stateStoreSeedsOfflineAndPersistsAtomically() {
        val file = File(tempFolder.root, "kurrency_state.json")
        val store = AppStateStore(file) { sampleSeedJson }

        // Cold start without saved file uses bundled seed
        val initial = store.load()
        assertEquals(CurrencyCatalog.DEFAULT_CURRENCIES, initial.activeCurrencies)
        assertEquals(0.9, initial.rates["EUR"]!!, 1e-6)
        assertEquals(1700000000_000L, initial.ratesTimestampMs)

        // Save modified state & reload
        val updated = initial.copy(
            activeCurrencies = listOf("EUR", "USD", "BTC"),
            activeIndex = 1,
            activeInput = "42.5",
            ownRates = mapOf("EUR" to 0.85),
            favorites = setOf("EUR", "JPY"),
            selectedSource = RateSource.COINBASE,
            soundEnabled = false,
            ratesTimestampMs = 1750000000_000L
        )
        store.save(updated)
        assertTrue(file.exists())
        assertFalse(File(tempFolder.root, "kurrency_state.json.tmp").exists())

        val reloaded = store.load()
        assertEquals(listOf("EUR", "USD", "BTC"), reloaded.activeCurrencies)
        assertEquals(1, reloaded.activeIndex)
        assertEquals("42.5", reloaded.activeInput)
        assertEquals(0.85, reloaded.ownRates["EUR"]!!, 1e-6)
        assertEquals(setOf("EUR", "JPY"), reloaded.favorites)
        assertEquals(RateSource.COINBASE, reloaded.selectedSource)
        assertFalse(reloaded.soundEnabled)

        // Corrupt file gracefully falls back to bundled seed
        file.writeText("{not valid json")
        val recovered = store.load()
        assertEquals(0.9, recovered.rates["EUR"]!!, 1e-6)
    }

    // --- Task 3.1: RatesFetcher ---

    @Test
    fun fetcherParsesAllThreePublicFormatsAndFallsBack() {
        val openErJson = """{"result":"success","rates":{"USD":1,"EUR":0.92,"THB":34.5}}"""
        val coinbaseJson = """{"data":{"currency":"USD","rates":{"EUR":"0.91","BTC":"0.0000105"}}}"""
        val frankfurterJson = """{"amount":1.0,"base":"USD","date":"2026-12-10","rates":{"EUR":0.9212,"GBP":0.768}}"""

        val erParsed = RatesFetcher.parseOpenErApi(openErJson)
        assertEquals(0.92, erParsed["EUR"]!!, 1e-6)
        assertEquals(34.5, erParsed["THB"]!!, 1e-6)

        val cbParsed = RatesFetcher.parseCoinbase(coinbaseJson)
        assertEquals(0.0000105, cbParsed["BTC"]!!, 1e-9)

        val ecbParsed = RatesFetcher.parseFrankfurter(frankfurterJson)
        assertEquals(1.0, ecbParsed["USD"]!!, 1e-6)
        assertEquals(0.768, ecbParsed["GBP"]!!, 1e-6)

        // Auto mode merges Open ER-API fiat + Coinbase crypto
        val autoFetcher = RatesFetcher { url, _ ->
            when {
                url.contains("open.er-api.com") -> openErJson
                url.contains("coinbase.com") -> coinbaseJson
                else -> frankfurterJson
            }
        }
        val autoRes = autoFetcher.fetch(RateSource.AUTO, nowMs = 1_000_000L)
        assertEquals(34.5, autoRes.rates["THB"]!!, 1e-6)
        assertEquals(0.0000105, autoRes.rates["BTC"]!!, 1e-9)

        // Fallback to Frankfurter when both ER-API and Coinbase fail
        val fallbackFetcher = RatesFetcher { url, _ ->
            if (url.contains("frankfurter.dev")) frankfurterJson else throw RuntimeException("offline")
        }
        val fbRes = fallbackFetcher.fetch(RateSource.AUTO, nowMs = 2_000_000L)
        assertEquals(RateSource.FRANKFURTER, fbRes.sourceUsed)
        assertEquals(0.768, fbRes.rates["GBP"]!!, 1e-6)
    }

    // --- Task 3.2: RatesRepository freshness & offline preservation ---

    @Test
    fun repositoryComputesFreshnessAndPreservesCacheOffline() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis

        assertEquals(FreshnessBucket.JUST_NOW, RatesRepository.computeFreshness(now - 10 * 60_000L, now).bucket)
        assertTrue(RatesRepository.computeFreshness(now - 10 * 60_000L, now).isFresh)

        val threeHours = RatesRepository.computeFreshness(now - 3 * 3_600_000L, now)
        assertEquals(FreshnessBucket.HOURS_AGO, threeHours.bucket)
        assertEquals(3, threeHours.count)
        assertTrue(threeHours.isFresh)

        val yesterday = RatesRepository.computeFreshness(now - 24 * 3_600_000L, now)
        assertEquals(FreshnessBucket.YESTERDAY, yesterday.bucket)
        assertFalse(yesterday.isFresh)

        val fourDays = RatesRepository.computeFreshness(now - 4 * 86_400_000L, now)
        assertEquals(FreshnessBucket.DAYS_AGO, fourDays.bucket)
        assertEquals(4, fourDays.count)
        assertFalse(fourDays.isFresh)

        // Offline refresh preserves seed rates
        val file = File(tempFolder.root, "repo_state.json")
        val store = AppStateStore(file) { sampleSeedJson }
        val failingFetcher = RatesFetcher { _, _ -> throw RuntimeException("no network") }
        val repo = RatesRepository(
            store = store,
            fetcher = failingFetcher,
            executor = DirectExecutor,
            mainDispatcher = { it() },
            clock = { now }
        )
        var finishedSuccess: Boolean? = null
        repo.refreshAsync(force = true, minFeedbackMs = 0L) { success, _ ->
            finishedSuccess = success
        }
        assertEquals(false, finishedSuccess)
        assertTrue(repo.lastRefreshOffline)
        assertEquals(0.9, repo.state.rates["EUR"]!!, 1e-6)
    }

    // --- Task 4.1: ConverterEngine ---

    @Test
    fun converterEngineHandlesLiveConversionArithmeticSwapAndOwnRates() {
        val engine = ConverterEngine(
            initialCurrencies = listOf("USD", "EUR", "GBP"),
            initialActiveIndex = 0,
            initialInput = "0",
            rates = mapOf("USD" to 1.0, "EUR" to 0.9, "GBP" to 0.8),
            ownRates = emptyMap()
        )

        // Enter 100
        engine.onKeyPress(KeypadKey.ONE)
        engine.onKeyPress(KeypadKey.ZERO)
        engine.onKeyPress(KeypadKey.ZERO)
        var rows = engine.buildRows()
        assertEquals("100", rows[0].displayValue)
        assertEquals("90", rows[1].displayValue)
        assertEquals("80", rows[2].displayValue)

        // Arithmetic: 100 + 50 = 150
        engine.onKeyPress(KeypadKey.PLUS)
        engine.onKeyPress(KeypadKey.FIVE)
        engine.onKeyPress(KeypadKey.ZERO)
        engine.onKeyPress(KeypadKey.EQUALS)
        rows = engine.buildRows()
        assertEquals("150", rows[0].displayValue)
        assertEquals("135", rows[1].displayValue)

        // Percentage: 150 + 10% = 165
        engine.onKeyPress(KeypadKey.PLUS)
        engine.onKeyPress(KeypadKey.ONE)
        engine.onKeyPress(KeypadKey.ZERO)
        engine.onKeyPress(KeypadKey.PERCENT)
        engine.onKeyPress(KeypadKey.EQUALS)
        assertEquals("165", engine.buildRows()[0].displayValue)

        // Own rate override takes precedence over market rate
        engine.updateOwnRates(mapOf("EUR" to 1.0))
        rows = engine.buildRows()
        assertTrue(rows[1].hasOwnRate)
        assertEquals("165", rows[1].displayValue)

        // Top pair swap
        engine.onKeyPress(KeypadKey.SWAP)
        assertEquals(listOf("EUR", "USD", "GBP"), engine.getCurrencies())

        // Clear & Backspace
        engine.onKeyPress(KeypadKey.CLEAR)
        assertEquals("0", engine.activeInput)
        engine.onKeyPress(KeypadKey.SEVEN)
        engine.onKeyPress(KeypadKey.EIGHT)
        engine.onKeyPress(KeypadKey.BACKSPACE)
        assertEquals("7", engine.activeInput)
        assertNotNull(ConverterEngine.parseNumeric("1,234.56"))
    }

    private object DirectExecutor : AbstractExecutorService() {
        override fun shutdown() {}
        override fun shutdownNow(): MutableList<Runnable> = mutableListOf()
        override fun isShutdown(): Boolean = false
        override fun isTerminated(): Boolean = false
        override fun awaitTermination(timeout: Long, unit: TimeUnit): Boolean = true
        override fun execute(command: Runnable) = command.run()
    }
}
