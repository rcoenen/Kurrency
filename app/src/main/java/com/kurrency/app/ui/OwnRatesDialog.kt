package com.kurrency.app.ui

import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.kurrency.app.R
import com.kurrency.app.engine.ConverterEngine
import com.kurrency.app.model.CurrencyCatalog

object OwnRatesDialog {

    fun showEditor(
        context: Context,
        code: String,
        currentRateToUsd: Double,
        hasOwnRate: Boolean,
        onSave: (Double) -> Unit,
        onClear: () -> Unit
    ) {
        val info = CurrencyCatalog.get(code)
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 28, 48, 12)
        }
        val label = TextView(context).apply {
            text = "1 USD = ? ${info.code} (${info.name})"
            textSize = 14f
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        }
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(ConverterEngine.formatEditable(currentRateToUsd))
            setSelection(text.length)
        }
        container.addView(label)
        container.addView(input)

        val builder = AlertDialog.Builder(context)
            .setTitle("${info.flag} ${context.getString(R.string.set_own_rate)}")
            .setView(container)
            .setPositiveButton(R.string.save) { _, _ ->
                val value = input.text.toString().trim().toDoubleOrNull()
                if (value != null && value.isFinite() && value > 0.0) {
                    onSave(value)
                }
            }
            .setNegativeButton(R.string.cancel, null)

        if (hasOwnRate) {
            builder.setNeutralButton(R.string.delete) { _, _ -> onClear() }
        }
        builder.show()
    }

    fun showManager(
        context: Context,
        ownRates: Map<String, Double>,
        marketRates: Map<String, Double>,
        favorites: Set<String>,
        onToggleFavorite: (String) -> Set<String>,
        onSaveRate: (String, Double) -> Unit,
        onDeleteRate: (String) -> Unit
    ) {
        val scroll = ScrollView(context)
        val listLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 24, 40, 24)
        }
        scroll.addView(listLayout)

        lateinit var dialog: AlertDialog

        if (ownRates.isEmpty()) {
            val empty = TextView(context).apply {
                text = context.getString(R.string.own_rates_empty)
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(16, 36, 16, 36)
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            }
            listLayout.addView(empty)
        } else {
            for ((code, rate) in ownRates) {
                val info = CurrencyCatalog.get(code)
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(8, 20, 8, 20)
                }
                val tvTitle = TextView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    text = "${info.flag} 1 USD = ${ConverterEngine.formatEditable(rate)} ${info.code}"
                    textSize = 15f
                    setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                }
                val btnDelete = TextView(context).apply {
                    text = context.getString(R.string.delete)
                    textSize = 13f
                    setPadding(24, 12, 12, 12)
                    setTextColor(ContextCompat.getColor(context, R.color.status_offline))
                    setOnClickListener {
                        onDeleteRate(code)
                        dialog.dismiss()
                    }
                }
                row.setOnClickListener {
                    dialog.dismiss()
                    showEditor(
                        context = context,
                        code = code,
                        currentRateToUsd = rate,
                        hasOwnRate = true,
                        onSave = { newVal -> onSaveRate(code, newVal) },
                        onClear = { onDeleteRate(code) }
                    )
                }
                row.addView(tvTitle)
                row.addView(btnDelete)
                listLayout.addView(row)
            }
        }

        dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_rates)
            .setView(scroll)
            .setPositiveButton(R.string.add_currency) { _, _ ->
                CurrencyPickerDialog(
                    context = context,
                    title = context.getString(R.string.own_rates),
                    initialFavorites = favorites,
                    onSelect = { selectedCode ->
                        val baseRate = ownRates[selectedCode] ?: marketRates[selectedCode] ?: 1.0
                        showEditor(
                            context = context,
                            code = selectedCode,
                            currentRateToUsd = baseRate,
                            hasOwnRate = ownRates.containsKey(selectedCode),
                            onSave = { newVal -> onSaveRate(selectedCode, newVal) },
                            onClear = { onDeleteRate(selectedCode) }
                        )
                    },
                    onToggleFavorite = onToggleFavorite
                ).show()
            }
            .setNegativeButton(R.string.close, null)
            .create()
        dialog.show()
    }
}
