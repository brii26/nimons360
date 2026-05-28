package com.tit.nimonsapp.ui.notification

import android.app.Application
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.data.network.SendNotificationRequestDto
import com.tit.nimonsapp.ui.common.AppBottomSheetFragment
import com.tit.nimonsapp.ui.common.AuthenticatedRefreshableViewModel
import com.tit.nimonsapp.ui.common.InputFieldView
import com.tit.nimonsapp.ui.common.UiResourceMeta
import kotlinx.coroutines.launch

class BroadcastMessageBottomSheetFragment : AppBottomSheetFragment(R.layout.content_send_notification) {

    companion object {
        const val TAG = "BroadcastMessageBottomSheet"
        private const val ARG_FAMILY_ID = "family_id"

        fun newInstance(familyId: Int) =
            BroadcastMessageBottomSheetFragment().apply {
                arguments = bundleOf(ARG_FAMILY_ID to familyId)
            }
    }

    private val viewModel: BroadcastMessageViewModel by viewModels()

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

        val familyId = requireArguments().getInt(ARG_FAMILY_ID)

        view.findViewById<TextView>(R.id.tv_title)?.text = "Broadcast Message"

        val ifMessage = view.findViewById<InputFieldView>(R.id.if_message)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btn_cancel)
        val btnSend = view.findViewById<MaterialButton>(R.id.btn_send)

        view.findViewById<android.view.View>(R.id.quick_greeting_section)?.visibility = android.view.View.VISIBLE
        listOf(
            R.id.chip_good_morning to "Good Morning",
            R.id.chip_good_evening to "Good Evening",
            R.id.chip_good_night to "Good Night",
        ).forEach { (chipId, message) ->
            view.findViewById<com.google.android.material.chip.Chip>(chipId)?.setOnClickListener {
                viewModel.send(familyId, message)
            }
        }

        btnCancel.setOnClickListener { dismiss() }

        btnSend.setOnClickListener {
            val message = ifMessage.text?.toString()?.trim() ?: ""
            if (message.isBlank()) {
                ifMessage.setError("Message is required")
                return@setOnClickListener
            }
            ifMessage.setError(null)
            viewModel.send(familyId, message)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    state.meta.errorMessage?.let {
                        Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                    }
                    btnSend.isEnabled = !state.meta.isLoading
                    btnSend.text = if (state.meta.isLoading) "Sending..." else "Send"

                    if (state.isSendSuccess) {
                        viewModel.consumeSendSuccess()
                        Toast.makeText(requireContext(), "Message sent!", Toast.LENGTH_SHORT).show()
                        dismiss()
                    }
                }
            }
        }
    }
}

class BroadcastMessageViewModel(application: Application) :
    AuthenticatedRefreshableViewModel<SendNotificationUiState>(application, SendNotificationUiState()) {

    override fun SendNotificationUiState.withMeta(meta: UiResourceMeta) = copy(meta = meta)
    override fun SendNotificationUiState.withRefreshing(isRefreshing: Boolean) = copy(isRefreshing = isRefreshing)
    override fun refresh() {}

    fun send(familyId: Int, message: String) {
        executeAuthenticatedAction(
            errorMessageFallback = "Failed to send message",
            onStart = { withMeta(UiResourceMeta(isLoading = true)) },
            action = { token ->
                Api.notification.sendNotification(
                    authorization = "Bearer $token",
                    request = SendNotificationRequestDto(familyId = familyId, message = message),
                )
            },
            onSuccess = { copy(isSendSuccess = true) },
        )
    }

    fun consumeSendSuccess() {
        updateState { copy(isSendSuccess = false) }
    }
}
