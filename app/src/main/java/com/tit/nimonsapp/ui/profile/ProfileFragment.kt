package com.tit.nimonsapp.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import coil.load
import coil.transform.CircleCropTransformation
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.databinding.FragmentProfileBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

class ProfileFragment : Fragment() {
    private var binding: FragmentProfileBinding? = null

    private fun requireBinding(): FragmentProfileBinding = requireNotNull(binding)

    private val viewModel: ProfileViewModel by viewModels()

    private var tempImageUri: Uri? = null

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let { handleImageSelected(it) }
        }

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                tempImageUri?.let { handleImageSelected(it) }
            }
        }

    private val requestCameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                openCamera()
            } else {
                Toast.makeText(requireContext(), "Camera permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    private fun handleImageSelected(uri: Uri) {
        lifecycleScope.launch {
            try {
                val bytes =
                    withContext(Dispatchers.IO) {
                        val inputStream = requireContext().contentResolver.openInputStream(uri) ?: return@withContext null
                        val originalBitmap = BitmapFactory.decodeStream(inputStream)
                        inputStream.close()

                        if (originalBitmap != null) {
                            // Handle rotation
                            val rotatedBitmap =
                                try {
                                    val exifInputStream = requireContext().contentResolver.openInputStream(uri)
                                    val exif = if (exifInputStream != null) ExifInterface(exifInputStream) else null
                                    exifInputStream?.close()

                                    val orientation =
                                        exif?.getAttributeInt(
                                            ExifInterface.TAG_ORIENTATION,
                                            ExifInterface.ORIENTATION_NORMAL,
                                        ) ?: ExifInterface.ORIENTATION_NORMAL

                                    val matrix = Matrix()
                                    when (orientation) {
                                        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                                        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                                        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                                    }

                                    if (!matrix.isIdentity) {
                                        Bitmap.createBitmap(
                                            originalBitmap,
                                            0,
                                            0,
                                            originalBitmap.width,
                                            originalBitmap.height,
                                            matrix,
                                            true,
                                        )
                                    } else {
                                        originalBitmap
                                    }
                                } catch (e: Exception) {
                                    originalBitmap
                                }

                            // Resize if too large (e.g., max 1024px)
                            val maxSize = 1024
                            val ratio =
                                Math.min(
                                    maxSize.toFloat() / rotatedBitmap.width,
                                    maxSize.toFloat() / rotatedBitmap.height,
                                )

                            val finalBitmap =
                                if (ratio < 1.0) {
                                    Bitmap.createScaledBitmap(
                                        rotatedBitmap,
                                        (rotatedBitmap.width * ratio).toInt(),
                                        (rotatedBitmap.height * ratio).toInt(),
                                        true,
                                    )
                                } else {
                                    rotatedBitmap
                                }

                            val outputStream = ByteArrayOutputStream()
                            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                            outputStream.toByteArray()
                        } else {
                            null
                        }
                    }

                if (bytes != null) {
                    viewModel.uploadProfilePhoto(bytes, "profile_photo.jpg")
                }
            } catch (e: Exception) {
                android.util.Log.e("ProfileFragment", "Failed to process image", e)
                Toast.makeText(requireContext(), "Failed to process image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showImagePicker() {
        val options = arrayOf("Take Photo", "Choose from Gallery")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Change Profile Photo")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> checkCameraPermissionAndOpen()
                    1 -> openGallery()
                }
            }.show()
    }

    private fun checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openGallery() {
        pickImageLauncher.launch("image/*")
    }

    private fun openCamera() {
        try {
            // Using external cache dir as it's more compatible with camera apps
            val tempFile = File(requireContext().externalCacheDir, "temp_profile_image.jpg")
            if (tempFile.exists()) tempFile.delete()
            tempFile.createNewFile()

            val authority = "${requireContext().packageName}.fileprovider"
            tempImageUri = FileProvider.getUriForFile(requireContext(), authority, tempFile)
            takePictureLauncher.launch(tempImageUri!!)
        } catch (e: Exception) {
            android.util.Log.e("ProfileFragment", "Failed to open camera", e)
            Toast.makeText(requireContext(), "Failed to open camera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentProfileBinding.inflate(inflater, container, false)
        return requireBinding().root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.loadProfile()

        requireBinding().profileAvatarContainer.setOnClickListener {
            showImagePicker()
        }

        requireBinding().editNameButton.setOnClickListener {
            EditNameBottomSheetFragment().show(childFragmentManager, null)
        }

        requireBinding().locationSharingSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.toggleLocationSharing(isChecked)
        }

        requireBinding().notificationsSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.toggleNotifications(isChecked)
        }

        requireBinding().analyticsButton.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_analyticsFragment)
        }

        requireBinding().backHomeButton.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_homeFragment)
        }

        requireBinding().logoutButton.setOnClickListener {
            SignOutModalFragment(onConfirm = { viewModel.logout() })
                .show(childFragmentManager, null)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    state.meta.errorMessage?.let {
                        Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                    }

                    requireBinding().locationSharingSwitch.isChecked = state.isLocationSharingEnabled
                    requireBinding().notificationsSwitch.isChecked = state.isNotificationsEnabled

                    state.profile?.let { profile ->
                        requireBinding().profileName.text =
                            if (profile.fullName.length > 40) profile.fullName.take(40) + "…" else profile.fullName
                        requireBinding().profileEmail.text = profile.email

                        if (profile.profileImageUrl != null) {
                            requireBinding().profileAvatar.setImage { imageView ->
                                val fullUrl = Api.getFullUrl(profile.profileImageUrl)
                                val finalUrl =
                                    if (fullUrl?.contains("?") == true) {
                                        "$fullUrl&t=${System.currentTimeMillis()}"
                                    } else {
                                        "$fullUrl?t=${System.currentTimeMillis()}"
                                    }
                                imageView.load(finalUrl) {
                                    crossfade(true)
                                    transformations(CircleCropTransformation())
                                    placeholder(R.drawable.ic_person)
                                    error(R.drawable.ic_person)
                                }
                            }
                        } else {
                            requireBinding().profileAvatar.setLetter(
                                profile.fullName.firstOrNull()?.toString() ?: "?",
                                requireContext().getColor(R.color.profile_avatar_blue),
                            )
                        }
                    }

                    if (state.isLoggedOut) {
                        viewModel.consumeLogout()
                        findNavController().navigate(R.id.action_profileFragment_to_loginFragment)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }
}
