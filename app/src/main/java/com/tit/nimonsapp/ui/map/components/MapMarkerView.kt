package com.tit.nimonsapp.ui.map.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat
import coil.load
import coil.transform.CircleCropTransformation
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.R
import com.tit.nimonsapp.ui.common.AvatarView

class MapMarkerView
    @JvmOverloads
    constructor(
        context: Context,
        private val markerType: MarkerType = MarkerType.OTHER_USER,
    ) : FrameLayout(context) {
        private val avatarView: AvatarView?
        private val bgCircleView: View?
        private val pinImageView: ImageView?
        private var letter = ""
        private var avatarColor = 0

        enum class MarkerType {
            CURRENT_USER,
            OTHER_USER,
        }

        init {
            val layoutId =
                when (markerType) {
                    MarkerType.CURRENT_USER -> R.layout.view_map_marker_current_user
                    MarkerType.OTHER_USER -> R.layout.view_map_marker_other_user
                }

            LayoutInflater.from(context).inflate(layoutId, this, true)

            avatarView = findViewById(R.id.marker_avatar)
            bgCircleView = if (markerType == MarkerType.CURRENT_USER) findViewById(R.id.v_marker_bg) else null
            pinImageView = if (markerType == MarkerType.CURRENT_USER) findViewById(R.id.iv_pin_image) else null

            val size =
                when (markerType) {
                    MarkerType.CURRENT_USER -> 80f.dpToPx(context).toInt()
                    MarkerType.OTHER_USER -> 48f.dpToPx(context).toInt()
                }
            layoutParams = LayoutParams(size, size)

            clipChildren = false
            clipToPadding = false

            isClickable = true
            isFocusable = true
        }

        fun setMarkerData(
            letter: String,
            color: Int = ContextCompat.getColor(context, R.color.nimons_green),
        ) {
            this.letter = letter.take(1).uppercase()
            this.avatarColor = color
            showAvatarMode()
            avatarView?.setLetter(this.letter, this.avatarColor)
        }

        fun setMarkerImage(imageUrl: String) {
            showAvatarMode()
            avatarView?.setImage { imageView ->
                imageView.load(Api.getFullUrl(imageUrl)) {
                    crossfade(true)
                    transformations(CircleCropTransformation())
                    placeholder(R.drawable.ic_person)
                    error(R.drawable.ic_person)
                }
            }
        }

        fun setMarkerPineTree() {
            showAvatarMode()
            avatarView?.setIcon(
                R.drawable.ic_pine_tree,
                ContextCompat.getColor(context, R.color.nimons_green),
            )
        }

        fun setMarkerPinImage(url: String) {
            bgCircleView?.visibility = View.GONE
            avatarView?.visibility = View.GONE
            pinImageView?.visibility = View.VISIBLE
            pinImageView?.load(url) {
                crossfade(true)
                placeholder(R.drawable.ic_marked_location_pin)
                error(R.drawable.ic_marked_location_pin)
            }
        }

        private fun showAvatarMode() {
            bgCircleView?.visibility = View.VISIBLE
            avatarView?.visibility = View.VISIBLE
            pinImageView?.visibility = View.GONE
        }

        fun setMarkerRotation(rotation: Float) {
            if (markerType == MarkerType.CURRENT_USER) {
                val arrow = findViewById<ImageView>(R.id.iv_arrow)
                arrow?.rotation = rotation
            }
        }

        fun toBitmap(): Bitmap {
            val spec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            measure(spec, spec)
            layout(0, 0, measuredWidth, measuredHeight)

            val bitmap =
                Bitmap.createBitmap(
                    if (measuredWidth > 0) measuredWidth else 1,
                    if (measuredHeight > 0) measuredHeight else 1,
                    Bitmap.Config.ARGB_8888,
                )
            val canvas = Canvas(bitmap)
            draw(canvas)
            return bitmap
        }

        private fun Float.dpToPx(context: Context): Float = this * context.resources.displayMetrics.density
    }
