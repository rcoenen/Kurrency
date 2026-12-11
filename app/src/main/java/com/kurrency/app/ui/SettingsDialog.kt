package com.kurrency.app.ui

import android.app.Dialog
import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.kurrency.app.R
import com.kurrency.app.data.RateSource
import com.kurrency.app.data.RatesRepository
import com.kurrency.app.databinding.DialogSettingsBinding

class SettingsDialog(
    private val context: Context,
    private val repository: RatesRepository,
    private val onSoundChanged: (Boolean) -> Unit,
    private val onSourceChanged: (RateSource) -> Unit,
    private val onOpenOwnRates: () -> Unit
) {
    private val latencyViews = mutableMapOf<RateSource, TextView>()
    private var advancedExpanded = false
    private var hasPinged = false

    fun show() {
        val dialog = Dialog(context, R.style.Theme_Kurrency_Dialog)
        val binding = DialogSettingsBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)

        val dm = context.resources.displayMetrics
        dialog.window?.setLayout(
            (dm.widthPixels * 0.92).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        binding.btnCloseSettings.setOnClickListener { dialog.dismiss() }

        val state = repository.state
        binding.switchSound.isChecked = state.soundEnabled
        binding.switchSound.setOnCheckedChangeListener { _, isChecked ->
            onSoundChanged(isChecked)
        }

        binding.tvOwnRatesCount.text = "${state.ownRates.size} ›"
        binding.rowOwnRates.setOnClickListener {
            dialog.dismiss()
            onOpenOwnRates()
        }

        updateAdvancedHeader(binding, state.selectedSource)
        binding.rowAdvancedToggle.setOnClickListener {
            advancedExpanded = !advancedExpanded
            binding.advancedContainer.visibility = if (advancedExpanded) View.VISIBLE else View.GONE
            updateAdvancedHeader(binding, repository.state.selectedSource)
            if (advancedExpanded) {
                renderSources(binding, repository.state.selectedSource)
                if (!hasPinged) {
                    hasPinged = true
                    runLatencyCheck(binding)
                }
            }
        }

        binding.btnPingSources.setOnClickListener {
            runLatencyCheck(binding)
        }

        dialog.show()
    }

    private fun updateAdvancedHeader(binding: DialogSettingsBinding, source: RateSource) {
        val chevron = if (advancedExpanded) "▴" else "▾"
        binding.tvAdvancedSummary.text = "${source.label.substringBefore(" (")} $chevron"
    }

    private fun renderSources(
        binding: DialogSettingsBinding,
        selected: RateSource
    ) {
        binding.sourceListContainer.removeAllViews()
        latencyViews.clear()

        for (source in RateSource.entries) {
            val isSelected = source == selected
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(24, 20, 24, 20)
                setBackgroundResource(if (isSelected) R.drawable.bg_row_active else R.drawable.bg_row_normal)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 6, 0, 6)
                }
            }

            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvLabel = TextView(context).apply {
                text = source.label
                textSize = 14f
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                setTypeface(null, if (isSelected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            }
            val tvSub = TextView(context).apply {
                text = source.subtitle
                textSize = 11.5f
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            }
            textCol.addView(tvLabel)
            textCol.addView(tvSub)

            val tvLatency = TextView(context).apply {
                text = if (source == RateSource.AUTO) "" else "…"
                textSize = 12f
                setPadding(12, 0, 0, 0)
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            }
            if (source != RateSource.AUTO) {
                latencyViews[source] = tvLatency
            }

            row.addView(textCol)
            row.addView(tvLatency)
            row.setOnClickListener {
                onSourceChanged(source)
                updateAdvancedHeader(binding, source)
                renderSources(binding, source)
            }
            binding.sourceListContainer.addView(row)
        }
    }

    private fun runLatencyCheck(binding: DialogSettingsBinding) {
        binding.btnPingSources.isEnabled = false
        latencyViews.values.forEach { it.text = "…" }
        repository.pingAllSourcesAsync { results ->
            binding.btnPingSources.isEnabled = true
            for ((src, ms) in results) {
                val tv = latencyViews[src] ?: continue
                if (ms != null) {
                    tv.text = "${ms} ms"
                    tv.setTextColor(ContextCompat.getColor(context, R.color.status_fresh))
                } else {
                    tv.text = context.getString(R.string.unreachable)
                    tv.setTextColor(ContextCompat.getColor(context, R.color.status_offline))
                }
            }
        }
    }
}
