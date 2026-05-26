package com.tit.nimonsapp.ui.customizepin

import androidx.annotation.DrawableRes

data class PinOption(
    val id: String,
    val label: String,
    val url: String?,
    @DrawableRes val localDrawable: Int? = null,
    val isAvatar: Boolean = false,
)
