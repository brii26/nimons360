package com.tit.nimonsapp.ui.createfamily

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.card.MaterialCardView
import com.tit.nimonsapp.R
import com.tit.nimonsapp.databinding.ViewIconPickerItemBinding

class IconPickerAdapter(
    private val icons: List<String>,
    private val onIconSelected: (String) -> Unit,
) : RecyclerView.Adapter<IconPickerAdapter.ViewHolder>() {
    private var selectedUrl: String = icons.firstOrNull() ?: ""

    fun setSelected(url: String) {
        selectedUrl = url
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): ViewHolder =
        ViewHolder(
            ViewIconPickerItemBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false,
            ),
        )

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int,
    ) {
        holder.bind(icons[position])
    }

    override fun getItemCount() = icons.size

    inner class ViewHolder(
        private val binding: ViewIconPickerItemBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(url: String) {
            binding.ivIconItem.load(url)
            binding.ivIconItem.contentDescription = "Family icon option ${bindingAdapterPosition + 1}"
            val isSelected = url == selectedUrl
            val card = binding.root as MaterialCardView
            if (isSelected) {
                card.strokeColor = ContextCompat.getColor(binding.root.context, R.color.nimons_green)
                card.strokeWidth = (2 * binding.root.context.resources.displayMetrics.density).toInt()
		
                val bgColors =
                    listOf(
                        "#E53935",
                        "#823F04",
                        "#2E7D32",
                        "#1565C0",
                        "#6A1B9A",
                        "#E65100",
                        "#00838F",
                        "#C2185B",
                    )
                val hex = bgColors[kotlin.math.abs(url.hashCode()) % bgColors.size]
                card.setCardBackgroundColor(android.graphics.Color.parseColor(hex))
            } else {
                card.strokeColor = ContextCompat.getColor(binding.root.context, R.color.chip_unselected_stroke)
                card.strokeWidth = (1 * binding.root.context.resources.displayMetrics.density).toInt()
                val unselectedBgColors =
                    listOf(
                        "#FFCDD2",
                        "#FFF9C4",
                        "#C8E6C9",
                        "#BBDEFB",
                        "#E1BEE7",
                        "#FFE0B2",
                        "#B2EBF2",
                        "#F8BBD0",
                    )
                val unselectedHex = unselectedBgColors[kotlin.math.abs(url.hashCode()) % unselectedBgColors.size]
                card.setCardBackgroundColor(android.graphics.Color.parseColor(unselectedHex))
            }
            binding.ivCheckBadge.visibility = if (isSelected) View.VISIBLE else View.GONE
            binding.root.setOnClickListener {
                onIconSelected(url)
                setSelected(url)
            }
        }
    }
}
