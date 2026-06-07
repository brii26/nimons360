package com.tit.nimonsapp.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.PixelCopy
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import coil.transform.CircleCropTransformation
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.snackbar.Snackbar
import com.tit.nimonsapp.MainActivity
import com.tit.nimonsapp.R
import com.tit.nimonsapp.data.network.Api
import com.tit.nimonsapp.data.repository.DeviceLocation
import com.tit.nimonsapp.data.repository.LocationRepository
import com.tit.nimonsapp.ui.common.AvatarView
import com.tit.nimonsapp.ui.customizepin.CustomizePinViewModel
import com.tit.nimonsapp.ui.map.components.MapMarkerView
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.OnMapReadyCallback
import org.maplibre.android.maps.Style
import org.maplibre.android.plugins.markerview.MarkerView
import org.maplibre.android.plugins.markerview.MarkerViewManager
import java.io.File
import java.io.FileOutputStream

class MapFragment :
    Fragment(),
    OnMapReadyCallback {
    private lateinit var mapView: MapView
    private lateinit var mapLibreMap: MapLibreMap
    private lateinit var markerViewManager: MarkerViewManager

    private lateinit var locationRepository: LocationRepository
    private lateinit var viewModel: MapViewModel

    private val markers = mutableMapOf<Int, Pair<MarkerView, MapMarkerView>>()
    private val markedLocationMarkers = mutableMapOf<Long, MarkerView>()
    private var currentUserMarker: MarkerView? = null
    private var currentUserMarkerView: MapMarkerView? = null

    private var cachedPinUrl: String? = null
    private var lastMarkedLocations: List<com.tit.nimonsapp.model.MarkedLocation> = emptyList()
    private var lastOtherUsers: Map<Int, UserOnMap> = emptyMap()

    private lateinit var cardCustomizePin: View
    private lateinit var cardSendMessage: MaterialButton
    private lateinit var btnQuickGreeting: TextView
    private var lastProfileImageUrl: String? = null
    private var quickGreetingFamilyId: Int? = null
    private var quickGreetingTargetUserId: Int? = null
    private lateinit var mapSearchEditText: EditText
    private lateinit var memberSearchDropdown: MaterialCardView
    private lateinit var rvMemberSearch: RecyclerView

    private lateinit var cardAvatar: AvatarView
    private lateinit var cardName: TextView
    private lateinit var cardEmail: TextView
    private lateinit var cardBattery: TextView
    private lateinit var cardCharging: ImageView
    private lateinit var cardLocation: TextView
    private lateinit var cardWifi: TextView
    private lateinit var cardWifiIcon: ImageView

    // Side panel views for landscape
    private var userInfoPanelContainer: View? = null
    private var panelDivider: View? = null
    private var panelAvatar: AvatarView? = null
    private var panelUserName: TextView? = null
    private var panelUserEmail: TextView? = null
    private var panelBatteryValue: TextView? = null
    private var panelCharging: ImageView? = null
    private var panelLocationValue: TextView? = null
    private var panelWifiValue: TextView? = null
    private var panelWifiIcon: ImageView? = null
    private var panelBtnSendMessage: MaterialButton? = null

    private var locationCollectionJob: Job? = null
    private var offlineCleanupJob: Job? = null
    private var isMapStyleReady = false
    private var activeBottomSheet: com.tit.nimonsapp.ui.common.UserInfoBottomSheet? = null

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { permissions ->
            val fineLocation = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
            if (fineLocation) {
                viewModel.setGpsPermissionGranted(true)
                startLocationUpdates()
            } else {
                viewModel.setGpsPermissionGranted(false)
                showSnackbar("Location permission required - enable to share your position")
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        MapLibre.getInstance(requireContext())
        val view = inflater.inflate(R.layout.fragment_map, container, false)

        mapSearchEditText =
            view.findViewById<EditText>(R.id.et_search)
                ?: view.findViewById<View>(R.id.map_search_bar)?.findViewById(R.id.et_search)
                ?: EditText(requireContext())
        memberSearchDropdown = view.findViewById(R.id.member_search_dropdown)
        rvMemberSearch = view.findViewById(R.id.rv_member_search)
        rvMemberSearch.layoutManager = LinearLayoutManager(requireContext())

        mapView =
            view.findViewById(R.id.mapView) ?: MapView(requireContext()).apply {
                val params =
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                    )
                layoutParams = params
                (view as FrameLayout).addView(this)
            }

        mapView.onCreate(savedInstanceState)
        mapView.getMapAsync(this)
        return view
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        locationRepository = LocationRepository(requireContext())
        locationRepository.initialize()

        cachedPinUrl = CustomizePinViewModel.selectedPinUrl(requireContext())

        val factory =
            MapViewModelFactory(
                requireActivity().application,
                MainActivity.webSocketRepository,
            )
        viewModel = ViewModelProvider(this, factory)[MapViewModel::class.java]

        val cardView = view.findViewById<View>(R.id.map_user_card)
        cardAvatar = cardView.findViewById(R.id.map_card_avatar)
        cardCustomizePin = cardView.findViewById(R.id.card_avatar_container)
        cardSendMessage = cardView.findViewById(R.id.btn_card_send_message)
        cardCustomizePin.setOnClickListener {
            findNavController().navigate(R.id.action_mapFragment_to_customizePinFragment)
        }
        cardName = cardView.findViewById(R.id.map_card_name)
        cardEmail = cardView.findViewById(R.id.map_card_email)
        cardBattery = cardView.findViewById(R.id.map_card_battery)
        cardCharging = cardView.findViewById(R.id.map_card_charging)
        cardLocation = cardView.findViewById(R.id.map_card_location)
        cardWifi = cardView.findViewById(R.id.map_card_wifi)
        cardWifiIcon = cardView.findViewById(R.id.map_card_wifi_icon)
        btnQuickGreeting = cardView.findViewById(R.id.btn_quick_greeting)

        // Initialize side panel views if they exist (landscape)
        userInfoPanelContainer = view.findViewById(R.id.user_info_panel_container)
        panelDivider = view.findViewById(R.id.panel_divider)
        userInfoPanelContainer?.let { panel ->
            panelAvatar = panel.findViewById(R.id.avatar)
            panelUserName = panel.findViewById(R.id.tvUserName)
            panelUserEmail = panel.findViewById(R.id.tvUserEmail)
            panelBatteryValue = panel.findViewById(R.id.tvBatteryValue)
            panelCharging = panel.findViewById(R.id.ivCharging)
            panelLocationValue = panel.findViewById(R.id.tvLocationValue)
            panelWifiValue = panel.findViewById(R.id.tvWifiValue)
            panelWifiIcon = panel.findViewById(R.id.ivWifiIcon)
            panelBtnSendMessage = panel.findViewById(R.id.btn_send_message)
        }

        val hour =
            java.util.Calendar
                .getInstance()
                .get(java.util.Calendar.HOUR_OF_DAY)
        val greetingMessage =
            when {
                hour in 5..11 -> "Good Morning"
                hour in 12..17 -> "Good Afternoon"
                else -> "Good Night"
            }
        btnQuickGreeting.text = "Send $greetingMessage"
        btnQuickGreeting.setOnClickListener {
            val fid = quickGreetingFamilyId ?: return@setOnClickListener
            val uid = quickGreetingTargetUserId ?: return@setOnClickListener
            viewModel.sendQuickGreeting(fid, uid, greetingMessage)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (state.quickGreetingSent) {
                        viewModel.consumeQuickGreetingSent()
                        android.widget.Toast
                            .makeText(requireContext(), "Sent!", android.widget.Toast.LENGTH_SHORT)
                            .show()
                    }
                }
            }
        }

        observeViewModel()
        setupSearchBar()
        setupRecenterButton(view)

        viewModel.loadCurrentUserProfile()
        viewModel.loadFamilyMembers()
        viewModel.loadMarkedLocations()
        viewModel.startObservingWebSocket()
        setupShareInstagramButton(view)

        childFragmentManager.setFragmentResultListener(
            MarkLocationBottomSheetFragment.RESULT_KEY,
            viewLifecycleOwner,
        ) { _, _ ->
            viewModel.loadMarkedLocations()
        }

        childFragmentManager.setFragmentResultListener(
            MarkedLocationDetailBottomSheetFragment.RESULT_KEY,
            viewLifecycleOwner,
        ) { _, _ ->
            viewModel.loadMarkedLocations()
        }

        requestLocationPermission()
    }

    override fun onMapReady(map: MapLibreMap) {
        mapLibreMap = map
        map.uiSettings.isLogoEnabled = false
        map.uiSettings.isAttributionEnabled = false

        mapView.contentDescription = "Interactive Map showing user locations and marked places."
        mapView.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
        mapView.isFocusable = true
        mapView.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS

        map.setStyle(
            Style.Builder().fromUri("https://tiles.basemaps.cartocdn.com/gl/voyager-gl-style/style.json"),
        ) {
            markerViewManager = MarkerViewManager(mapView, map)
            isMapStyleReady = true

            map.uiSettings.setCompassGravity(Gravity.BOTTOM or Gravity.END)
            map.uiSettings.setCompassMargins(0, 0, 40, 240)

            map.addOnMapLongClickListener { latLng ->
                MarkLocationBottomSheetFragment
                    .newInstance(latLng.latitude, latLng.longitude)
                    .show(childFragmentManager, MarkLocationBottomSheetFragment.TAG)
                true
            }

            map.addOnMapClickListener {
                if (viewModel.uiState.value.selectedUserId != null) {
                    viewModel.selectUser(null)
                }
                false
            }

            updateOtherUsersMarkers(viewModel.getFilteredUsers())
            updateMarkedLocationMarkers(viewModel.uiState.value.markedLocations)
            val currentLocation = viewModel.uiState.value.currentLocation
            if (currentLocation.latitude != 0.0 && currentLocation.longitude != 0.0) {
                updateCurrentUserMarker(currentLocation)
            }
        }
    }

    private fun requestLocationPermission() {
        if (
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.setGpsPermissionGranted(true)
            startLocationUpdates()
        } else {
            requestPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        locationRepository.startLocationUpdates()

        if (locationCollectionJob == null) {
            locationCollectionJob =
                viewLifecycleOwner.lifecycleScope.launch {
                    locationRepository.currentLocation.collect { location ->
                        viewModel.updateCurrentLocation(
                            location.latitude,
                            location.longitude,
                            location.rotation,
                            location.batteryLevel,
                            location.isCharging,
                            location.internetStatus,
                        )
                        if (location.latitude != 0.0 && location.longitude != 0.0) {
                            updateCurrentUserMarker(location)
                        }
                    }
                }
        }

        if (offlineCleanupJob == null) {
            offlineCleanupJob =
                viewLifecycleOwner.lifecycleScope.launch {
                    while (true) {
                        delay(5000)
                        viewModel.removeOfflineUsers()
                    }
                }
        }
    }

    private fun updateCurrentUserMarker(location: DeviceLocation) {
        if (!::mapLibreMap.isInitialized) return
        if (!::markerViewManager.isInitialized) return
        if (!isMapStyleReady) return

        val position = LatLng(location.latitude, location.longitude)
        val profile = viewModel.uiState.value.currentUserProfile
        val initial = profile?.fullName?.take(1)?.uppercase() ?: "M"

        if (currentUserMarker == null) {
            currentUserMarkerView =
                MapMarkerView(requireContext(), MapMarkerView.MarkerType.CURRENT_USER).apply {
                    if (profile?.profileImageUrl != null) {
                        setMarkerImage(profile.profileImageUrl)
                    } else {
                        setMarkerData(initial)
                    }
                    setMarkerRotation(location.rotation.toFloat())
                    contentDescription = "My Current Location"
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                }

            currentUserMarker =
                MarkerView(position, currentUserMarkerView!!).apply {
                    markerViewManager.addMarker(this)
                }

            currentUserMarkerView?.setOnClickListener {
                if (viewModel.uiState.value.selectedUserId != null) {
                    viewModel.selectUser(null)
                }
            }

            mapLibreMap.animateCamera(CameraUpdateFactory.newLatLngZoom(position, 15.0))
        } else {
            currentUserMarker?.setLatLng(position)
            currentUserMarkerView?.setMarkerRotation(location.rotation.toFloat())
            if (profile?.profileImageUrl != null) {
                currentUserMarkerView?.setMarkerImage(profile.profileImageUrl)
            } else {
                currentUserMarkerView?.setMarkerData(initial)
            }
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collect { state ->
                if (isMapStyleReady) {
                    val filteredUsers = viewModel.getFilteredUsers()
                    if (filteredUsers !== lastOtherUsers) {
                        lastOtherUsers = filteredUsers
                        updateOtherUsersMarkers(filteredUsers)
                    }
                    if (state.markedLocations !== lastMarkedLocations) {
                        lastMarkedLocations = state.markedLocations
                        updateMarkedLocationMarkers(state.markedLocations)
                    }
                }
                state.meta.errorMessage?.let { message ->
                    showSnackbar(message)
                }

                val profileUrl = state.currentUserProfile?.profileImageUrl
                if (profileUrl != lastProfileImageUrl) {
                    lastProfileImageUrl = profileUrl
                    currentUserMarkerView?.let { markerView ->
                        if (profileUrl != null) {
                            markerView.setMarkerImage(profileUrl)
                        } else {
                            val initial =
                                state.currentUserProfile
                                    ?.fullName
                                    ?.take(1)
                                    ?.uppercase() ?: "M"
                            markerView.setMarkerData(initial)
                        }
                    }
                }

                val selectedUser = state.selectedUserId?.let { state.otherUsers[it] }
                if (selectedUser != null) {
                    if (userInfoPanelContainer != null) {
                        bindOtherUserToPanel(selectedUser)
                    } else {
                        // showUserInfoBottomSheet(selectedUser)
                    }
                    bindOtherUserCard(selectedUser)
                } else {
                    userInfoPanelContainer?.visibility = View.GONE
                    panelDivider?.visibility = View.GONE
                    bindUserCard(state)
                    // activeBottomSheet?.dismiss()
                    // activeBottomSheet = null
                }

                state.selectedMarkedLocationId?.let { locationId ->
                    MarkedLocationDetailBottomSheetFragment
                        .newInstance(locationId)
                        .show(childFragmentManager, MarkedLocationDetailBottomSheetFragment.TAG)
                    viewModel.consumeMarkedLocationSelection()
                }
            }
        }
    }

    private fun setupShareInstagramButton(view: View) {
        view
            .findViewById<View>(R.id.btn_instagram)
            ?.setOnClickListener { shareMapToInstagram() }
    }

    private fun shareMapToInstagram() {
        if (!::mapView.isInitialized) return
        if (mapView.width <= 0 || mapView.height <= 0) return

        val root = view as? ViewGroup ?: return
        val hiddenViews = mutableListOf<View>()

        // Explicitly hide known UI components
        val idsToHide =
            listOf(
                R.id.map_search_bar,
                R.id.member_search_dropdown,
                R.id.btn_instagram,
                R.id.fab_recenter,
                R.id.map_user_card,
            )

        idsToHide.forEach { id ->
            root.findViewById<View>(id)?.let { v ->
                if (v.visibility == View.VISIBLE) {
                    v.visibility = View.INVISIBLE
                    hiddenViews.add(v)
                }
            }
        }

        // Longer delay to ensure hardware buffers are updated and UI is gone
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isAdded) return@postDelayed

            try {
                val bitmap = Bitmap.createBitmap(mapView.width, mapView.height, Bitmap.Config.ARGB_8888)
                val locationOfViewInWindow = IntArray(2)
                mapView.getLocationInWindow(locationOfViewInWindow)

                val window = requireActivity().window
                val rect =
                    Rect(
                        locationOfViewInWindow[0],
                        locationOfViewInWindow[1],
                        locationOfViewInWindow[0] + mapView.width,
                        locationOfViewInWindow[1] + mapView.height,
                    )

                PixelCopy.request(window, rect, bitmap, { copyResult ->
                    // Restore UI visibility immediately after capture request
                    root.post {
                        hiddenViews.forEach { it.visibility = View.VISIBLE }
                    }

                    if (copyResult == PixelCopy.SUCCESS) {
                        processAndShare(bitmap)
                    } else {
                        Log.e("MapFragment", "PixelCopy failed: $copyResult")
                        // Final fallback
                        try {
                            val fallback = Bitmap.createBitmap(mapView.width, mapView.height, Bitmap.Config.ARGB_8888)
                            mapView.draw(Canvas(fallback))
                            processAndShare(fallback)
                        } catch (e: Exception) {
                            if (isAdded) Toast.makeText(requireContext(), "Capture failed", Toast.LENGTH_SHORT).show()
                        }
                    }
                }, Handler(Looper.getMainLooper()))
            } catch (e: Exception) {
                root.post { hiddenViews.forEach { it.visibility = View.VISIBLE } }
                Log.e("MapFragment", "Share init failed", e)
            }
        }, 350) // Robust delay for hardware composition
    }

    private fun processAndShare(bitmap: Bitmap) {
        if (!isAdded) return
        try {
            val file = File(requireContext().cacheDir, "map_story.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            val uri: Uri =
                FileProvider.getUriForFile(
                    requireContext(),
                    "${requireContext().packageName}.fileprovider",
                    file,
                )

            val intent =
                Intent("com.instagram.share.ADD_TO_STORY").apply {
                    setDataAndType(uri, "image/jpeg")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    putExtra("source_application", requireContext().packageName)
                }

            val pm = requireContext().packageManager
            val activities = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            if (activities.isNotEmpty()) {
                val packageName = activities[0].activityInfo.packageName
                requireActivity().grantUriPermission(packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(intent)
            } else {
                val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                startActivity(Intent.createChooser(shareIntent, "Share Map"))
            }
        } catch (e: Exception) {
            Log.e("MapFragment", "Error in processAndShare", e)
            if (isAdded) {
                Toast.makeText(requireContext(), "Failed to share image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupRecenterButton(view: View) {
        view
            .findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fab_recenter)
            ?.apply {
                setOnClickListener {
                    if (!::mapLibreMap.isInitialized) return@setOnClickListener
                    val location = viewModel.uiState.value.currentLocation
                    if (location.latitude != 0.0 && location.longitude != 0.0) {
                        mapLibreMap.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(location.latitude, location.longitude),
                                15.0,
                            ),
                        )
                    }
                }
            }
    }

    private fun setupSearchBar() {
        mapSearchEditText.addTextChangedListener(
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int,
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int,
                ) {}

                override fun afterTextChanged(s: Editable?) {
                    val query = s?.toString() ?: ""
                    viewModel.updateSearchQuery(query)
                    updateMemberSearchDropdown(query)
                }
            },
        )
    }

    private fun updateMemberSearchDropdown(query: String) {
        if (query.isBlank()) {
            memberSearchDropdown.visibility = View.GONE
            return
        }
        val matches =
            viewModel.uiState.value.otherUsers.values
                .filter { it.fullName.contains(query, ignoreCase = true) }
                .filter { it.latitude != 0.0 && it.longitude != 0.0 }
        if (matches.isEmpty()) {
            memberSearchDropdown.visibility = View.GONE
            return
        }
        memberSearchDropdown.visibility = View.VISIBLE
        rvMemberSearch.adapter =
            MemberSearchAdapter(matches) { user ->
                memberSearchDropdown.visibility = View.GONE
                mapSearchEditText.setText("")
                viewModel.updateSearchQuery("")
                mapSearchEditText.clearFocus()
                (requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .hideSoftInputFromWindow(mapSearchEditText.windowToken, 0)
                if (::mapLibreMap.isInitialized) {
                    mapLibreMap.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(LatLng(user.latitude, user.longitude), 15.0),
                        800,
                    )
                }
            }
    }

    private inner class MemberSearchAdapter(
        private val items: List<UserOnMap>,
        private val onSelect: (UserOnMap) -> Unit,
    ) : RecyclerView.Adapter<MemberSearchAdapter.VH>() {
        inner class VH(
            val view: View,
        ) : RecyclerView.ViewHolder(view)

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ) = VH(LayoutInflater.from(parent.context).inflate(R.layout.item_member_search_result, parent, false))

        override fun getItemCount() = items.size

        override fun onBindViewHolder(
            holder: VH,
            position: Int,
        ) {
            val user = items[position]
            holder.view.findViewById<TextView>(R.id.tv_name).text = user.fullName
            val avatar = holder.view.findViewById<AvatarView>(R.id.avatar)
            if (user.profileImageUrl != null) {
                avatar.setImage { iv ->
                    iv.load(Api.getFullUrl(user.profileImageUrl)) {
                        transformations(CircleCropTransformation())
                        error(R.drawable.ic_person)
                    }
                }
            } else {
                val initials =
                    user.fullName
                        .split(" ")
                        .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
                        .take(2)
                        .joinToString("")
                        .ifEmpty { "?" }
                avatar.setLetter(initials, getMarkerColor(user.userId))
            }
            holder.view.setOnClickListener { onSelect(user) }
        }
    }

    private fun updateOtherUsersMarkers(users: Map<Int, UserOnMap>) {
        if (!::mapLibreMap.isInitialized) return
        if (!::markerViewManager.isInitialized) return
        if (!isMapStyleReady) return
        if (!isAdded || view == null) return

        val currentIds = markers.keys.toList()
        val newIds = users.keys
        val myId =
            viewModel.uiState.value.currentUserProfile
                ?.id

        currentIds.forEach { userId ->
            if (userId !in newIds) {
                markers[userId]?.first?.let { markerViewManager.removeMarker(it) }
                markers.remove(userId)
            }
        }

        users.forEach { (userId, user) ->
            if (userId == myId) return@forEach

            val position = LatLng(user.latitude, user.longitude)

            if (userId in markers) {
                val (marker, markerView) = markers[userId]!!
                marker.setLatLng(position)
                if (user.profileImageUrl != null) {
                    markerView.setMarkerImage(user.profileImageUrl)
                    // LINE FIXED HERE: Unique accessibility tag on position state updates
                    markerView.contentDescription = "Location of ${user.fullName}"
                } else {
                    val initial = user.fullName.take(1).uppercase()
                    markerView.setMarkerData(initial, getMarkerColor(userId))
                    // LINE FIXED HERE: Unique accessibility tag on position state updates
                    markerView.contentDescription = "Location of ${user.fullName}"
                }
                markerView.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            } else {
                val markerView =
                    MapMarkerView(requireContext(), MapMarkerView.MarkerType.OTHER_USER).apply {
                        if (user.profileImageUrl != null) {
                            setMarkerImage(user.profileImageUrl)
                            // LINE FIXED HERE: Unique label applied during marker creation
                            contentDescription = "Location of ${user.fullName}"
                        } else {
                            val initial = user.fullName.take(1).uppercase()
                            setMarkerData(initial, getMarkerColor(userId))
                            // LINE FIXED HERE: Unique label applied during marker creation
                            contentDescription = "Location of ${user.fullName}"
                        }
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                    }

                val marker =
                    MarkerView(position, markerView).apply {
                        markerViewManager.addMarker(this)
                    }

                markers[userId] = Pair(marker, markerView)

                markerView.setOnClickListener {
                    viewModel.selectUser(userId)
                }
            }
        }
    }

    private fun updateMarkedLocationMarkers(locations: List<com.tit.nimonsapp.model.MarkedLocation>) {
        if (!::mapLibreMap.isInitialized || !::markerViewManager.isInitialized || !isMapStyleReady) return
        if (!isAdded || view == null) return

        val newIds = locations.mapNotNull { it.id }.toSet()

        markedLocationMarkers.keys.toList().forEach { id ->
            if (id !in newIds) {
                markedLocationMarkers[id]?.let { markerViewManager.removeMarker(it) }
                markedLocationMarkers.remove(id)
            }
        }

        val selectedPinId =
            requireContext()
                .getSharedPreferences(CustomizePinViewModel.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(CustomizePinViewModel.KEY_SELECTED_PIN, CustomizePinViewModel.DEFAULT_PIN_ID)
                ?: CustomizePinViewModel.DEFAULT_PIN_ID

        locations.forEach { location ->
            val id = location.id ?: return@forEach
            if (id !in markedLocationMarkers) {
                val density = resources.displayMetrics.density
                val pinW: Float
                val pinH: Float

                val innerMarkerView: View =
                    if (selectedPinId == "avatar") {
                        pinW = 52 * density
                        pinH = 60 * density
                        LayoutInflater
                            .from(requireContext())
                            .inflate(R.layout.view_map_marker_avatar_pin, null)
                            .apply {
                                layoutParams = ViewGroup.LayoutParams(pinW.toInt(), pinH.toInt())
                                isClickable = true
                                isFocusable = true
                            }.also { v ->
                                v
                                    .findViewById<AvatarView>(R.id.marker_avatar)
                                    .setIcon(
                                        R.drawable.ic_pine_tree,
                                        ContextCompat.getColor(requireContext(), R.color.nimons_on_green_container),
                                    )
                            }
                    } else {
                        pinW = 28 * density
                        pinH = 36 * density
                        val minTouchTarget = (48 * density).toInt()
                        val targetW = maxOf(minTouchTarget, pinW.toInt())
                        val targetH = maxOf(minTouchTarget, pinH.toInt())

                        LayoutInflater
                            .from(requireContext())
                            .inflate(R.layout.view_map_marker_marked_location, null)
                            .apply { layoutParams = ViewGroup.LayoutParams(targetW, targetH) }
                            .also { v ->
                                v.findViewById<ImageView>(R.id.iv_pin)?.let { iv ->
                                    val isWebUrl =
                                        !cachedPinUrl.isNullOrBlank() &&
                                            (
                                                cachedPinUrl!!.startsWith("http://") ||
                                                    cachedPinUrl!!.startsWith("https://")
                                            )
                                    if (isWebUrl) {
                                        iv.load(cachedPinUrl) {
                                            placeholder(R.drawable.ic_marked_location_pin)
                                            error(R.drawable.ic_marked_location_pin)
                                        }
                                    } else {
                                        iv.setImageResource(R.drawable.ic_marked_location_pin)
                                    }
                                }
                            }
                    }

                val shadowContainer =
                    (LayoutInflater.from(requireContext()).inflate(R.layout.view_map_marker_shadow_container, null) as FrameLayout).apply {
                        val finalSize = maxOf((48 * density).toInt(), (pinW * 1.5f).toInt())
                        layoutParams = ViewGroup.LayoutParams(finalSize, finalSize)
                    }

                shadowContainer.findViewById<View>(R.id.v_marker_shadow).layoutParams =
                    FrameLayout.LayoutParams((pinW * 1.5f).toInt(), (pinW * 1.5f).toInt()).apply { gravity = android.view.Gravity.CENTER }

                shadowContainer
                    .findViewById<FrameLayout>(R.id.pin_content_holder)
                    .apply {
                        layoutParams =
                            FrameLayout.LayoutParams(pinW.toInt(), pinH.toInt()).apply { gravity = android.view.Gravity.CENTER }
                    }.addView(innerMarkerView)

                shadowContainer.contentDescription = "Marked Location Pin"
                shadowContainer.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES

                val marker =
                    MarkerView(LatLng(location.latitude, location.longitude), shadowContainer).apply {
                        setOnPositionUpdateListener { point ->
                            val finalSize = maxOf((48 * density).toInt(), (pinW * 1.5f).toInt())
                            android.graphics.PointF(point.x - finalSize / 2f, point.y - (finalSize / 2f + pinH / 2f))
                        }
                    }
                markerViewManager.addMarker(marker)
                markedLocationMarkers[id] = marker

                shadowContainer.setOnClickListener {
                    viewModel.selectMarkedLocation(id)
                }
            }
        }
    }

    private fun bindOtherUserCard(user: UserOnMap) {
        if (user.profileImageUrl != null) {
            cardAvatar.setImage { imageView ->
                imageView.load(Api.getFullUrl(user.profileImageUrl)) {
                    crossfade(true)
                    transformations(CircleCropTransformation())
                    placeholder(R.drawable.ic_person)
                    error(R.drawable.ic_person)
                }
            }
        } else {
            cardAvatar.setLetter(
                user.fullName
                    .take(1)
                    .uppercase()
                    .ifBlank { "?" },
                getMarkerColor(user.userId),
            )
        }
        cardName.text = if (user.fullName.length > 30) user.fullName.take(30) + "…" else user.fullName
        cardEmail.text = if (user.email.length > 35) user.email.take(35) + "…" else user.email
        cardBattery.text = "${user.batteryLevel}%"
        cardCharging.visibility = if (user.isCharging) View.VISIBLE else View.GONE
        cardLocation.text = String.format("%.3f,\n%.3f", user.latitude, user.longitude)
        cardWifi.text =
            when (user.internetStatus) {
                "wifi" -> "WiFi"
                "mobile" -> "Mobile"
                else -> "—"
            }
        cardWifiIcon.setColorFilter(
            when (user.internetStatus) {
                "wifi" -> ContextCompat.getColor(requireContext(), R.color.nimons_on_green_container)
                "mobile" -> Color.parseColor("#B25900")
                else -> ContextCompat.getColor(requireContext(), R.color.section_label)
            },
        )
        cardCustomizePin.visibility = View.GONE
        val familyId = viewModel.getFamilyIdForUser(user.userId)
        if (familyId != null) {
            quickGreetingFamilyId = familyId
            quickGreetingTargetUserId = user.userId
            btnQuickGreeting.visibility = View.VISIBLE
            cardSendMessage.visibility = View.VISIBLE
            cardSendMessage.setOnClickListener {
                com.tit.nimonsapp.ui.notification.SendNotificationBottomSheetFragment
                    .newInstance(familyId, user.userId)
                    .show(childFragmentManager, com.tit.nimonsapp.ui.notification.SendNotificationBottomSheetFragment.TAG)
            }
        } else {
            btnQuickGreeting.visibility = View.GONE
            cardSendMessage.visibility = View.GONE
        }
    }

    private fun bindUserCard(state: MapUiState) {
        cardCustomizePin.visibility = View.VISIBLE
        cardSendMessage.visibility = View.GONE
        btnQuickGreeting.visibility = View.GONE
        quickGreetingFamilyId = null
        quickGreetingTargetUserId = null

        val profile = state.currentUserProfile
        val location = state.currentLocation

        val name = profile?.fullName ?: ""
        val email = profile?.email ?: ""

        if (profile?.profileImageUrl != null) {
            cardAvatar.setImage { imageView ->
                imageView.load(Api.getFullUrl(profile.profileImageUrl)) {
                    crossfade(true)
                    transformations(CircleCropTransformation())
                    placeholder(R.drawable.ic_person)
                    error(R.drawable.ic_person)
                }
            }
        } else {
            cardAvatar.setLetter(
                name.take(1).uppercase().ifBlank { "?" },
                ContextCompat.getColor(requireContext(), R.color.profile_avatar_blue),
            )
        }
        cardName.text = if (name.length > 30) name.take(30) + "…" else name
        cardEmail.text = if (email.length > 35) email.take(35) + "…" else email

        cardBattery.text = "${location.batteryLevel}%"
        cardCharging.visibility = if (location.isCharging) View.VISIBLE else View.GONE

        val lat = location.latitude
        val lng = location.longitude
        cardLocation.text = if (lat == 0.0 && lng == 0.0) "—" else String.format("%.3f,\n%.3f", lat, lng)

        cardWifi.text =
            when (location.internetStatus) {
                "wifi" -> "WiFi"
                "mobile" -> "Mobile"
                else -> "—"
            }
        cardWifiIcon.setColorFilter(
            when (location.internetStatus) {
                "wifi" -> ContextCompat.getColor(requireContext(), R.color.nimons_on_green_container)
                "mobile" -> Color.parseColor("#B25900")
                else -> ContextCompat.getColor(requireContext(), R.color.section_label)
            },
        )
    }

    private fun showUserInfoBottomSheet(user: UserOnMap) {
        // 1. Check if the bottom sheet is already showing for the SAME user
        // (This prevents the WebSocket location updates from creating duplicates)
        if (activeBottomSheet?.isShowing == true && viewModel.uiState.value.selectedUserId == user.userId) {
            activeBottomSheet?.setUser(user)
            return
        }

        // 2. If a completely DIFFERENT user is clicked, dismiss the old sheet first
        if (activeBottomSheet?.isShowing == true) {
            activeBottomSheet?.dismiss()
            activeBottomSheet = null
        }

        // 3. Create a clean bottom sheet instance for the newly selected user
        val bottomSheet =
            com.tit.nimonsapp.ui.common
                .UserInfoBottomSheet(requireContext())
        bottomSheet.setUser(user)

        bottomSheet.setOnDismissAction {
            viewModel.selectUser(null)
            activeBottomSheet = null
        }

        val familyId = viewModel.getFamilyIdForUser(user.userId)
        if (familyId != null) {
            bottomSheet.setSendMessageListener {
                com.tit.nimonsapp.ui.notification.SendNotificationBottomSheetFragment
                    .newInstance(familyId, user.userId)
                    .show(childFragmentManager, com.tit.nimonsapp.ui.notification.SendNotificationBottomSheetFragment.TAG)
            }
        }

        activeBottomSheet = bottomSheet
        bottomSheet.show()
    }

    private fun bindOtherUserToPanel(user: UserOnMap) {
        userInfoPanelContainer?.visibility = View.VISIBLE
        panelDivider?.visibility = View.VISIBLE

        panelAvatar?.let { avatar ->
            if (user.profileImageUrl != null) {
                avatar.setImage { iv ->
                    iv.load(Api.getFullUrl(user.profileImageUrl)) {
                        transformations(CircleCropTransformation())
                        error(R.drawable.ic_person)
                    }
                }
            } else {
                avatar.setLetter(user.fullName.take(1).uppercase(), getMarkerColor(user.userId))
            }
        }

        panelUserName?.text = user.fullName
        panelUserEmail?.text = user.email
        panelBatteryValue?.text = "${user.batteryLevel}%"
        panelCharging?.visibility = if (user.isCharging) View.VISIBLE else View.GONE
        panelLocationValue?.text = String.format("%.3f, %.3f", user.latitude, user.longitude)
        panelWifiValue?.text = if (user.internetStatus == "wifi") "WiFi" else "Mobile"
        panelWifiIcon?.setColorFilter(
            if (user.internetStatus == "wifi") {
                ContextCompat.getColor(requireContext(), R.color.nimons_on_green_container)
            } else {
                Color.parseColor("#B25900")
            },
        )

        val familyId = viewModel.getFamilyIdForUser(user.userId)
        if (familyId != null) {
            panelBtnSendMessage?.visibility = View.VISIBLE
            panelBtnSendMessage?.setOnClickListener {
                com.tit.nimonsapp.ui.notification.SendNotificationBottomSheetFragment
                    .newInstance(familyId, user.userId)
                    .show(childFragmentManager, com.tit.nimonsapp.ui.notification.SendNotificationBottomSheetFragment.TAG)
            }
        } else {
            panelBtnSendMessage?.visibility = View.GONE
        }
    }

    private fun getMarkerColor(userId: Int): Int {
        val colors =
            arrayOf(
                R.color.avatar_1,
                R.color.avatar_2,
                R.color.avatar_3,
                R.color.avatar_4,
                R.color.avatar_5,
                R.color.avatar_6,
                R.color.avatar_7,
                R.color.avatar_8,
                R.color.avatar_9,
            )
        val colorRes = colors[Math.abs(userId) % colors.size]
        return ContextCompat.getColor(requireContext(), colorRes)
    }

    private fun showSnackbar(message: String) {
        view?.let {
            Snackbar.make(it, message, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        val newPinUrl = CustomizePinViewModel.selectedPinUrl(requireContext())
        if (newPinUrl != cachedPinUrl) {
            cachedPinUrl = newPinUrl
            markedLocationMarkers.values.forEach { markerViewManager.removeMarker(it) }
            markedLocationMarkers.clear()
            lastMarkedLocations = emptyList()
        }
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView.onSaveInstanceState(outState)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        locationRepository.stopLocationUpdates()

        locationCollectionJob?.cancel()
        locationCollectionJob = null
        offlineCleanupJob?.cancel()
        offlineCleanupJob = null

        markers.clear()
        markedLocationMarkers.clear()
        currentUserMarker = null
        currentUserMarkerView = null
        isMapStyleReady = false

        mapView.onDestroy()
    }
}
