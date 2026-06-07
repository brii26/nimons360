package com.tit.nimonsapp.ui.common

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import coil.load
import coil.transform.CircleCropTransformation
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.ui.map.UserOnMap

class UserInfoBottomSheet(
    context: Context,
) : BottomSheetDialog(context) {
    private val avatarView: AvatarView
    private val tvUserName: TextView
    private val tvUserEmail: TextView
    private val tvBatteryValue: TextView
    private val ivCharging: ImageView
    private val tvLocationValue: TextView
    private val tvWifiValue: TextView
    private val ivWifiIcon: ImageView
    private val btnSendMessage: MaterialButton

    init {
        val view = LayoutInflater.from(context).inflate(R.layout.view_user_info_bottom_sheet, null)
        setContentView(view)

        avatarView = view.findViewById(R.id.avatar)
        tvUserName = view.findViewById(R.id.tvUserName)
        tvUserEmail = view.findViewById(R.id.tvUserEmail)
        tvBatteryValue = view.findViewById(R.id.tvBatteryValue)
        ivCharging = view.findViewById(R.id.ivCharging)
        tvLocationValue = view.findViewById(R.id.tvLocationValue)
        tvWifiValue = view.findViewById(R.id.tvWifiValue)
        ivWifiIcon = view.findViewById(R.id.ivWifiIcon)
        btnSendMessage = view.findViewById(R.id.btn_send_message)

        setOnDismissListener { }
    }

    fun setOnDismissAction(action: () -> Unit) {
        setOnDismissListener { action() }
    }

    fun setSendMessageListener(listener: (() -> Unit)?) {
        if (listener != null) {
            btnSendMessage.visibility = View.VISIBLE
            btnSendMessage.setOnClickListener { listener() }
        } else {
            btnSendMessage.visibility = View.GONE
        }
    }

    fun setUser(user: UserOnMap) {
        if (user.profileImageUrl != null) {
            avatarView.setImage { imageView ->
                imageView.load(Api.getFullUrl(user.profileImageUrl)) {
                    crossfade(true)
                    transformations(CircleCropTransformation())
                    placeholder(R.drawable.ic_person)
                    error(R.drawable.ic_person)
                }
            }
        } else {
            avatarView.setLetter(
                user.fullName.take(1).uppercase(),
                ContextCompat.getColor(context, R.color.nimons_green),
            )
        }

        tvUserName.text = user.fullName.let { if (it.length > 30) it.take(30) + "…" else it }
        tvUserEmail.text = user.email.let { if (it.length > 35) it.take(35) + "…" else it }

        tvBatteryValue.text = "${user.batteryLevel}%"

        ivCharging.visibility = if (user.isCharging) View.VISIBLE else View.GONE

        tvLocationValue.text = String.format("%.3f, %.3f", user.latitude, user.longitude)

        tvWifiValue.text =
            when (user.internetStatus) {
                "wifi" -> "WiFi"
                "mobile" -> "Mobile"
                else -> "Unknown"
            }

        ivWifiIcon.setColorFilter(
            when (user.internetStatus) {
                "wifi" -> Color.parseColor("#4CAF50")
                "mobile" -> Color.parseColor("#FF9800")
                else -> Color.parseColor("#9E9E9E")
            },
        )
    }

    override fun show() {
        super.show()
        setCancelable(true)
    }
}
