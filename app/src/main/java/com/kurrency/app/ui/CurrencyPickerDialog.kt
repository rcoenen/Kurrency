package com.kurrency.app.ui

import android.app.Dialog
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.kurrency.app.R
import com.kurrency.app.databinding.DialogCurrencyPickerBinding
import com.kurrency.app.databinding.ItemPickerCurrencyBinding
import com.kurrency.app.model.CurrencyCatalog
import com.kurrency.app.model.CurrencyInfo

class CurrencyPickerDialog(
    private val context: Context,
    private val title: String,
    initialFavorites: Set<String>,
    private val onSelect: (String) -> Unit,
    private val onToggleFavorite: (String) -> Set<String>
) {
    private sealed class PickerRow {
        data class Header(val title: String) : PickerRow()
        data class Item(val info: CurrencyInfo, val isFavorite: Boolean) : PickerRow()
    }

    private var favorites: Set<String> = initialFavorites
    private var currentQuery: String = ""

    fun show() {
        val dialog = Dialog(context, R.style.Theme_Kurrency_Dialog)
        val binding = DialogCurrencyPickerBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)

        val dm = context.resources.displayMetrics
        dialog.window?.setLayout(
            (dm.widthPixels * 0.92).toInt(),
            (dm.heightPixels * 0.78).toInt()
        )
        @Suppress("DEPRECATION")
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        binding.tvPickerTitle.text = title
        binding.btnClosePicker.setOnClickListener { dialog.dismiss() }

        lateinit var adapter: PickerAdapter
        adapter = PickerAdapter(
            onClick = { code ->
                onSelect(code)
                dialog.dismiss()
            },
            onStarClick = { code ->
                favorites = onToggleFavorite(code)
                updateList(binding, adapter)
            }
        )

        binding.rvPicker.layoutManager = LinearLayoutManager(context)
        binding.rvPicker.adapter = adapter
        updateList(binding, adapter)

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentQuery = s?.toString().orEmpty()
                updateList(binding, adapter)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        dialog.show()
    }

    private fun updateList(binding: DialogCurrencyPickerBinding, adapter: PickerAdapter) {
        val matches = CurrencyCatalog.search(currentQuery)
        if (matches.isEmpty()) {
            binding.tvNotFound.visibility = View.VISIBLE
            binding.rvPicker.visibility = View.GONE
            adapter.submit(emptyList())
            return
        }

        binding.tvNotFound.visibility = View.GONE
        binding.rvPicker.visibility = View.VISIBLE

        val rows = mutableListOf<PickerRow>()
        val favMatches = matches.filter { favorites.contains(it.code) }
        val otherMatches = matches.filterNot { favorites.contains(it.code) }

        if (favMatches.isNotEmpty()) {
            rows.add(PickerRow.Header(context.getString(R.string.favorites)))
            favMatches.forEach { rows.add(PickerRow.Item(it, isFavorite = true)) }
            if (otherMatches.isNotEmpty()) {
                rows.add(PickerRow.Header(context.getString(R.string.all_currencies)))
            }
        }
        otherMatches.forEach { rows.add(PickerRow.Item(it, isFavorite = false)) }
        adapter.submit(rows)
    }

    private class PickerAdapter(
        private val onClick: (String) -> Unit,
        private val onStarClick: (String) -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private var rows: List<PickerRow> = emptyList()

        fun submit(newRows: List<PickerRow>) {
            rows = newRows
            notifyDataSetChanged()
        }

        override fun getItemViewType(position: Int): Int =
            if (rows[position] is PickerRow.Header) 0 else 1

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            return if (viewType == 0) {
                val tv = TextView(parent.context).apply {
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    setPadding(20, 24, 20, 8)
                    textSize = 12f
                    setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                    isAllCaps = true
                }
                HeaderVH(tv)
            } else {
                val binding = ItemPickerCurrencyBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
                ItemVH(binding)
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = rows[position]) {
                is PickerRow.Header -> (holder as HeaderVH).tv.text = row.title
                is PickerRow.Item -> (holder as ItemVH).bind(row)
            }
        }

        override fun getItemCount(): Int = rows.size

        private class HeaderVH(val tv: TextView) : RecyclerView.ViewHolder(tv)

        private inner class ItemVH(private val b: ItemPickerCurrencyBinding) : RecyclerView.ViewHolder(b.root) {
            fun bind(row: PickerRow.Item) {
                FlagIconLoader.bind(b.ivPickerFlag, row.info.code)
                b.tvPickerCode.text = row.info.code
                b.tvPickerName.text = row.info.name
                b.btnFavorite.setImageResource(
                    if (row.isFavorite) R.drawable.ic_star_filled else R.drawable.ic_star_outline
                )
                b.root.setOnClickListener { onClick(row.info.code) }
                b.btnFavorite.setOnClickListener { onStarClick(row.info.code) }
            }
        }
    }
}
