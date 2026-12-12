package com.kurrency.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.SoundEffectConstants
import android.view.View
import android.view.animation.Animation
import android.view.animation.RotateAnimation
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.kurrency.app.data.AppStateStore
import com.kurrency.app.data.FreshnessBucket
import com.kurrency.app.data.RatesRepository
import com.kurrency.app.databinding.ActivityMainBinding
import com.kurrency.app.engine.ConverterEngine
import com.kurrency.app.engine.CurrencyRowUi
import com.kurrency.app.engine.KeypadKey
import com.kurrency.app.model.CurrencyCatalog
import com.kurrency.app.ui.CurrencyPickerDialog
import com.kurrency.app.ui.FlagIconLoader
import com.kurrency.app.ui.OwnRatesDialog
import com.kurrency.app.ui.SettingsDialog
import com.kurrency.app.update.UpdateCache
import com.kurrency.app.update.UpdateChecker
import com.kurrency.app.update.UpdateStatus
import java.io.File
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: RatesRepository
    private lateinit var engine: ConverterEngine
    private lateinit var updateCache: UpdateCache
    private val updateExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var spinAnim: RotateAnimation? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applySystemBarInsets()
        initCore()
        setupRows()
        setupKeypad()
        setupBottomBar()
        renderAll()
    }

    override fun onStart() {
        super.onStart()
        triggerRefresh(force = false)
        checkUpdateIfStale()
    }

    override fun onPause() {
        super.onPause()
        persistEngineState()
        repository.saveNow()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::repository.isInitialized) {
            repository.shutdown()
        }
        updateExecutor.shutdown()
    }

    private fun applySystemBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun initCore() {
        updateCache = UpdateCache(this)
        val store = AppStateStore(File(filesDir, "kurrency_state.json")) {
            try {
                assets.open("rates_seed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Exception) {
                null
            }
        }
        repository = RatesRepository(
            store = store,
            executor = Executors.newSingleThreadExecutor(),
            mainDispatcher = { block -> mainHandler.post(block) }
        )
        val initial = repository.state
        // Clean 2-currency primary view matching the reference design
        val pair = initial.activeCurrencies.take(2).let {
            if (it.size >= 2) it else CurrencyCatalog.DEFAULT_CURRENCIES
        }
        engine = ConverterEngine(
            initialCurrencies = pair,
            initialActiveIndex = initial.activeIndex.coerceIn(0, 1),
            initialInput = initial.activeInput,
            rates = initial.rates,
            ownRates = initial.ownRates
        )
    }

    private fun setupRows() {
        binding.row0.setOnClickListener {
            engine.selectRow(0)
            persistEngineState()
            renderAll()
        }
        binding.row1.setOnClickListener {
            engine.selectRow(1)
            persistEngineState()
            renderAll()
        }

        binding.selector0.setOnClickListener { openCurrencyPickerFor(0) }
        binding.selector1.setOnClickListener { openCurrencyPickerFor(1) }

        binding.row0.setOnLongClickListener { v ->
            engine.buildRows().getOrNull(0)?.let { showRowContextMenu(v, it) }
            true
        }
        binding.row1.setOnLongClickListener { v ->
            engine.buildRows().getOrNull(1)?.let { showRowContextMenu(v, it) }
            true
        }
    }

    private fun openCurrencyPickerFor(index: Int) {
        CurrencyPickerDialog(
            context = this,
            title = getString(R.string.currencies),
            initialFavorites = repository.state.favorites,
            onSelect = { code ->
                engine.replaceCurrency(index, code)
                persistEngineState()
                renderAll()
            },
            onToggleFavorite = ::toggleFavorite
        ).show()
    }

    private fun setupBottomBar() {
        binding.ivRefresh.setOnClickListener {
            triggerRefresh(force = true)
        }
        binding.btnRefreshCenter.setOnClickListener {
            triggerRefresh(force = true)
        }
        binding.btnSettings.setOnClickListener {
            SettingsDialog(
                context = this,
                repository = repository,
                onSoundChanged = { enabled ->
                    repository.updateState { it.copy(soundEnabled = enabled) }
                },
                onSourceChanged = { source ->
                    repository.updateState { it.copy(selectedSource = source) }
                    triggerRefresh(force = true)
                },
                onOpenOwnRates = ::openOwnRatesManager
            ).show()
        }
    }

    private fun setupKeypad() {
        val bindings: List<Pair<View, KeypadKey>> = listOf(
            binding.keyClear to KeypadKey.CLEAR,
            binding.keyBackspace to KeypadKey.BACKSPACE,
            binding.keySwap to KeypadKey.SWAP,
            binding.keyDivide to KeypadKey.DIVIDE,
            binding.key7 to KeypadKey.SEVEN,
            binding.key8 to KeypadKey.EIGHT,
            binding.key9 to KeypadKey.NINE,
            binding.keyMultiply to KeypadKey.MULTIPLY,
            binding.key4 to KeypadKey.FOUR,
            binding.key5 to KeypadKey.FIVE,
            binding.key6 to KeypadKey.SIX,
            binding.keyMinus to KeypadKey.MINUS,
            binding.key1 to KeypadKey.ONE,
            binding.key2 to KeypadKey.TWO,
            binding.key3 to KeypadKey.THREE,
            binding.keyPlus to KeypadKey.PLUS,
            binding.keyPercent to KeypadKey.PERCENT,
            binding.key0 to KeypadKey.ZERO,
            binding.keyDot to KeypadKey.DOT,
            binding.keyEquals to KeypadKey.EQUALS
        )
        for ((view, key) in bindings) {
            view.setOnClickListener { v ->
                if (repository.state.soundEnabled) {
                    v.playSoundEffect(SoundEffectConstants.CLICK)
                }
                engine.onKeyPress(key)
                persistEngineState()
                renderAll()
            }
        }
    }

    private fun showRowContextMenu(anchor: View, row: CurrencyRowUi) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add(0, 1, 0, getString(R.string.copy))
        menu.menu.add(0, 2, 1, getString(R.string.paste))
        menu.menu.add(0, 3, 2, getString(R.string.set_own_rate))
        if (row.hasOwnRate) {
            menu.menu.add(0, 4, 3, getString(R.string.clear_own_rate))
        }
        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Kurrency", row.displayValue))
                    Toast.makeText(this, getString(R.string.copied_toast, row.displayValue), Toast.LENGTH_SHORT).show()
                    true
                }
                2 -> {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clipText = cm.primaryClip?.getItemAt(0)?.text?.toString()
                    if (clipText != null && engine.pasteValue(row.index, clipText)) {
                        persistEngineState()
                        renderAll()
                        Toast.makeText(this, getString(R.string.pasted_toast, engine.activeInput), Toast.LENGTH_SHORT).show()
                    }
                    true
                }
                3 -> {
                    val currentRate = engine.effectiveRate(row.code) ?: 1.0
                    OwnRatesDialog.showEditor(
                        context = this,
                        code = row.code,
                        currentRateToUsd = currentRate,
                        hasOwnRate = row.hasOwnRate,
                        onSave = { newRate -> saveOwnRate(row.code, newRate) },
                        onClear = { deleteOwnRate(row.code) }
                    )
                    true
                }
                4 -> {
                    deleteOwnRate(row.code)
                    true
                }
                else -> false
            }
        }
        menu.show()
    }

    private fun openOwnRatesManager() {
        val s = repository.state
        OwnRatesDialog.showManager(
            context = this,
            ownRates = s.ownRates,
            marketRates = s.rates,
            favorites = s.favorites,
            onToggleFavorite = ::toggleFavorite,
            onSaveRate = ::saveOwnRate,
            onDeleteRate = ::deleteOwnRate
        )
    }

    private fun saveOwnRate(code: String, rateToUsd: Double) {
        val upper = code.uppercase()
        repository.updateState { st ->
            st.copy(ownRates = st.ownRates + (upper to rateToUsd))
        }
        engine.updateOwnRates(repository.state.ownRates)
        renderAll()
    }

    private fun deleteOwnRate(code: String) {
        val upper = code.uppercase()
        repository.updateState { st ->
            st.copy(ownRates = st.ownRates - upper)
        }
        engine.updateOwnRates(repository.state.ownRates)
        renderAll()
    }

    private fun toggleFavorite(code: String): Set<String> {
        val upper = code.uppercase()
        var updated = emptySet<String>()
        repository.updateState { st ->
            updated = if (st.favorites.contains(upper)) st.favorites - upper else st.favorites + upper
            st.copy(favorites = updated)
        }
        return updated
    }

    private fun triggerRefresh(force: Boolean) {
        repository.refreshAsync(
            force = force,
            onStarted = {
                binding.tvStatus.text = getString(R.string.updating)
                startRefreshSpin()
            },
            onFinished = { _, updatedState ->
                stopRefreshSpin()
                engine.updateRates(updatedState.rates, updatedState.ownRates)
                renderAll()
            }
        )
    }

    private fun startRefreshSpin() {
        if (spinAnim == null) {
            spinAnim = RotateAnimation(
                0f, 360f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f
            ).apply {
                duration = 700L
                repeatCount = Animation.INFINITE
            }
        }
        binding.ivRefresh.startAnimation(spinAnim)
    }

    private fun stopRefreshSpin() {
        binding.ivRefresh.clearAnimation()
    }

    private fun persistEngineState() {
        repository.updateState { st ->
            st.copy(
                activeCurrencies = engine.getCurrencies(),
                activeIndex = engine.activeIndex,
                activeInput = engine.activeInput
            )
        }
    }

    private fun renderAll() {
        val rows = engine.buildRows()
        if (rows.size >= 2) {
            bindRow(rows[0], binding.row0, binding.ivFlag0, binding.tvCode0, binding.tvOwnBadge0, binding.tvValue0)
            bindRow(rows[1], binding.row1, binding.ivFlag1, binding.tvCode1, binding.tvOwnBadge1, binding.tvValue1)
        }
        binding.tvPairRate.text = engine.getPairRateSummary()
        updateOperatorHighlight()
        updateFreshnessFooter()
    }

    private fun bindRow(
        row: CurrencyRowUi,
        container: View,
        ivFlag: ImageView,
        tvCode: TextView,
        tvOwn: TextView,
        tvValue: TextView
    ) {
        val info = CurrencyCatalog.get(row.code)
        FlagIconLoader.bind(ivFlag, info.code)
        tvCode.text = info.code
        tvOwn.visibility = if (row.hasOwnRate) View.VISIBLE else View.GONE
        tvValue.text = row.displayValue
        container.setBackgroundColor(
            ContextCompat.getColor(this, if (row.isActive) R.color.bg_row_active else R.color.bg_primary)
        )
        tvValue.alpha = if (row.isActive) 1.0f else 0.85f
    }

    private fun updateOperatorHighlight() {
        val pending = engine.pendingOperator
        val opViews: List<Pair<TextView, String>> = listOf(
            binding.keyPlus to "+",
            binding.keyMinus to "-",
            binding.keyMultiply to "*",
            binding.keyDivide to "/"
        )
        for ((tv, op) in opViews) {
            val active = pending == op
            tv.setBackgroundResource(if (active) R.drawable.bg_key_op_active else R.drawable.bg_key_op)
        }
    }

    private fun updateFreshnessFooter() {
        val freshness = RatesRepository.computeFreshness(
            repository.state.ratesTimestampMs,
            System.currentTimeMillis()
        )
        val label = when (freshness.bucket) {
            FreshnessBucket.JUST_NOW -> getString(R.string.just_now)
            FreshnessBucket.HOURS_AGO -> getString(R.string.hours_ago, freshness.count)
            FreshnessBucket.YESTERDAY -> getString(R.string.yesterday)
            FreshnessBucket.DAYS_AGO -> getString(R.string.days_ago, freshness.count)
        }
        binding.tvStatus.text = if (repository.lastRefreshOffline) {
            "$label · ${getString(R.string.offline)}"
        } else {
            label
        }

        val statusColor = ContextCompat.getColor(
            this,
            when {
                repository.lastRefreshOffline -> R.color.status_offline
                freshness.isFresh -> R.color.status_fresh
                else -> R.color.status_stale
            }
        )
        binding.tvStatus.setTextColor(statusColor)
    }

    private fun checkUpdateIfStale() {
        val cachedLatest = updateCache.latest()
        val cachedUrl = updateCache.url()
        if (updateCache.isFresh()) {
            if (cachedLatest != null && cachedUrl != null) {
                val status = UpdateChecker.evaluate(cachedLatest, cachedUrl, BuildConfig.VERSION_NAME)
                renderUpdateBanner(status)
            }
            return
        }
        updateExecutor.execute {
            val status = UpdateChecker.fetch(BuildConfig.VERSION_NAME)
            when (status) {
                is UpdateStatus.Available -> updateCache.remember(status.version, status.url)
                is UpdateStatus.Current -> updateCache.touch()
                is UpdateStatus.Unknown -> Unit
            }
            mainHandler.post { renderUpdateBanner(status) }
        }
    }

    private fun renderUpdateBanner(status: UpdateStatus) {
        val available = UpdateChecker.visibleBanner(status, updateCache.dismissed())
        if (available == null) {
            binding.updateBanner.visibility = View.GONE
            return
        }
        binding.updateBanner.visibility = View.VISIBLE
        binding.tvUpdateText.text = getString(R.string.update_available, available.version)
        binding.btnUpdateAction.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(available.url)))
            } catch (_: Exception) {
            }
        }
        binding.btnUpdateDismiss.setOnClickListener {
            updateCache.dismiss(available.version)
            binding.updateBanner.visibility = View.GONE
        }
    }
}
