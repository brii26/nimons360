package com.tit.nimonsapp.ui.notification

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.tit.nimonsapp.R
import com.tit.nimonsapp.ui.common.AppBottomSheetFragment
import com.tit.nimonsapp.ui.common.InputFieldView
import kotlinx.coroutines.launch

class SendNotificationBottomSheetFragment : AppBottomSheetFragment(R.layout.content_send_notification) {
    companion object {
        const val TAG = "SendNotificationBottomSheet"
        private const val ARG_FAMILY_ID = "family_id"
        private const val ARG_TARGET_USER_ID = "target_user_id"

        fun newInstance(
            familyId: Int,
            targetUserId: Int,
        ) = SendNotificationBottomSheetFragment().apply {
            arguments = bundleOf(ARG_FAMILY_ID to familyId, ARG_TARGET_USER_ID to targetUserId)
        }
    }

    private val viewModel: SendNotificationViewModel by viewModels()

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

        val familyId = requireArguments().getInt(ARG_FAMILY_ID)
        val targetUserId = requireArguments().getInt(ARG_TARGET_USER_ID)

        val ifMessage = view.findViewById<InputFieldView>(R.id.if_message)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btn_cancel)
        val btnSend = view.findViewById<MaterialButton>(R.id.btn_send)

        btnCancel.setOnClickListener { dismiss() }

        btnSend.setOnClickListener {
            val message = ifMessage.text?.toString()?.trim() ?: ""
            if (message.isBlank()) {
                ifMessage.setError("Message is required")
                return@setOnClickListener
            }
            if (message.length > 500) {
                ifMessage.setError("Message must be 500 characters or fewer")
                return@setOnClickListener
            }
            ifMessage.setError(null)
            viewModel.send(familyId, targetUserId, message)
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
