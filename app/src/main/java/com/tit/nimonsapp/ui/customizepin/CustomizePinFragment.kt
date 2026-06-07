package com.tit.nimonsapp.ui.customizepin

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.card.MaterialCardView
import com.tit.nimonsapp.R
import com.tit.nimonsapp.ui.common.AvatarView
import kotlinx.coroutines.launch

class CustomizePinFragment : Fragment(R.layout.fragment_customize_pin) {
    private val viewModel: CustomizePinViewModel by viewModels()

    private val notifPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) {}

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        PinDownloadTracker.init(requireContext())

        val ivCurrentPin = view.findViewById<ImageView>(R.id.iv_current_pin)
        val cardCurrentPin = view.findViewById<MaterialCardView>(R.id.card_current_pin)
        val avCurrentAvatar = view.findViewById<AvatarView>(R.id.av_current_pin_avatar)
        val tvCurrentName = view.findViewById<TextView>(R.id.tv_current_pin_name)
        val rvPins = view.findViewById<RecyclerView>(R.id.rv_pin_picker)
        val btnSetPin = view.findViewById<View>(R.id.btn_set_pin)
        var hasSelected = false

        btnSetPin.alpha = 1f
        btnSetPin.setOnClickListener {
            if (hasSelected) findNavController().popBackStack()
        }

        val adapter =
            PinPickerAdapter(
                options = CustomizePinViewModel.PIN_OPTIONS,
                selectedId = viewModel.selectedPinId.value,
                avatarState = viewModel.avatar.value,
                onSelect = {
                    viewModel.selectPin(it.id)
                    hasSelected = true
                    btnSetPin.alpha = 1.0f
                },
            )

        rvPins.layoutManager = GridLayoutManager(requireContext(), 3)
        rvPins.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            PinDownloadTracker.downloadedIds.collect {
                adapter.notifyDataSetChanged()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.avatar.collect { state ->
                adapter.updateAvatar(state)
                if (viewModel.selectedPinId.value == "avatar") {
                    renderCurrentPin(
                        ivCurrentPin,
                        avCurrentAvatar,
                        tvCurrentName,
                        cardCurrentPin,
                        CustomizePinViewModel.PIN_OPTIONS[0],
                        state,
                    )
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.selectedPinId.collect { pinId ->
                val pin =
                    CustomizePinViewModel.PIN_OPTIONS.find { it.id == pinId }
                        ?: CustomizePinViewModel.PIN_OPTIONS[1]
                renderCurrentPin(ivCurrentPin, avCurrentAvatar, tvCurrentName, cardCurrentPin, pin, viewModel.avatar.value)
            }
        }

        view.findViewById<View>(R.id.btn_back).setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun renderCurrentPin(
        ivPin: ImageView,
        avAvatar: AvatarView,
        tvName: TextView,
        cardView: MaterialCardView,
        pin: PinOption,
        avatarState: UserAvatarState,
    ) {
        tvName.text = pin.label
        cardView.contentDescription = "${pin.label}. Appears on map for yourself."
        val currentShadow = cardView.findViewById<View>(R.id.v_current_icon_shadow)
        if (pin.isAvatar) {
            ivPin.visibility = View.GONE
            currentShadow?.visibility = View.GONE
            avAvatar.visibility = View.VISIBLE
            avAvatar.setIcon(R.drawable.ic_pine_tree, requireContext().getColor(R.color.nimons_on_green_container))
        } else {
            ivPin.visibility = View.VISIBLE
            currentShadow?.visibility = View.VISIBLE
            avAvatar.visibility = View.GONE
            if (pin.url != null) {
                ivPin.load(pin.url) {
                    placeholder(R.drawable.ic_marked_location_pin)
                    error(R.drawable.ic_marked_location_pin)
                }
            } else {
                ivPin.setImageResource(pin.localDrawable ?: R.drawable.ic_marked_location_pin)
            }
        }
    }
}
