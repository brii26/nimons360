package com.tit.nimonsapp.ui.notification

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.tit.nimonsapp.R
import com.tit.nimonsapp.ui.common.AppBottomSheetFragment
import kotlinx.coroutines.launch
import java.util.Calendar

class SendNotificationBottomSheetFragment : AppBottomSheetFragment(R.layout.content_send_notification) {

    companion object {
        const val TAG = "SendNotificationBottomSheet"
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val chipGroupFamilies = view.findViewById<ChipGroup>(R.id.chip_group_families)
        val toggleRecipient = view.findViewById<MaterialButtonToggleGroup>(R.id.toggle_recipient)
        val btnBroadcast = view.findViewById<MaterialButton>(R.id.btn_broadcast)
        val layoutMemberSelector = view.findViewById<LinearLayout>(R.id.layout_member_selector)
        val chipGroupMembers = view.findViewById<ChipGroup>(R.id.chip_group_members)
        val chipMorning = view.findViewById<Chip>(R.id.chip_morning)
        val chipAfternoon = view.findViewById<Chip>(R.id.chip_afternoon)
        val chipNight = view.findViewById<Chip>(R.id.chip_night)
        val etMessage = view.findViewById<EditText>(R.id.et_message)
        val btnSend = view.findViewById<MaterialButton>(R.id.btn_send)

        toggleRecipient.check(R.id.btn_broadcast)
        highlightCurrentGreeting(chipMorning, chipAfternoon, chipNight)

        chipMorning.setOnClickListener { etMessage.setText("Good Morning! ☀️ Hope you have a wonderful day ahead.") }
        chipAfternoon.setOnClickListener { etMessage.setText("Good Afternoon! 🌤️ Hope your day is going well.") }
        chipNight.setOnClickListener { etMessage.setText("Good Night! 🌙 Rest well and take care.") }

        toggleRecipient.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                val isGreet = checkedId == R.id.btn_greet
                viewModel.setGreetMode(isGreet)
                layoutMemberSelector.isVisible = isGreet
            }
        }

        btnSend.setOnClickListener {
            val message = etMessage.text?.toString()?.trim() ?: ""
            if (message.isBlank()) {
                etMessage.error = "Message is required"
                return@setOnClickListener
            }
            val state = viewModel.uiState.value
            if (state.isGreetMode) {
                if (state.selectedMemberId == null) {
                    Toast.makeText(requireContext(), "Please select a member to greet", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                viewModel.sendGreeting(message)
            } else {
                viewModel.sendBroadcast(message)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    state.meta.errorMessage?.let {
                        Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                    }

                    btnSend.isEnabled = !state.meta.isLoading
                    btnSend.text = if (state.meta.isLoading) "Sending..." else "Send"

                    if (state.families.isNotEmpty() && chipGroupFamilies.childCount == 0) {
                        state.families.forEach { family ->
                            val chip = Chip(requireContext()).apply {
                                text = family.name
                                isCheckable = true
                                tag = family.id
                            }
                            chipGroupFamilies.addView(chip)
                            if (family.id == state.selectedFamilyId) chip.isChecked = true
                        }
                        chipGroupFamilies.setOnCheckedStateChangeListener { group, _ ->
                            val selected = group.checkedChipId
                            if (selected != View.NO_ID) {
                                val chip = group.findViewById<Chip>(selected)
                                (chip?.tag as? Int)?.let { viewModel.selectFamily(it) }
                            }
                        }
                    }

                    val selectedFamily = state.families.find { it.id == state.selectedFamilyId }
                    val members = selectedFamily?.members?.filter { it.id != null } ?: emptyList()

                    if (state.isGreetMode) {
                        chipGroupMembers.removeAllViews()
                        members.forEach { member ->
                            val chip = Chip(requireContext()).apply {
                                text = member.fullName
                                isCheckable = true
                                tag = member.id
                            }
                            chipGroupMembers.addView(chip)
                            if (member.id == state.selectedMemberId) chip.isChecked = true
                        }
                        chipGroupMembers.setOnCheckedStateChangeListener { group, _ ->
                            val selected = group.checkedChipId
                            if (selected != View.NO_ID) {
                                val chip = group.findViewById<Chip>(selected)
                                (chip?.tag as? Int)?.let { viewModel.selectMember(it) }
                            }
                        }
                    }

                    if (state.isSendSuccess) {
                        viewModel.consumeSendSuccess()
                        Toast.makeText(requireContext(), "Message sent!", Toast.LENGTH_SHORT).show()
                        dismiss()
                    }
                }
            }
        }

        viewModel.loadFamilies()
    }

    private fun highlightCurrentGreeting(morning: Chip, afternoon: Chip, night: Chip) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour in 5..11 -> morning.isChecked = true
            hour in 12..17 -> afternoon.isChecked = true
            else -> night.isChecked = true
        }
    }
}
