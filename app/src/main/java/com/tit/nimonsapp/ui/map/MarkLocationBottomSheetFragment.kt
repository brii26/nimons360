package com.tit.nimonsapp.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.repository.MarkedLocationRepository
import com.tit.nimonsapp.model.LocationPhoto
import com.tit.nimonsapp.ui.common.AppBottomSheetFragment
import com.tit.nimonsapp.ui.common.InputFieldView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MarkLocationBottomSheetFragment : AppBottomSheetFragment(R.layout.content_mark_location) {
    companion object {
        const val TAG = "MarkLocationBottomSheet"
        const val RESULT_KEY = "mark_location_saved"
        private const val ARG_LAT = "lat"
        private const val ARG_LNG = "lng"
        private const val ARG_LOCATION_ID = "location_id"
        private const val ARG_NAME = "name"
        private const val ARG_DESCRIPTION = "description"

        fun newInstance(
            lat: Double,
            lng: Double,
        ) = MarkLocationBottomSheetFragment().apply {
            arguments = bundleOf(ARG_LAT to lat, ARG_LNG to lng)
        }

        fun newInstanceEdit(
            locationId: Long,
            lat: Double,
            lng: Double,
            name: String,
            description: String,
        ) = MarkLocationBottomSheetFragment().apply {
            arguments =
                bundleOf(
                    ARG_LAT to lat,
                    ARG_LNG to lng,
                    ARG_LOCATION_ID to locationId,
                    ARG_NAME to name,
                    ARG_DESCRIPTION to description,
                )
        }
    }

    private val viewModel: MarkLocationViewModel by viewModels()

    private val selectedPhotoUris = mutableListOf<Uri>()
    private val existingPhotos = mutableListOf<LocationPhoto>()
    private val deletePhotoIds = mutableListOf<Long>()
    private var pendingCameraUri: Uri? = null
    private var photosContainer: LinearLayout? = null
    private var scrollSelectedPhotos: View? = null

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            selectedPhotoUris.addAll(uris)
            renderPhotos()
        }

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) pendingCameraUri?.let { selectedPhotoUris.add(it) }
            renderPhotos()
        }

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) launchCamera()
        }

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

        val lat = arguments?.getDouble(ARG_LAT) ?: 0.0
        val lng = arguments?.getDouble(ARG_LNG) ?: 0.0
        val locationId = arguments?.getLong(ARG_LOCATION_ID, -1L).takeIf { it != -1L }
        val existingName = arguments?.getString(ARG_NAME)
        val existingDescription = arguments?.getString(ARG_DESCRIPTION)

        val etLatitude = view.findViewById<EditText>(R.id.et_latitude)
        val etLongitude = view.findViewById<EditText>(R.id.et_longitude)
        val ifName = view.findViewById<InputFieldView>(R.id.if_name)
        val etDescription = view.findViewById<EditText>(R.id.et_description)
        val btnCamera = view.findViewById<MaterialButton>(R.id.btn_camera)
        val btnGallery = view.findViewById<MaterialButton>(R.id.btn_gallery)
        val btnSave = view.findViewById<MaterialButton>(R.id.btn_save)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btn_cancel)
        scrollSelectedPhotos = view.findViewById(R.id.scroll_selected_photos)
        photosContainer = view.findViewById(R.id.selected_photos_container)

        etLatitude.setText(String.format("%.6f", lat))
        etLongitude.setText(String.format("%.6f", lng))

        if (locationId != null) {
            ifName.setText(existingName)
            etDescription.setText(existingDescription)
            btnSave.text = "Save Changes"

            viewLifecycleOwner.lifecycleScope.launch {
                val photos =
                    withContext(Dispatchers.IO) {
                        MarkedLocationRepository(requireContext()).getPhotos(locationId)
                    }
                existingPhotos.addAll(photos)
                renderPhotos()
            }
        }

        btnCamera.setOnClickListener {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED
            ) {
                launchCamera()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        btnGallery.setOnClickListener {
            galleryLauncher.launch("image/*")
        }

        btnSave.setOnClickListener {
            val name = ifName.text?.toString()?.trim() ?: ""
            if (name.isBlank()) {
                ifName.setError("Name is required")
                return@setOnClickListener
            }
            if (name.length > 100) {
                ifName.setError("Name must be 100 characters or fewer")
                return@setOnClickListener
            }
            ifName.setError(null)
            val description = etDescription.text?.toString()?.trim() ?: ""
            if (description.length > 500) {
                ifName.setError("Description must be 500 characters or fewer")
                return@setOnClickListener
            }
            if (locationId != null) {
                viewModel.update(locationId, lat, lng, name, description, selectedPhotoUris.toList(), deletePhotoIds.toList())
            } else {
                viewModel.save(lat, lng, name, description, selectedPhotoUris.toList())
            }
        }

        btnCancel.setOnClickListener { dismiss() }

        viewModel.saveSuccess.observe(viewLifecycleOwner) { success ->
            if (success) {
                setFragmentResult(RESULT_KEY, bundleOf())
                dismiss()
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            btnSave.isEnabled = !loading
            btnSave.text =
                if (loading) {
                    "Saving..."
                } else if (locationId != null) {
                    "Save Changes"
                } else {
                    "Save Location"
                }
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) ifName.setError(msg)
        }
    }

    private fun renderPhotos() {
        val container = photosContainer ?: return
        val scroll = scrollSelectedPhotos ?: return
        container.removeAllViews()

        val hasAny = existingPhotos.isNotEmpty() || selectedPhotoUris.isNotEmpty()
        scroll.isVisible = hasAny
        if (!hasAny) return

        val size = (80 * resources.displayMetrics.density).toInt()
        val margin = (8 * resources.displayMetrics.density).toInt()
        val btnSize = (48 * resources.displayMetrics.density).toInt()

        existingPhotos.forEachIndexed { index, photo ->
            container.addView(
                buildPhotoItem(Uri.parse(photo.filePath), size, margin, btnSize, index + 1) {
                    photo.id?.let { id -> deletePhotoIds.add(id) }
                    existingPhotos.remove(photo)
                    renderPhotos()
                },
            )
        }

        val existingCount = existingPhotos.size
        selectedPhotoUris.forEachIndexed { index, uri ->
            container.addView(
                buildPhotoItem(uri, size, margin, btnSize, existingCount + index + 1) {
                    selectedPhotoUris.remove(uri)
                    renderPhotos()
                },
            )
        }
    }

    private fun buildPhotoItem(
        uri: Uri,
        size: Int,
        margin: Int,
        btnSize: Int,
        itemIndex: Int, // Added index parameter
        onRemove: () -> Unit,
    ): FrameLayout =
        FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(size, size).apply { marginEnd = margin }
            contentDescription = "Photo item $itemIndex" // Unique item container label
            clipChildren = false
            clipToPadding = false

            addView(
                ImageView(requireContext()).apply {
                    layoutParams =
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                        )
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    setImageURI(uri)
                },
            )

            addView(
                ImageView(requireContext()).apply {
                    layoutParams =
                        FrameLayout.LayoutParams(btnSize, btnSize).apply {
                            gravity = android.view.Gravity.TOP or android.view.Gravity.END
                            topMargin = (resources.displayMetrics.density).toInt()
                            rightMargin = (resources.displayMetrics.density).toInt()
                        }
                    setImageResource(R.drawable.ic_remove_circle)

                    // LINE FIX: Dynamic description string solves the scanner duplicate warning
                    contentDescription = "Remove photo $itemIndex"

                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                    setOnClickListener { onRemove() }
                },
            )
        }

    private fun launchCamera() {
        val cacheDir = File(requireContext().cacheDir, "camera").also { it.mkdirs() }
        val photoFile = File(cacheDir, "${System.currentTimeMillis()}.jpg")
        val uri =
            FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                photoFile,
            )
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }
}
