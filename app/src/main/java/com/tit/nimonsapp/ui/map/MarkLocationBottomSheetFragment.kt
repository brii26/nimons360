package com.tit.nimonsapp.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.tit.nimonsapp.R
import com.tit.nimonsapp.ui.common.AppBottomSheetFragment
import com.tit.nimonsapp.ui.common.InputFieldView
import java.io.File

class MarkLocationBottomSheetFragment : AppBottomSheetFragment(R.layout.content_mark_location) {
    companion object {
        const val TAG = "MarkLocationBottomSheet"
        const val RESULT_KEY = "mark_location_saved"
        private const val ARG_LAT = "lat"
        private const val ARG_LNG = "lng"

        fun newInstance(lat: Double, lng: Double) =
            MarkLocationBottomSheetFragment().apply {
                arguments = bundleOf(ARG_LAT to lat, ARG_LNG to lng)
            }
    }

    private val viewModel: MarkLocationViewModel by viewModels()

    private val selectedPhotoUris = mutableListOf<Uri>()
    private var pendingCameraUri: Uri? = null

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            selectedPhotoUris.addAll(uris)
            updatePhotoCount()
        }

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) pendingCameraUri?.let { selectedPhotoUris.add(it) }
            updatePhotoCount()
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val lat = arguments?.getDouble(ARG_LAT) ?: 0.0
        val lng = arguments?.getDouble(ARG_LNG) ?: 0.0

        val etLatitude = view.findViewById<EditText>(R.id.et_latitude)
        val etLongitude = view.findViewById<EditText>(R.id.et_longitude)
        val ifName = view.findViewById<InputFieldView>(R.id.if_name)
        val etDescription = view.findViewById<EditText>(R.id.et_description)
        val tvPhotoCount = view.findViewById<TextView>(R.id.tv_photo_count)
        val btnCamera = view.findViewById<MaterialButton>(R.id.btn_camera)
        val btnGallery = view.findViewById<MaterialButton>(R.id.btn_gallery)
        val btnSave = view.findViewById<MaterialButton>(R.id.btn_save)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btn_cancel)

        etLatitude.setText(String.format("%.6f", lat))
        etLongitude.setText(String.format("%.6f", lng))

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
            ifName.setError(null)
            val description = etDescription.text?.toString()?.trim() ?: ""
            viewModel.save(lat, lng, name, description, selectedPhotoUris.toList())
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
            btnSave.text = if (loading) "Saving..." else "Save Location"
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { msg ->
            if (msg != null) ifName.setError(msg)
        }
    }

    private fun launchCamera() {
        val cacheDir = File(requireContext().cacheDir, "camera").also { it.mkdirs() }
        val photoFile = File(cacheDir, "${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            photoFile,
        )
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    private fun updatePhotoCount() {
        val count = selectedPhotoUris.size
        view?.findViewById<TextView>(R.id.tv_photo_count)?.apply {
            if (count > 0) {
                text = "$count photo(s) selected"
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }
    }
}
