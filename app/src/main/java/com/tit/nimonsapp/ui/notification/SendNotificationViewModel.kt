package com.tit.nimonsapp.ui.notification

import android.app.Application
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.data.network.SendGreetingNotificationRequestDto
import com.tit.nimonsapp.ui.common.AuthenticatedRefreshableViewModel
import com.tit.nimonsapp.ui.common.UiResourceMeta

class SendNotificationViewModel(
    application: Application,
) : AuthenticatedRefreshableViewModel<SendNotificationUiState>(application, SendNotificationUiState()) {
    override fun SendNotificationUiState.withMeta(meta: UiResourceMeta) = copy(meta = meta)

    override fun SendNotificationUiState.withRefreshing(isRefreshing: Boolean) = copy(isRefreshing = isRefreshing)

    override fun refresh() {}

    fun send(
        familyId: Int,
        targetUserId: Int,
        message: String,
    ) {
        executeAuthenticatedAction(
            errorMessageFallback = "Failed to send message",
            onStart = { withMeta(UiResourceMeta(isLoading = true)) },
            action = { token ->
                Api.notification.sendGreetingNotification(
                    authorization = "Bearer $token",
                    request =
                        SendGreetingNotificationRequestDto(
                            familyId = familyId,
                            targetUserId = targetUserId,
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
