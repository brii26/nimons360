package com.tit.nimonsapp.ui.customizepin

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tit.nimonsapp.data.repository.AuthRepository
import com.tit.nimonsapp.data.repository.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class UserAvatarState(
    val profileImageUrl: String? = null,
    val name: String = "",
)

class CustomizePinViewModel(
    app: Application,
) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val session = SessionRepository(app)
    private val authRepo = AuthRepository()

    private val _selectedPinId =
        MutableStateFlow(
            prefs.getString(KEY_SELECTED_PIN, DEFAULT_PIN_ID) ?: DEFAULT_PIN_ID,
        )
    val selectedPinId: StateFlow<String> = _selectedPinId.asStateFlow()

    private val _avatar = MutableStateFlow(UserAvatarState())
    val avatar: StateFlow<UserAvatarState> = _avatar.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val token = session.getToken() ?: return@launch
            runCatching { authRepo.getMe(token) }.onSuccess { dto ->
                _avatar.value =
                    UserAvatarState(
                        profileImageUrl = dto.profileImageUrl,
                        name = dto.fullName,
                    )
            }
        }
    }

    fun selectPin(pinId: String) {
        _selectedPinId.value = pinId
        prefs.edit().putString(KEY_SELECTED_PIN, pinId).apply()
    }

    fun getSelectedPin(): PinOption = PIN_OPTIONS.find { it.id == _selectedPinId.value } ?: PIN_OPTIONS[1]

    companion object {
        const val PREFS_NAME = "pin_prefs"
        const val KEY_SELECTED_PIN = "selected_pin_id"
        const val DEFAULT_PIN_ID = "redpin"
        private const val BASE_URL = "https://mad.labpro.hmif.dev/assets/pin"

        val PIN_OPTIONS =
            listOf(
                PinOption("avatar", "Avatar", null, isAvatar = true),
                PinOption("redpin", "Red Pin", "$BASE_URL/redpin.png"),
                PinOption("lizard", "Lizard", "$BASE_URL/lizard.png"),
                PinOption("moon", "Moon", "$BASE_URL/moon.png"),
                PinOption("smile", "Smile", "$BASE_URL/smile.png"),
                PinOption("star", "Star", "$BASE_URL/star.png"),
            )

        fun selectedPinUrl(context: Context): String? {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val id = prefs.getString(KEY_SELECTED_PIN, DEFAULT_PIN_ID) ?: DEFAULT_PIN_ID
            return PIN_OPTIONS.find { it.id == id }?.url
        }
    }
}
