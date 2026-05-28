package com.tit.nimonsapp.ui.notification

import com.tit.nimonsapp.ui.common.RefreshableStatefulUi
import com.tit.nimonsapp.ui.common.UiResourceMeta

data class SendNotificationUiState(
    override val meta: UiResourceMeta = UiResourceMeta(),
    override val isRefreshing: Boolean = false,
    val isSendSuccess: Boolean = false,
) : RefreshableStatefulUi
