package com.kurrency.app.data

import java.util.Calendar
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

enum class FreshnessBucket {
    JUST_NOW,
    HOURS_AGO,
    YESTERDAY,
    DAYS_AGO
}

data class FreshnessStatus(
    val bucket: FreshnessBucket,
    val count: Int,
    val isFresh: Boolean
)

class RatesRepository(
    private val store: AppStateStore,
    private val fetcher: RatesFetcher = RatesFetcher(),
    private val executor: ExecutorService = Executors.newSingleThreadExecutor(),
    private val mainDispatcher: ((() -> Unit) -> Unit) = { it() },
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val AUTO_REFRESH_THRESHOLD_MS = 60L * 60L * 1000L // 1 hour

        fun computeFreshness(updatedAtMs: Long, nowMs: Long): FreshnessStatus {
            if (updatedAtMs <= 0L) {
                return FreshnessStatus(FreshnessBucket.DAYS_AGO, 1, isFresh = false)
            }
            val updatedCal = Calendar.getInstance().apply { timeInMillis = updatedAtMs }
            val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }

            val sameDay = updatedCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                updatedCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)

            if (sameDay) {
                val diffHours = ((nowMs - updatedAtMs).coerceAtLeast(0L) / 3_600_000L).toInt()
                return if (diffHours < 1) {
                    FreshnessStatus(FreshnessBucket.JUST_NOW, 0, isFresh = true)
                } else {
                    FreshnessStatus(FreshnessBucket.HOURS_AGO, diffHours, isFresh = true)
                }
            }

            // Compute calendar-day difference at midnight
            val startUpdated = Calendar.getInstance().apply {
                timeInMillis = updatedAtMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val startNow = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val days = ((startNow - startUpdated) / 86_400_000L).toInt().coerceAtLeast(1)
            return if (days == 1) {
                FreshnessStatus(FreshnessBucket.YESTERDAY, 1, isFresh = false)
            } else {
                FreshnessStatus(FreshnessBucket.DAYS_AGO, days, isFresh = false)
            }
        }
    }

    @Volatile
    var state: PersistedState = store.load()
        private set

    @Volatile
    var lastRefreshOffline: Boolean = false
        private set

    private val isRefreshing = AtomicBoolean(false)

    fun shouldAutoRefresh(nowMs: Long = clock()): Boolean {
        val age = nowMs - state.ratesTimestampMs
        return state.ratesTimestampMs <= 0L || age >= AUTO_REFRESH_THRESHOLD_MS
    }

    fun updateState(transform: (PersistedState) -> PersistedState) {
        val next = transform(state)
        state = next
        executor.execute { store.save(next) }
    }

    fun saveNow() {
        val snapshot = state
        store.save(snapshot)
    }

    fun refreshAsync(
        force: Boolean,
        minFeedbackMs: Long = if (force) 350L else 0L,
        onStarted: () -> Unit = {},
        onFinished: (success: Boolean, updatedState: PersistedState) -> Unit = { _, _ -> }
    ) {
        if (!force && !shouldAutoRefresh()) return
        if (!isRefreshing.compareAndSet(false, true)) return

        mainDispatcher { onStarted() }

        executor.execute {
            val startMs = clock()
            var success = false
            try {
                val result = fetcher.fetch(state.selectedSource, clock())
                val mergedRates = LinkedHashMap(state.rates)
                mergedRates.putAll(result.rates)
                val next = state.copy(
                    rates = mergedRates,
                    ratesTimestampMs = result.timestampMs
                )
                state = next
                store.save(next)
                lastRefreshOffline = false
                success = true
            } catch (_: Exception) {
                lastRefreshOffline = true
                success = false
            } finally {
                val elapsed = clock() - startMs
                if (minFeedbackMs > elapsed) {
                    try {
                        Thread.sleep(minFeedbackMs - elapsed)
                    } catch (_: InterruptedException) {
                    }
                }
                isRefreshing.set(false)
                val finalState = state
                mainDispatcher { onFinished(success, finalState) }
            }
        }
    }

    fun pingAllSourcesAsync(onResult: (Map<RateSource, Long?>) -> Unit) {
        executor.execute {
            val results = LinkedHashMap<RateSource, Long?>()
            for (src in listOf(RateSource.OPEN_ER_API, RateSource.COINBASE, RateSource.FRANKFURTER)) {
                results[src] = fetcher.ping(src)
            }
            mainDispatcher { onResult(results) }
        }
    }

    fun shutdown() {
        executor.shutdown()
    }
}
