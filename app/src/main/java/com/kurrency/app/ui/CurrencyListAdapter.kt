package com.kurrency.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.kurrency.app.R
import com.kurrency.app.databinding.ItemCurrencyRowBinding
import com.kurrency.app.engine.CurrencyRowUi
import com.kurrency.app.model.CurrencyCatalog

class CurrencyListAdapter(
    private val onRowClick: (Int) -> Unit,
    private val onCurrencyTap: (Int) -> Unit,
    private val onRowLongClick: (View, CurrencyRowUi) -> Unit
) : RecyclerView.Adapter<CurrencyListAdapter.RowViewHolder>() {

    private var items: List<CurrencyRowUi> = emptyList()

    fun submitList(newItems: List<CurrencyRowUi>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowViewHolder {
        val binding = ItemCurrencyRowBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RowViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RowViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class RowViewHolder(
        private val binding: ItemCurrencyRowBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CurrencyRowUi) {
            val info = CurrencyCatalog.get(item.code)
            binding.tvFlag.text = info.flag
            binding.tvCode.text = info.code
            binding.tvName.text = info.name
            binding.tvValue.text = item.displayValue
            binding.tvOwnBadge.visibility = if (item.hasOwnRate) View.VISIBLE else View.GONE

            binding.rowRoot.setBackgroundResource(
                if (item.isActive) R.drawable.bg_row_active else R.drawable.bg_row_normal
            )

            binding.rowRoot.setOnClickListener { onRowClick(item.index) }
            binding.currencySelector.setOnClickListener { onCurrencyTap(item.index) }
            binding.rowRoot.setOnLongClickListener { view ->
                onRowLongClick(view, item)
                true
            }
            binding.currencySelector.setOnLongClickListener { view ->
                onRowLongClick(view, item)
                true
            }
        }
    }
}
