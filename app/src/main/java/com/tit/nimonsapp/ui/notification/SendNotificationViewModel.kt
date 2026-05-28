package com.tit.nimonsapp.ui.notification

import android.app.Application
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.data.network.SendGreetingNotificationRequestDto
import com.tit.nimonsapp.data.network.SendNotificationRequestDto
import com.tit.nimonsapp.data.repository.FamilyRepository
import com.tit.nimonsapp.ui.common.AuthenticatedRefreshableViewModel
import com.tit.nimonsapp.ui.common.UiResourceMeta

class SendNotificationViewModel(
    application: Application,
) : AuthenticatedRefreshableViewModel<SendNotificationUiState>(application, SendNotificationUiState()) {

    private val familyRepository = FamilyRepository()

    override fun SendNotificationUiState.withMeta(meta: UiResourceMeta) = copy(meta = meta)
    override fun SendNotificationUiState.withRefreshing(isRefreshing: Boolean) = copy(isRefreshing = isRefreshing)

    override fun refresh() = loadFamilies()

    fun loadFamilies() {
        executeAuthenticatedLoad(
            isRefresh = false,
            errorMessageFallback = "Failed to load families",
            loader = { token -> familyRepository.getMyFamilies(token) },
            onSuccess = { families ->
                copy(
                    families = families,
                    selectedFamilyId = families.firstOrNull()?.id,
                )
            },
        )
    }

    fun selectFamily(familyId: Int) {
        updateState { copy(selectedFamilyId = familyId, selectedMemberId = null) }
    }

    fun setGreetMode(greet: Boolean) {
        updateState { copy(isGreetMode = greet, selectedMemberId = null) }
    }

    fun selectMember(memberId: Int) {
        updateState { copy(selectedMemberId = memberId) }
    }

    fun sendBroadcast(message: String) {
        val familyId = uiState.value.selectedFamilyId ?: return
        executeAuthenticatedAction(
            errorMessageFallback = "Failed to send message",
            onStart = { withMeta(UiResourceMeta(isLoading = true)) },
            action = { token ->
                Api.notification.sendNotification(
                    authorization = token,
                    request = SendNotificationRequestDto(familyId = familyId, message = message),
                )
            },
            onSuccess = { copy(isSendSuccess = true) },
        )
    }

    fun sendGreeting(message: String) {
        val familyId = uiState.value.selectedFamilyId ?: return
        val memberId = uiState.value.selectedMemberId ?: return
        executeAuthenticatedAction(
            errorMessageFallback = "Failed to send greeting",
            onStart = { withMeta(UiResourceMeta(isLoading = true)) },
            action = { token ->
                Api.notification.sendGreetingNotification(
                    authorization = token,
                    request = SendGreetingNotificationRequestDto(
                        familyId = familyId,
                        targetUserId = memberId,
                        message = message,
                    ),
                )
            },
            onSuccess = { copy(isSendSuccess = true) },
        )
    }

    fun consumeSendSuccess() {
        updateState { copy(isSendSuccess = false) }
    }
}
