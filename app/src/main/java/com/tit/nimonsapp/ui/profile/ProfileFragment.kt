package com.tit.nimonsapp.ui.profile

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import coil.load
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.R
import com.tit.nimonsapp.databinding.FragmentProfileBinding
import kotlinx.coroutines.launch
import java.io.File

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

    private fun handleImageSelected(uri: Uri) {
        val inputStream = requireContext().contentResolver.openInputStream(uri)
        val bytes = inputStream?.readBytes()
        if (bytes != null) {
            viewModel.uploadProfilePhoto(bytes, "profile_photo.jpg")
        }
        inputStream?.close()
    }

    private fun showImagePicker() {
        val options = arrayOf("Take Photo", "Choose from Gallery")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Change Profile Photo")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openCamera()
                    1 -> openGallery()
                }
            }.show()
    }

    private fun openGallery() {
        pickImageLauncher.launch("image/*")
    }

    private fun openCamera() {
        val tempFile = File.createTempFile("temp_image", ".jpg", requireContext().cacheDir)
        tempImageUri =
            FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                tempFile,
            )
        takePictureLauncher.launch(tempImageUri!!)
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

        requireBinding().editAvatarButton.setOnClickListener {
            showImagePicker()
        }

        requireBinding().editNameButton.setOnClickListener {
            EditNameBottomSheetFragment().show(childFragmentManager, null)
        }

        requireBinding().locationSharingSwitch.setOnCheckedChangeListener { _, isChecked ->
            viewModel.toggleLocationSharing(isChecked)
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
                    requireBinding().locationSharingSwitch.isChecked = state.isLocationSharingEnabled

                    state.profile?.let { profile ->
                        requireBinding().profileName.text = if (profile.fullName.length > 40) profile.fullName.take(40) + "…" else profile.fullName
                        requireBinding().profileEmail.text = profile.email

                        if (profile.profileImageUrl != null) {
                            requireBinding().profileAvatar.setImage { imageView ->
                                val fullUrl = Api.getFullUrl(profile.profileImageUrl)
                                val finalUrl = if (fullUrl?.contains("?") == true) {
                                    "$fullUrl&t=${System.currentTimeMillis()}"
                                } else {
                                    "$fullUrl?t=${System.currentTimeMillis()}"
                                }
                                imageView.load(finalUrl) {
                                    crossfade(true)
                                    memoryCachePolicy(coil.request.CachePolicy.DISABLED)
                                    diskCachePolicy(coil.request.CachePolicy.DISABLED)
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
