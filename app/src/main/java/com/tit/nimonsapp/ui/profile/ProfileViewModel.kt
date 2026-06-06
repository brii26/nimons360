package com.tit.nimonsapp.ui.profile

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.data.repository.AuthRepository
import com.tit.nimonsapp.ui.common.AuthenticatedRefreshableViewModel
import com.tit.nimonsapp.ui.common.UiResourceMeta
import kotlinx.coroutines.launch

class ProfileViewModel(
    application: Application,
) : AuthenticatedRefreshableViewModel<ProfileUiState>(application, ProfileUiState()) {
    private val authRepository = AuthRepository()

    init {
        updateState {
            copy(
                isLocationSharingEnabled = sessionRepository.isLocationSharingEnabled(),
                isNotificationsEnabled = sessionRepository.isNotificationsEnabled(),
            )
        }
    }

    override fun ProfileUiState.withMeta(meta: UiResourceMeta): ProfileUiState = copy(meta = meta)

    override fun ProfileUiState.withRefreshing(isRefreshing: Boolean): ProfileUiState = copy(isRefreshing = isRefreshing)

    override fun ProfileUiState.onMissingSession(): ProfileUiState =
        copy(
            meta = UiResourceMeta(errorMessage = "No active session"),
            isLoggedOut = true,
            isRefreshing = false,
        )

    fun loadProfile() {
        loadProfile(isRefresh = false)
    }

    override fun refresh() {
        loadProfile(isRefresh = true)
    }

    private fun loadProfile(isRefresh: Boolean) {
        executeAuthenticatedLoad(
            isRefresh = isRefresh,
            errorMessageFallback = "Failed to load profile",
            loader = { token -> authRepository.getMe(token) },
            onSuccess = { profile -> copy(profile = profile) },
        )
    }

    fun updateFullName(fullName: String) {
        if (fullName.isBlank()) {
            updateState {
                withMeta(meta.copy(errorMessage = "Full name must not be empty"))
            }
            return
        }

        if (fullName.trim().length > 100) {
            updateState {
                withMeta(meta.copy(errorMessage = "Full name must be 100 characters or less"))
            }
            return
        }

        executeAuthenticatedAction(
            errorMessageFallback = "Failed to update profile",
            onStart = {
                withMeta(UiResourceMeta(isLoading = true, errorMessage = null))
            },
            action = { token -> authRepository.updateMe(token, fullName.trim()) },
            onSuccess = { updated ->
                copy(
                    profile =
                        profile?.copy(
                            fullName = updated.fullName,
                            updatedAt = updated.updatedAt,
                            profileImageUrl = updated.profileImageUrl,
                        ),
                )
            },
        )
    }

    fun logout() {
        viewModelScope.launch {
            val token = sessionRepository.getBearerToken()
            if (token != null) {
                runCatching { Api.notification.unsubscribeNotification(token) }
            }
            sessionRepository.clearFcmToken()
            sessionRepository.clearToken()
            updateState {
                copy(isLoggedOut = true)
            }
        }
    }

    fun consumeLogout() {
        updateState {
            copy(isLoggedOut = false)
        }
    }

    fun toggleLocationSharing(enabled: Boolean) {
        sessionRepository.saveLocationSharingEnabled(enabled)
        updateState {
            copy(isLocationSharingEnabled = enabled)
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        sessionRepository.saveNotificationsEnabled(enabled)
        updateState { copy(isNotificationsEnabled = enabled) }

        viewModelScope.launch {
            val token = sessionRepository.getBearerToken() ?: return@launch
            val fcmToken = sessionRepository.getFcmToken() ?: return@launch
            runCatching {
                if (enabled) {
                    Api.notification.subscribeNotification(
                        authorization = token,
                        request =
                            com.tit.nimonsapp.data.network
                                .SubscribeNotificationRequestDto(fcmToken = fcmToken),
                    )
                } else {
                    Api.notification.unsubscribeNotification(token)
                }
            }
        }
    }

    fun uploadProfilePhoto(
        byteArray: ByteArray,
        fileName: String,
    ) {
        executeAuthenticatedAction(
            errorMessageFallback = "Failed to upload photo",
            onStart = {
                withMeta(UiResourceMeta(isLoading = true, errorMessage = null))
            },
            action = { token ->
                authRepository.uploadProfilePhoto(token, byteArray, fileName)
            },
            onSuccess = { updated ->
                copy(
                    profile =
                        profile?.copy(
                            profileImageUrl = updated.profileImageUrl,
                            updatedAt = updated.updatedAt,
                            fullName = updated.fullName,
                        ),
                ).also {
                    // Force refresh profile from server to ensure we have the absolute latest state
                    loadProfile(isRefresh = false)
                }
            },
        )
    }
}
