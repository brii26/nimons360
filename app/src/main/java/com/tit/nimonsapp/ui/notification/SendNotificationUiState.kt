package com.tit.nimonsapp.ui.notification

import com.tit.nimonsapp.data.network.GetMyFamiliesResponseDto
import com.tit.nimonsapp.ui.common.RefreshableStatefulUi
import com.tit.nimonsapp.ui.common.UiResourceMeta

data class SendNotificationUiState(
    override val meta: UiResourceMeta = UiResourceMeta(),
    override val isRefreshing: Boolean = false,
    val families: List<GetMyFamiliesResponseDto> = emptyList(),
    val selectedFamilyId: Int? = null,
    val isGreetMode: Boolean = false,
    val selectedMemberId: Int? = null,
    val isSendSuccess: Boolean = false,
) : RefreshableStatefulUi
