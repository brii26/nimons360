package com.tit.nimonsapp.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException

private const val SHARED_PREFS_NAME = "encrypted_session"

class SessionRepository(
    private val context: Context,
) {
    companion object {
        private const val TOKEN_KEY = "token"
        private const val FCM_TOKEN_KEY = "fcm_token"
        private const val LOCATION_SHARING_KEY = "location_sharing_enabled"
        private const val NOTIFICATIONS_ENABLED_KEY = "notifications_enabled"
        private const val USER_EMAIL_KEY = "user_email"
        private const val USER_FULL_NAME_KEY = "user_full_name"
        private const val USER_PROFILE_IMAGE_URL_KEY = "user_profile_image_url"
    }

    private val masterKey: MasterKey by lazy {
        MasterKey
            .Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val encryptedSharedPreferences: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            SHARED_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val _tokenFlow = MutableStateFlow<String?>(null)
    val tokenFlow: Flow<String?> = _tokenFlow.asStateFlow()

    private val _locationSharingFlow = MutableStateFlow(true)
    val locationSharingFlow: Flow<Boolean> = _locationSharingFlow.asStateFlow()

    init {
        _tokenFlow.value = getToken()
        _locationSharingFlow.value = isLocationSharingEnabled()
    }

    fun saveToken(token: String) {
        encryptedSharedPreferences.edit().putString(TOKEN_KEY, token).apply()
        _tokenFlow.value = token
    }

    fun getToken(): String? = encryptedSharedPreferences.getString(TOKEN_KEY, null)

    fun clearToken() {
        encryptedSharedPreferences.edit().remove(TOKEN_KEY).apply()
        _tokenFlow.value = null
    }

    fun hasToken(): Boolean = getToken() != null

    fun getBearerToken(): String? {
        val token = getToken() ?: return null
        return "Bearer $token"
    }

    fun saveFcmToken(token: String) {
        encryptedSharedPreferences.edit().putString(FCM_TOKEN_KEY, token).apply()
    }

    fun getFcmToken(): String? = encryptedSharedPreferences.getString(FCM_TOKEN_KEY, null)

    fun clearFcmToken() {
        encryptedSharedPreferences.edit().remove(FCM_TOKEN_KEY).apply()
    }

    fun isLocationSharingEnabled(): Boolean = encryptedSharedPreferences.getBoolean(LOCATION_SHARING_KEY, true)

    fun saveLocationSharingEnabled(enabled: Boolean) {
        encryptedSharedPreferences.edit().putBoolean(LOCATION_SHARING_KEY, enabled).apply()
        _locationSharingFlow.value = enabled
    }

    fun isNotificationsEnabled(): Boolean = encryptedSharedPreferences.getBoolean(NOTIFICATIONS_ENABLED_KEY, true)

    fun saveNotificationsEnabled(enabled: Boolean) {
        encryptedSharedPreferences.edit().putBoolean(NOTIFICATIONS_ENABLED_KEY, enabled).apply()
    }

    fun saveUserEmail(email: String) {
        encryptedSharedPreferences.edit().putString(USER_EMAIL_KEY, email).apply()
    }

    fun getUserEmail(): String? = encryptedSharedPreferences.getString(USER_EMAIL_KEY, null)

    fun saveCachedFullName(name: String) {
        encryptedSharedPreferences.edit().putString(USER_FULL_NAME_KEY, name).apply()
    }

    fun getCachedFullName(): String? = encryptedSharedPreferences.getString(USER_FULL_NAME_KEY, null)

    fun saveCachedProfileImageUrl(url: String?) {
        encryptedSharedPreferences.edit().putString(USER_PROFILE_IMAGE_URL_KEY, url ?: "").apply()
    }

    fun getCachedProfileImageUrl(): String? =
        encryptedSharedPreferences.getString(USER_PROFILE_IMAGE_URL_KEY, null)?.takeIf { it.isNotEmpty() }
}
