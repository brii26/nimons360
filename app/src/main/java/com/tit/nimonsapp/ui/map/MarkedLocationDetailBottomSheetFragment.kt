package com.tit.nimonsapp.ui.map

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import coil.load
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.repository.MarkedLocationRepository
import com.tit.nimonsapp.ui.common.AppBottomSheetFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MarkedLocationDetailBottomSheetFragment : AppBottomSheetFragment(R.layout.content_marked_location_detail) {
    private val locationId: Long get() = requireArguments().getLong(ARG_LOCATION_ID)
    private val repo by lazy { MarkedLocationRepository(requireContext()) }

    override fun onStart() {
        super.onStart()
        dialog?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let {
            BottomSheetBehavior.from(it).apply {
                state = BottomSheetBehavior.STATE_EXPANDED
                skipCollapsed = true
            }
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        val chipPin = view.findViewById<ImageView>(R.id.iv_detail_chip_pin)
        val pinUrl =
            com.tit.nimonsapp.ui.customizepin.CustomizePinViewModel
                .selectedPinUrl(requireContext())
        if (pinUrl != null) {
            chipPin.load(pinUrl) {
                placeholder(R.drawable.ic_marked_location_pin)
                error(R.drawable.ic_marked_location_pin)
            }
        } else {
            chipPin.setImageResource(R.drawable.ic_marked_location_pin)
        }

        val tvTitle = view.findViewById<TextView>(R.id.tv_detail_title)
        val tvLatLng = view.findViewById<TextView>(R.id.tv_detail_latlng)
        val tvPhotosLabel = view.findViewById<TextView>(R.id.tv_detail_photos_label)
        val scrollPhotos = view.findViewById<View>(R.id.scroll_detail_photos)
        val photosContainer = view.findViewById<LinearLayout>(R.id.detail_photos_container)
        val tvDescription = view.findViewById<TextView>(R.id.tv_detail_description)
        val btnNavigate = view.findViewById<View>(R.id.btn_detail_navigate)
        val btnEdit = view.findViewById<View>(R.id.btn_detail_edit)
        val btnDelete = view.findViewById<View>(R.id.btn_detail_delete)

        viewLifecycleOwner.lifecycleScope.launch {
            val location =
                withContext(Dispatchers.IO) { repo.getById(locationId) } ?: run {
                    dismiss()
                    return@launch
                }
            val photos = withContext(Dispatchers.IO) { repo.getPhotos(locationId) }

            tvTitle.text = location.name
            tvLatLng.text = "${String.format("%.5f", location.latitude)}, ${String.format("%.5f", location.longitude)}"
            tvDescription.text = location.description.ifBlank { "—" }

            if (photos.isNotEmpty()) {
                tvPhotosLabel.isVisible = true
                scrollPhotos.isVisible = true
                val size = (100 * resources.displayMetrics.density).toInt()
                val margin = (8 * resources.displayMetrics.density).toInt()
                photos.forEach { photo ->

                    photosContainer.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO

                    val img =
                        ImageView(requireContext()).apply {
                            layoutParams = LinearLayout.LayoutParams(size, size).apply { marginEnd = margin }
                            scaleType = ImageView.ScaleType.CENTER_CROP

                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                            contentDescription = null

                            setImageURI(Uri.parse(photo.filePath))
                        }
                    photosContainer.addView(img)
                }
            }

            btnNavigate.setOnClickListener {
                val uri = Uri.parse("google.navigation:q=${location.latitude},${location.longitude}&mode=d")
                val intent =
                    Intent(Intent.ACTION_VIEW, uri).apply {
                        setPackage("com.google.android.apps.maps")
                    }
                if (intent.resolveActivity(requireContext().packageManager) != null) {
                    startActivity(intent)
                } else {
                    val fallback =
                        Uri.parse(
                            "https://www.google.com/maps/dir/?api=1&destination=${location.latitude},${location.longitude}",
                        )
                    startActivity(Intent(Intent.ACTION_VIEW, fallback))
                }
            }

            btnEdit.setOnClickListener {
                dismiss()
                MarkLocationBottomSheetFragment
                    .newInstanceEdit(
                        locationId = location.id!!,
                        lat = location.latitude,
                        lng = location.longitude,
                        name = location.name,
                        description = location.description,
                    ).show(parentFragmentManager, MarkLocationBottomSheetFragment.TAG)
            }

            btnDelete.setOnClickListener {
                viewLifecycleOwner.lifecycleScope.launch {
                    withContext(Dispatchers.IO) { repo.delete(locationId) }
                    setFragmentResult(RESULT_KEY, bundleOf())
                    dismiss()
                }
            }
        }
    }

    companion object {
        const val TAG = "MarkedLocationDetailBottomSheet"
        const val RESULT_KEY = "marked_location_deleted"
        private const val ARG_LOCATION_ID = "location_id"

        fun newInstance(locationId: Long) =
            MarkedLocationDetailBottomSheetFragment().apply {
                arguments = bundleOf(ARG_LOCATION_ID to locationId)
            }
    }
}
