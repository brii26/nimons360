package com.tit.nimonsapp.ui.map.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.content.ContextCompat
import coil.load
import coil.transform.CircleCropTransformation
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.ui.common.AvatarView

class MapMarkerView
    @JvmOverloads
    constructor(
        context: Context,
        private val markerType: MarkerType = MarkerType.OTHER_USER,
    ) : FrameLayout(context) {
        private val avatarView: AvatarView?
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

            val (w, h) =
                when (markerType) {
                    MarkerType.CURRENT_USER -> 52f.dpToPx(context).toInt() to 62f.dpToPx(context).toInt()
                    MarkerType.OTHER_USER -> 52f.dpToPx(context).toInt() to 62f.dpToPx(context).toInt()
                }
            layoutParams = LayoutParams(w, h)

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
            avatarView?.setLetter(this.letter, this.avatarColor)
            tintPin(color)
        }

        fun setMarkerImage(imageUrl: String) {
            avatarView?.setImage { imageView ->
                imageView.load(Api.getFullUrl(imageUrl)) {
                    crossfade(true)
                    transformations(CircleCropTransformation())
                    placeholder(R.drawable.ic_person)
                    error(R.drawable.ic_person)
                }
            }
            tintPin(ContextCompat.getColor(context, R.color.nimons_on_green_container))
        }

        private fun tintPin(color: Int) {
            if (markerType != MarkerType.OTHER_USER) return
            val bg = findViewById<View>(R.id.iv_pin_bg)
            val drawable = bg?.background?.mutate()
            drawable?.setColorFilter(color, PorterDuff.Mode.SRC_IN)
            bg?.background = drawable

            val triangle = findViewById<ImageView>(R.id.iv_pin_triangle)
            triangle?.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        }

        fun setMarkerRotation(rotation: Float) {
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
