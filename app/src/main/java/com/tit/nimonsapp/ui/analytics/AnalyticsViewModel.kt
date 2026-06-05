package com.tit.nimonsapp.ui.analytics

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.tit.nimonsapp.data.repository.LocationHistoryRepository
import com.tit.nimonsapp.ui.common.BaseStateViewModel
import com.tit.nimonsapp.ui.common.UiResourceMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AnalyticsViewModel(
    application: Application,
) : BaseStateViewModel<AnalyticsUiState>(application, AnalyticsUiState()) {
    private val repository = LocationHistoryRepository(application)

    override fun AnalyticsUiState.withMeta(meta: UiResourceMeta) = copy(meta = meta)

    fun loadAnalytics() {
        updateState { withMeta(UiResourceMeta(isLoading = true)) }
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { repository.getSummary() }
            }.onSuccess { summary ->
                updateState { copy(summary = summary, meta = UiResourceMeta()) }
            }.onFailure { e ->
                updateState { withMeta(UiResourceMeta(errorMessage = e.message ?: "Failed to load analytics")) }
            }
        }
    }

    fun exportCsv(onIntent: (android.content.Intent) -> Unit) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { repository.exportCsv() }
            }.onSuccess(onIntent)
        }
    }
}
