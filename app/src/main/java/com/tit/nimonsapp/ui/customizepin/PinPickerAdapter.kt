package com.tit.nimonsapp.ui.customizepin

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.card.MaterialCardView
import com.tit.nimonsapp.R
import com.tit.nimonsapp.service.PinDownloadService
import com.tit.nimonsapp.ui.common.AvatarView

class PinPickerAdapter(
    private val options: List<PinOption>,
    private var selectedId: String,
    private var avatarState: UserAvatarState = UserAvatarState(),
    private val onSelect: (PinOption) -> Unit,
) : RecyclerView.Adapter<PinPickerAdapter.VH>() {
    inner class VH(
        view: View,
    ) : RecyclerView.ViewHolder(view) {
        val card: MaterialCardView = view.findViewById(R.id.pin_card)
        val ivPin: ImageView = view.findViewById(R.id.iv_pin_option)
        val avAvatar: AvatarView = view.findViewById(R.id.av_pin_avatar)
        val tvLabel: TextView = view.findViewById(R.id.tv_pin_label)
        val ivCheck: ImageView = view.findViewById(R.id.iv_check_badge)
        val ivDownload: ImageView = view.findViewById(R.id.iv_download)
        val vScrim: View = view.findViewById(R.id.v_download_scrim)
    }

    fun updateAvatar(state: UserAvatarState) {
        avatarState = state
        val idx = options.indexOfFirst { it.isAvatar }
        if (idx >= 0) notifyItemChanged(idx)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ) = VH(
        LayoutInflater
            .from(parent.context)
            .inflate(R.layout.view_pin_picker_item, parent, false),
    )

    override fun getItemCount() = options.size

    override fun onBindViewHolder(
        holder: VH,
        position: Int,
    ) {
        val option = options[position]
        val ctx = holder.itemView.context
        val selected = option.id == selectedId
        val downloaded = PinDownloadTracker.isDownloaded(option.id)

        holder.tvLabel.text = option.label

        bindImage(holder, option, ctx, downloaded)
        bindDownloadState(holder, option, ctx, downloaded, selected)
    }

    private fun bindImage(
        holder: VH,
        option: PinOption,
        ctx: Context,
        downloaded: Boolean,
    ) {
        when {
            option.isAvatar -> {
                holder.ivPin.visibility = View.GONE
                holder.avAvatar.visibility = View.VISIBLE
                holder.ivDownload.visibility = View.GONE
                holder.vScrim.visibility = View.GONE
                holder.avAvatar.setIcon(
                    R.drawable.ic_pine_tree,
                    ContextCompat.getColor(ctx, R.color.nimons_on_green_container),
                )
            }

            downloaded -> {
                holder.ivPin.visibility = View.VISIBLE
                holder.avAvatar.visibility = View.GONE
                holder.ivDownload.visibility = View.GONE
                holder.vScrim.visibility = View.GONE
                holder.ivPin.colorFilter = null
                holder.ivPin.load(option.url) {
                    placeholder(R.drawable.ic_marked_location_pin)
                    error(R.drawable.ic_marked_location_pin)
                }
            }

            else -> {
                holder.ivPin.visibility = View.VISIBLE
                holder.avAvatar.visibility = View.GONE
                holder.vScrim.visibility = View.VISIBLE
                holder.ivDownload.visibility = View.VISIBLE
                val cm = android.graphics.ColorMatrix().also { it.setSaturation(0f) }
                holder.ivPin.colorFilter = android.graphics.ColorMatrixColorFilter(cm)
                holder.ivPin.load(option.url) {
                    placeholder(R.drawable.ic_marked_location_pin)
                    error(R.drawable.ic_marked_location_pin)
                }
            }
        }
    }

    private fun bindDownloadState(
        holder: VH,
        option: PinOption,
        ctx: Context,
        downloaded: Boolean,
        selected: Boolean,
    ) {
        if (downloaded) {
            holder.card.alpha = 1f
            if (selected) {
                holder.card.strokeColor = ContextCompat.getColor(ctx, R.color.nimons_green)
                holder.card.strokeWidth = ctx.resources.getDimensionPixelSize(R.dimen.pin_card_stroke_selected)
                holder.card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.nimons_green_container))
                holder.ivCheck.visibility = View.VISIBLE
            } else {
                holder.card.strokeColor = ContextCompat.getColor(ctx, R.color.chip_unselected_stroke)
                holder.card.strokeWidth = ctx.resources.getDimensionPixelSize(R.dimen.pin_card_stroke_default)
                holder.card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.white))
                holder.ivCheck.visibility = View.GONE
            }
            holder.card.setOnClickListener {
                val previous = options.indexOfFirst { it.id == selectedId }
                selectedId = option.id
                notifyItemChanged(previous)
                notifyItemChanged(holder.adapterPosition)
                onSelect(option)
            }
        } else {
            holder.card.alpha = 1f
            holder.card.strokeColor = ContextCompat.getColor(ctx, R.color.chip_unselected_stroke)
            holder.card.strokeWidth = ctx.resources.getDimensionPixelSize(R.dimen.pin_card_stroke_default)
            holder.card.setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.white))
            holder.ivCheck.visibility = View.GONE
            holder.card.setOnClickListener {
                option.url?.let { url ->
                    PinDownloadService.start(ctx, option.id, url)
                }
            }
        }
    }
}
