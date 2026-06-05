package com.tit.nimonsapp.ui.map

import android.app.Application
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.tit.nimonsapp.data.network.SendGreetingNotificationRequestDto
import com.tit.nimonsapp.data.network.WebSocketMessageType
import com.tit.nimonsapp.data.network.WebSocketRepository
import com.tit.nimonsapp.data.repository.AuthRepository
import com.tit.nimonsapp.data.repository.FamilyRepository
import com.tit.nimonsapp.data.repository.MarkedLocationRepository
import com.tit.nimonsapp.ui.common.AuthenticatedRefreshableViewModel
import com.tit.nimonsapp.ui.common.UiResourceMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

class MapViewModel(
    private val application: Application,
    private val webSocketRepository: WebSocketRepository,
) : AuthenticatedRefreshableViewModel<MapUiState>(application, MapUiState()) {
    init {
        viewModelScope.launch {
            sessionRepository.locationSharingFlow.collect { enabled ->
                if (!enabled) {
                    isLocationSending = false
                } else if (hasGpsPermission && uiState.value.isSocketConnected) {
                    startLocationUpdates()
                }
            }
        }
    }

    override fun MapUiState.withMeta(meta: UiResourceMeta): MapUiState = copy(meta = meta)

    override fun MapUiState.withRefreshing(isRefreshing: Boolean): MapUiState = copy(isRefreshing = isRefreshing)

    private val authRepository = AuthRepository()
    private val familyRepository = FamilyRepository()
    private val markedLocationRepository = MarkedLocationRepository(application)

    private var hasGpsPermission = false
    private var isLocationSending = false
    private var isObservingSocket = false

    fun setGpsPermissionGranted(granted: Boolean) {
        hasGpsPermission = granted
        if (granted && uiState.value.isSocketConnected && !isLocationSending && sessionRepository.isLocationSharingEnabled()) {
            startLocationUpdates()
        }
    }

    fun loadCurrentUserProfile() {
        executeAuthenticatedLoad(
            isRefresh = false,
            errorMessageFallback = "Failed to load profile",
            loader = { token -> authRepository.getMe(token) },
            onSuccess = { profile ->
                Log.d(
                    "NIMONS_WS",
                    "profile loaded id=${profile.id} email=${profile.email} fullName=${profile.fullName}",
                )
                sessionRepository.saveCachedFullName(profile.fullName)
                sessionRepository.saveCachedProfileImageUrl(profile.profileImageUrl)
                copy(currentUserProfile = profile)
            },
        )
    }

    fun loadFamilyMembers() {
        executeAuthenticatedLoad(
            isRefresh = false,
            errorMessageFallback = "Failed to load families",
            loader = { token -> familyRepository.getMyFamilies(token) },
            onSuccess = { families ->
                val memberIds =
                    families
                        .flatMap { family ->
                            family.members.mapNotNull { it.id }
                        }.toSet()
                val idToFamily = mutableMapOf<Int, Int>()
                families.forEach { family ->
                    family.members.forEach { member ->
                        if (member.id != null && member.id !in idToFamily) {
                            idToFamily[member.id] = family.id
                        }
                    }
                }
                Log.d("NIMONS_WS", "family whitelist=$memberIds")
                val cached = webSocketRepository.getCachedUsers()
                val seeded =
                    cached.entries
                        .filter { (uid, p) -> uid in memberIds && p.latitude != 0.0 && p.longitude != 0.0 }
                        .associate { (uid, p) ->
                            uid to
                                UserOnMap(
                                    userId = uid,
                                    fullName = p.fullName,
                                    email = p.email,
                                    latitude = p.latitude,
                                    longitude = p.longitude,
                                    rotation = p.rotation,
                                    batteryLevel = p.batteryLevel,
                                    isCharging = p.isCharging,
                                    internetStatus = p.internetStatus,
                                    lastUpdateTimestamp = System.currentTimeMillis(),
                                    profileImageUrl = null,
                                )
                        }
                Log.d("NIMONS_WS", "seeded ${seeded.size} users from cache")
                copy(myFamilyMemberIds = memberIds, userIdToFamilyId = idToFamily, otherUsers = seeded)
            },
        )
    }

    fun getFamilyIdForUser(userId: Int): Int? = uiState.value.userIdToFamilyId[userId]

    fun updateCurrentLocation(
        latitude: Double,
        longitude: Double,
        rotation: Double,
        batteryLevel: Int,
        isCharging: Boolean,
        internetStatus: String,
    ) {
        updateState {
            copy(
                currentLocation =
                    currentLocation.copy(
                        latitude = latitude,
                        longitude = longitude,
                        rotation = rotation,
                        batteryLevel = batteryLevel,
                        isCharging = isCharging,
                        internetStatus = internetStatus,
                    ),
            )
        }
        if (uiState.value.isSocketConnected && isLocationSending) {
            sendPresence()
        }
    }

    private fun sendPresence() {
        val state = uiState.value
        val location = state.currentLocation
        if (location.latitude == 0.0 || location.longitude == 0.0) return

        val payload =
            JSONObject().apply {
                put("name", state.currentUserProfile?.fullName ?: "Me")
                put("latitude", location.latitude)
                put("longitude", location.longitude)
                put("rotation", location.rotation)
                put("batteryLevel", location.batteryLevel)
                put("isCharging", location.isCharging)
                put("internetStatus", if (location.internetStatus == "wifi") "wifi" else "mobile")
                put("profileImageUrl", state.currentUserProfile?.profileImageUrl ?: "")
                put("metadata", JSONObject())
            }
        Log.d("NIMONS_WS", "sending presence: $payload")
        webSocketRepository.sendLocationUpdate(payload)
    }

    fun startObservingWebSocket() {
        if (isObservingSocket) return
        isObservingSocket = true

        viewModelScope.launch {
            webSocketRepository.observeMessages().collect { message ->
                when (message.type) {
                    WebSocketMessageType.CONNECTED -> {
                        Log.d("NIMONS_WS", "socket connected")
                        updateState { copy(isSocketConnected = true) }
                        if (hasGpsPermission && sessionRepository.isLocationSharingEnabled()) startLocationUpdates()
                    }

                    WebSocketMessageType.MEMBER_PRESENCE_UPDATED -> {
                        Log.d("NIMONS_WS", "presence received: ${message.payload}")
                        handleMemberPresenceUpdated(message.payload)
                    }

                    WebSocketMessageType.DISCONNECTED -> {
                        Log.d("NIMONS_WS", "socket disconnected")
                        updateState { copy(isSocketConnected = false) }
                        isLocationSending = false
                    }

                    else -> {
                        Unit
                    }
                }
            }
        }
    }

    private fun startLocationUpdates() {
        if (isLocationSending) return
        if (!hasGpsPermission) return
        if (!sessionRepository.isLocationSharingEnabled()) return
        isLocationSending = true
    }

    private fun handleMemberPresenceUpdated(payload: JSONObject?) {
        payload ?: return

        try {
            val userId = payload.optInt("userId", -1)
            Log.d("NIMONS_WS", "presence received userId=$userId payload=$payload")
            if (userId == -1) return

            if (userId !in uiState.value.myFamilyMemberIds) {
                Log.d("NIMONS_WS", "Ignoring user $userId - not in my families")
                return
            }

            val latitude = payload.optDouble("latitude", 0.0)
            val longitude = payload.optDouble("longitude", 0.0)
            if (latitude == 0.0 || longitude == 0.0) {
                Log.d("NIMONS_WS", "drop received presence with invalid coordinate for userId=$userId")
                return
            }

            val userOnMap =
                UserOnMap(
                    userId = userId,
                    fullName = payload.optString("fullName", "Unknown"),
                    email = payload.optString("email", ""),
                    latitude = latitude,
                    longitude = longitude,
                    rotation = payload.optDouble("rotation", 0.0),
                    batteryLevel = payload.optInt("batteryLevel", 0),
                    isCharging = payload.optBoolean("isCharging", false),
                    internetStatus = payload.optString("internetStatus", "mobile"),
                    lastUpdateTimestamp = System.currentTimeMillis(),
                    profileImageUrl = payload.optString("profileImageUrl").let { if (it.isEmpty() || it == "null") null else it },
                )

            updateState {
                copy(otherUsers = otherUsers + (userId to userOnMap))
            }
        } catch (e: Exception) {
            Log.e("NIMONS_WS", "failed to parse presence", e)
        }
    }

    fun selectUser(userId: Int?) {
        updateState { copy(selectedUserId = userId) }
    }

    fun removeOfflineUsers() {
        val now = System.currentTimeMillis()
        val offlineTimeout = 5000L

        updateState {
            copy(
                otherUsers =
                    otherUsers.filter { (_, user) ->
                        now - user.lastUpdateTimestamp < offlineTimeout
                    },
            )
        }
    }

    fun getCachedEmail(): String? = sessionRepository.getUserEmail()

    fun updateSearchQuery(query: String) {
        updateState { copy(searchQuery = query) }
    }

    fun getFilteredUsers(): Map<Int, UserOnMap> {
        val query = uiState.value.searchQuery.trim()
        val currentUsers = uiState.value.otherUsers

        if (query.isEmpty()) return currentUsers

        val sanitizedQuery = sanitizeSearchQuery(query)

        return currentUsers.filter { (_, user) ->
            user.fullName.contains(sanitizedQuery, ignoreCase = true) ||
                user.email.contains(sanitizedQuery, ignoreCase = true)
        }
    }

    private fun sanitizeSearchQuery(query: String): String {
        // Escape regex special characters
        val specialChars = listOf("*", "+", "?", "[", "]", "{", "}", "(", ")")
        var result = query
        for (char in specialChars) {
            result = result.replace(char, "\\$char")
        }
        return result
    }

    fun loadMarkedLocations() {
        viewModelScope.launch(Dispatchers.IO) {
            val locations = markedLocationRepository.getAll()
            updateState { copy(markedLocations = locations) }
        }
    }

    fun selectMarkedLocation(id: Long) {
        updateState { copy(selectedMarkedLocationId = id) }
    }

    fun consumeMarkedLocationSelection() {
        updateState { copy(selectedMarkedLocationId = null) }
    }

    fun sendQuickGreeting(
        familyId: Int,
        targetUserId: Int,
        message: String,
    ) {
        executeAuthenticatedAction(
            errorMessageFallback = "Failed to send",
            action = { token ->
                com.tit.nimonsapp.data.network.Api.notification.sendGreetingNotification(
                    authorization = "Bearer $token",
                    request =
                        SendGreetingNotificationRequestDto(
                            familyId = familyId,
                            targetUserId = targetUserId,
                            message = message,
                        ),
                )
            },
            onSuccess = { copy(quickGreetingSent = true) },
        )
    }

    fun consumeQuickGreetingSent() = updateState { copy(quickGreetingSent = false) }

    override fun refresh() {
        loadCurrentUserProfile()
        loadFamilyMembers()
        loadMarkedLocations()
    }

    override fun onCleared() {
        super.onCleared()
        isLocationSending = false
    }
}
