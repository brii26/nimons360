package com.tit.nimonsapp.ui.common

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.tit.nimonsapp.data.repository.SessionRepository
import kotlinx.coroutines.launch
import retrofit2.HttpException

abstract class AuthenticatedRefreshableViewModel<S : RefreshableStatefulUi>(
    application: Application,
    initialState: S,
) : BaseStateViewModel<S>(application, initialState),
    Refreshable {
    protected val sessionRepository = SessionRepository(application)

    protected abstract fun S.withRefreshing(isRefreshing: Boolean): S

    protected open fun S.onMissingSession(): S = withMeta(UiResourceMeta(errorMessage = "No active session")).withRefreshing(false)

    private fun friendlyError(
        throwable: Throwable,
        fallback: String,
    ): String =
        when (throwable) {
            is HttpException -> {
                when (throwable.code()) {
                    401 -> "Session expired. Please log in again."
                    403 -> "You don't have permission to do this."
                    404 -> "Resource not found."
                    500, 502, 503 -> "Server error. Please try again."
                    else -> fallback
                }
            }

            is java.net.UnknownHostException, is java.net.ConnectException -> {
                "No internet connection."
            }

            is java.net.SocketTimeoutException -> {
                "Connection timed out. Please try again."
            }

            else -> {
                fallback
            }
        }

    protected fun <T> executeAuthenticatedLoad(
        isRefresh: Boolean,
        errorMessageFallback: String,
        loader: suspend (String) -> T,
        onSuccess: S.(T) -> S,
    ) {
        viewModelScope.launch {
            updateState {
                if (isRefresh) {
                    withMeta(meta.copy(errorMessage = null)).withRefreshing(true)
                } else {
                    withMeta(UiResourceMeta(isLoading = true, errorMessage = null)).withRefreshing(false)
                }
            }

            val token = sessionRepository.getToken()
            if (token == null) {
                updateState { onMissingSession() }
                return@launch
            }

            runCatching {
                loader(token)
            }.onSuccess { data ->
                updateState {
                    onSuccess(data)
                        .withMeta(UiResourceMeta())
                        .withRefreshing(false)
                }
            }.onFailure { throwable ->
                updateState {
                    withMeta(
                        UiResourceMeta(
                            errorMessage = friendlyError(throwable, errorMessageFallback),
                        ),
                    ).withRefreshing(false)
                }
            }
        }
    }

    protected fun <T> executeAuthenticatedAction(
        errorMessageFallback: String,
        onStart: S.() -> S = { this },
        action: suspend (String) -> T,
        onSuccess: S.(T) -> S,
        afterSuccess: suspend (T) -> Unit = {},
    ) {
        viewModelScope.launch {
            updateState { onStart() }

            val token = sessionRepository.getToken()
            if (token == null) {
                updateState { onMissingSession() }
                return@launch
            }

            runCatching {
                action(token)
            }.onSuccess { data ->
                updateState {
                    onSuccess(data).withMeta(UiResourceMeta())
                }
                afterSuccess(data)
            }.onFailure { throwable ->
                updateState {
                    withMeta(
                        UiResourceMeta(
                            errorMessage = friendlyError(throwable, errorMessageFallback),
                        ),
                    )
                }
            }
        }
    }
}
