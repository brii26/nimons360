package com.tit.nimonsapp.ui.families

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.tit.nimonsapp.R
import com.tit.nimonsapp.databinding.ItemFamilyBinding
import com.tit.nimonsapp.ui.home.components.initialsFromName
import com.tit.nimonsapp.ui.home.components.memberAvatarRow
import com.tit.nimonsapp.ui.theme.nimonsTheme
import kotlin.math.abs

class FamiliesAdapter(
    private val onPinClick: (Int) -> Unit,
    private val onItemClick: (Int) -> Unit,
    val isPinnedSection: Boolean,
) : ListAdapter<FamilyItem, FamiliesAdapter.ViewHolder>(DiffCallback) {
    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long = getItem(position).family.id.toLong()

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): ViewHolder = ViewHolder(ItemFamilyBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int,
    ) {
        holder.bind(getItem(position))
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int,
        payloads: List<Any>,
    ) {
        if (payloads.isEmpty()) {
            holder.bind(getItem(position))
        } else {
            holder.bindPinState(getItem(position))
        }
    }

    inner class ViewHolder(
        private val binding: ItemFamilyBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: FamilyItem) {
            binding.familyName.text = item.family.name
            val parentView = binding.root.parent as? android.view.View
            binding.root.contentDescription =
                if (isPinnedSection) {
                    "Family #$bindingAdapterPosition ${item.family.name}, in pinned section"
                } else {
                    "Family #$bindingAdapterPosition ${item.family.name}, in all families section"
                }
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
            val hex = bgColors[abs(item.family.iconUrl.hashCode()) % bgColors.size]
            binding.iconBgCard.setCardBackgroundColor(Color.parseColor(hex))
            binding.ivFamilyIcon.load(item.family.iconUrl) {
                crossfade(true)
                placeholder(R.drawable.ic_app)
                error(R.drawable.ic_app)
            }
            bindPinState(item)
            binding.pinButton.setOnClickListener { onPinClick(item.family.id) }
            binding.root.setOnClickListener { onItemClick(item.family.id) }
            binding.memberAvatars.setContent {
                nimonsTheme {
                    if (item.memberNames.isNotEmpty()) {
                        memberAvatarRow(
                            familyName = item.family.name,
                            labels =
                                item.memberNames.map {
                                    initialsFromName(it)
                                },
                            isPinnedSection = isPinnedSection,
                        )
                    }
                }
            }
        }

        fun bindPinState(item: FamilyItem) {
            val parentView = binding.root.parent as? android.view.View
            binding.pinButton.setImageResource(
                if (item.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin_outline,
            )
            binding.pinButton.contentDescription =
                if (isPinnedSection) {
                    "Unpin Family #$bindingAdapterPosition ${item.family.name} from shortcuts, pinned section"
                } else {
                    (
                        if (item.isPinned) {
                            "Unpin Family #$bindingAdapterPosition ${
                                item.family.name
                            } from shortcuts, all family section"
                        } else {
                            "Family #$bindingAdapterPosition Pin ${item.family.name} to shortcuts"
                        }
                    )
                }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<FamilyItem>() {
        private const val PAYLOAD_PIN = "pin"

        override fun areItemsTheSame(
            oldItem: FamilyItem,
            newItem: FamilyItem,
        ): Boolean = oldItem.family.id == newItem.family.id

        override fun areContentsTheSame(
            oldItem: FamilyItem,
            newItem: FamilyItem,
        ): Boolean = oldItem == newItem

        override fun getChangePayload(
            oldItem: FamilyItem,
            newItem: FamilyItem,
        ): Any? = if (oldItem.family == newItem.family && oldItem.isPinned != newItem.isPinned) PAYLOAD_PIN else null
    }
}
