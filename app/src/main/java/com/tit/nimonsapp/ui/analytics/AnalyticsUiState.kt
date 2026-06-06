package com.tit.nimonsapp.ui.analytics

import com.tit.nimonsapp.data.repository.AnalyticsSummary
import com.tit.nimonsapp.ui.common.RefreshableStatefulUi
import com.tit.nimonsapp.ui.common.UiResourceMeta

data class AnalyticsUiState(
    override val meta: UiResourceMeta = UiResourceMeta(),
    override val isRefreshing: Boolean = false,
    val summary: AnalyticsSummary? = null,
) : RefreshableStatefulUi
