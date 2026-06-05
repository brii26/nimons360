package com.tit.nimonsapp.ui.customizepin

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PinDownloadTracker {
    private const val PREFS_NAME = "pin_download_state"

    private val _downloadedIds = MutableStateFlow<Set<String>>(emptySet())
    val downloadedIds: StateFlow<Set<String>> = _downloadedIds.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet("downloaded", emptySet()) ?: emptySet()
        _downloadedIds.value = saved
    }

    fun markDownloaded(
        context: Context,
        pinId: String,
    ) {
        val updated = _downloadedIds.value + pinId
        _downloadedIds.value = updated
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet("downloaded", updated)
            .apply()
    }

    fun isDownloaded(pinId: String): Boolean = pinId in _downloadedIds.value || pinId == "avatar"
}
