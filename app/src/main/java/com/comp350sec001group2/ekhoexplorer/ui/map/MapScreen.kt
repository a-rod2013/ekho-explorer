package com.comp350sec001group2.ekhoexplorer.ui.map

import android.Manifest
import com.comp350sec001group2.ekhoexplorer.ui.components.hasAnyLocationPermission
import com.comp350sec001group2.ekhoexplorer.ui.components.openAppSettings
import android.util.Log
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.maplibre.android.annotations.Icon as MapIcon
import org.maplibre.android.annotations.IconFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.comp350sec001group2.ekhoexplorer.ui.theme.AppStyle
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import com.comp350sec001group2.ekhoexplorer.Business.Cache.EhkoCache
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins.MapBounds
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins.MapSpeciesRequest
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins.PinLoadRules
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins.PinSpeciesRules
import com.comp350sec001group2.ekhoexplorer.Business.Journal.Pins.PinViewport
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.Polyline
import com.comp350sec001group2.ekhoexplorer.Business.Trails.Trail
import com.comp350sec001group2.ekhoexplorer.Business.Trails.TrailGeo
import com.comp350sec001group2.ekhoexplorer.Business.Trails.TrailRules
import com.comp350sec001group2.ekhoexplorer.Business.Trails.TrailVisibility
import com.comp350sec001group2.ekhoexplorer.Business.Trails.toViewer
import org.maplibre.android.annotations.PolylineOptions




@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    showSearch: Boolean = false,
    showFilters: Boolean = false,
    onNewObservation: () -> Unit = {},
    speciesFilterCardId: String? = null,
    onOpenCard: (String) -> Unit = {},
    onOpenTrail: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as EkhoApp
    val pinRepository = app.container.pinRepository
    val journalPhotos = app.container.journalCardRepository
    val trailRepository = app.container.trailRepository

    val activeUser by EhkoCache.activeUserFlow.collectAsState()
    // Stores trails loaded from the database
    val savedTrails by trailRepository.trails.collectAsState()

    // Only display trails the current user is allowed to view.
    val visibleTrails = savedTrails.filter { trail ->
        TrailRules.canView(trail, activeUser.toViewer())
    }

    var retryRevision by remember { mutableStateOf(0) }
    var trailLoadFailed by remember { mutableStateOf(false) }
    var ownPinsFailed by remember { mutableStateOf(false) }
    var publicPinsFailed by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(trailRepository, activeUser.userId, retryRevision) {
        try {
            trailRepository.refresh()
            trailLoadFailed = false
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            trailLoadFailed = true
            Log.e("EkhoMap", "Failed to load trails", e)
        }
    }

    var mapStyleReady by remember {
        mutableStateOf(false)
    }

    var cameraRevision by remember {
        mutableStateOf(0)
    }

    var map by remember {
        mutableStateOf<MapLibreMap?>(null)
    }

    // Tracks the user's location marker
    var userLocationMarker by remember {
        mutableStateOf<Marker?>(null)
    }

    // Stores the user's latest GPS position
    var currentUserLocation by remember {
        mutableStateOf<LatLng?>(null)
    }

    // Stores observations loaded from journal and public map pins
    val observations = remember {
        mutableStateListOf<ObservationMarker>()
    }

    var ownPins by remember { mutableStateOf<List<com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin>>(emptyList()) }
    var areaPins by remember { mutableStateOf<List<com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin>>(emptyList()) }
    var shownPins by remember { mutableStateOf<List<com.comp350sec001group2.ekhoexplorer.Business.Database.Models.MapPin>>(emptyList()) }
    var loadedCells by remember { mutableStateOf<Set<String>?>(null) }
    var zoomedOut by remember { mutableStateOf(false) }
    var resumeRevision by remember { mutableStateOf(0) }
    var speciesFilter by remember(speciesFilterCardId) { mutableStateOf(speciesFilterCardId ?: MapSpeciesRequest.take()) }

    // Stores the map search text
    var searchQuery by remember {
        mutableStateOf("")
    }

    var selectedCategories by remember {
        mutableStateOf(ObservationCategory.values().toSet())
    }

// Controls whose pins appear on the map
    var showMyPins by remember {
        mutableStateOf(true)
    }

    var showOtherUsersPins by remember {
        mutableStateOf(true)
    }
    // Controls whether saved trails appear on the map
    var showTrails by remember {
        mutableStateOf(true)
    }

// Observations that match the current search and filters
    val filteredObservations = observations.filter { observation ->
        val matchesSearch =
            observation.commonName.contains(searchQuery, ignoreCase = true) ||
                observation.scientificName.contains(searchQuery, ignoreCase = true)

        val matchesCategory = observation.category in selectedCategories

        val matchesSpecies = speciesFilter == null || observation.cardId == speciesFilter

        val matchesOwner = if (observation.isOwn) {
            showMyPins
        } else {
            showOtherUsersPins
        }

        matchesSearch && matchesCategory && matchesSpecies && matchesOwner
    }

    // Tracks which observation the user selects
    var selectedObservation by remember {
        mutableStateOf<ObservationMarker?>(null)
    }

    // Links map markers to their observations
    val markerObservations = remember {
        mutableStateMapOf<Long, ObservationMarker>()
    }

    // Links grouped markers to their observations
    val markerClusters = remember {
        mutableStateMapOf<Long, ObservationCluster>()
    }

    // Stores lines connecting shifted markers to their GPS locations
    val connectorLines = remember {
        mutableStateListOf<Polyline>()
    }

    // Stores trail paths displayed on the map
    val trailLines = remember {
        mutableStateListOf<Polyline>()
    }

    // Connects each displayed trail line to its saved trail
    val trailPolylineTrails = remember {
        mutableMapOf<Long, Trail>()
    }

    // Draws saved trail GPS paths on the map
    fun displayTrails(
        currentMap: MapLibreMap,
        trails: List<Trail>,
    ) {
        // Remove previously displayed trail paths
        trailLines.forEach { line ->
            currentMap.removePolyline(line)
        }
        trailLines.clear()
        trailPolylineTrails.clear()

        // Draw each visible trail
        trails.forEach { trail ->
            try {
                val points = TrailGeo.decode(trail.pathEncoded)

                // A trail needs at least two points to form a line
                if (points.size >= 2) {
                    // Private trails are grey; shared trails are green.
                    val trailColor = if (trail.visibility == TrailVisibility.PRIVATE) {
                        Color.rgb(139, 144, 153)
                    } else {
                        Color.rgb(46, 158, 79)
                    }

                    val polyline = currentMap.addPolyline(
                        PolylineOptions()
                            .addAll(points.map { point ->
                                LatLng(point.lat, point.lng)
                            })
                            .color(trailColor)
                            .width(5f)
                    )
                    trailLines.add(polyline)
                    trailPolylineTrails[polyline.id] = trail
                }
            } catch (e: Exception) {
                Log.e("EkhoMap", "Could not draw trail: ${trail.id}", e)
            }
        }
    }
    LaunchedEffect(map, mapStyleReady, visibleTrails, showTrails) {
        val currentMap = map

        if (currentMap != null && mapStyleReady) {
            displayTrails(
                currentMap = currentMap,
                trails = if (showTrails) visibleTrails else emptyList()
            )
        }
    }

    // Tracks the expanded cluster
    var expandedCluster by remember {
        mutableStateOf<ObservationCluster?>(null)
    }

    // Stores markers displayed when a cluster expands
    val expandedMarkers = remember {
        mutableStateListOf<org.maplibre.android.annotations.Marker>()
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    var hasLocationPermission by remember { mutableStateOf(context.hasAnyLocationPermission()) }
    var permissionRequestFinished by remember { mutableStateOf(hasLocationPermission) }
    var appLocationPermissionsDialogDismissed by remember { mutableStateOf(false) }
    var returningFromSettings by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        permissionRequestFinished = true
    }

    val requestLocationPermission: () -> Unit = {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Launch location request when map starts
    LaunchedEffect(Unit) { requestLocationPermission() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = context.hasAnyLocationPermission()
                hasLocationPermission = granted
                if (granted) {
                    appLocationPermissionsDialogDismissed = false
                    returningFromSettings = false
                } else if (returningFromSettings) {
                    returningFromSettings = false
                    permissionRequestFinished = false   // hide our dialog while the system prompt shows
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // For when location permissions are set to "Don't allow"
    // (Android sometimes won't allow app to prompt again (depends on version))
    if (permissionRequestFinished && !hasLocationPermission && !appLocationPermissionsDialogDismissed) {
        AlertDialog(
            onDismissRequest = { appLocationPermissionsDialogDismissed = true },
            title = { Text("Location permission needed") },
            text = {
                Text(
                    "Location access is turned off but is required for certain features"
                )
            },

            confirmButton = {
                Button(onClick = {
                    returningFromSettings = true
                    context.openAppSettings()
                }) {
                    Text("Open Settings")
                }
            },

            dismissButton = {
                TextButton(onClick = { appLocationPermissionsDialogDismissed = true }) {
                    Text("Not now")
                }
            }
        )
    }

    val mapView = remember {
        MapLibre.getInstance(context)

        MapView(context).apply {
            onCreate(null)

            getMapAsync { loadedMap ->
                map = loadedMap

                // Refresh observation clusters after zooming or moving
                loadedMap.addOnCameraIdleListener {
                    cameraRevision++
                }

                // Handle observation and cluster marker clicks
                loadedMap.setOnMarkerClickListener { marker ->
                    val cluster = markerClusters[marker.id]

                    if (cluster != null) {
                        // Collapse any previously expanded cluster
                        collapseCluster(
                            map = loadedMap,
                            expandedMarkers = expandedMarkers,
                            markerObservations = markerObservations
                        )
                        expandedMarkers.clear()

                        if (expandedCluster == cluster) {
                            // Collapse the selected cluster
                            expandedCluster = null
                        } else {
                            // Expand the selected cluster
                            expandedCluster = cluster

                            expandedMarkers.addAll(
                                expandCluster(
                                    context = context,
                                    map = loadedMap,
                                    cluster = cluster,
                                    markerObservations = markerObservations
                                )
                            )
                        }

                        true
                    } else {
                        // Open details for an individual observation
                        selectedObservation = markerObservations[marker.id]
                        selectedObservation != null
                    }
                }

                // Handle clicks on saved trail paths
                loadedMap.setOnPolylineClickListener { polyline ->
                    val trail = trailPolylineTrails[polyline.id]

                    if (trail != null) {
                        // Open the selected trail's details
                        onOpenTrail(trail.id)
                        true
                    } else {
                        false
                    }
                }

                // Set the initial map location
                loadedMap.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(34.1628, -119.0436))
                    .zoom(14.0)
                    .build()

                // Enable zoom gestures
                loadedMap.uiSettings.isZoomGesturesEnabled = true

                // Load the map style
                loadedMap.setStyle(
                    Style.Builder().fromUri(
                        "https://tiles.openfreemap.org/styles/liberty"
                    )
                ) { style ->
                    Log.d(
                        "EkhoMap",
                        "Map style loaded. Number of layers: ${style.layers.size}"
                    )
                    mapStyleReady = true
                }
            }
        }
    }

    // Track the user's live location
    DisposableEffect(map, hasLocationPermission, mapStyleReady) {
        val currentMap = map

        if (currentMap == null || !hasLocationPermission || !mapStyleReady) {
            onDispose { }
        } else {
            val locationClient =
                LocationServices.getFusedLocationProviderClient(context)

            // Request location updates every 5 seconds
            val locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                5000L
            )
                .setMinUpdateIntervalMillis(3000L)
                .build()

            // Update the user's marker whenever a new location arrives
            val locationCallback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val location = result.lastLocation ?: return

                    val position = LatLng(
                        location.latitude,
                        location.longitude
                    )
                    currentUserLocation = position

                    if (userLocationMarker == null) {
                        userLocationMarker = currentMap.addMarker(
                            MarkerOptions()
                                .position(position)
                                .title("Your location")
                                .icon(createUserLocationIcon(context))
                        )
                    } else {
                        userLocationMarker?.position = position
                    }
                }
            }

            try {
                locationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    Looper.getMainLooper()
                ).addOnFailureListener { exception ->
                    Log.e("EkhoMap", "Location tracking failed", exception)
                }
            } catch (e: SecurityException) {
                Log.e("EkhoMap", "Location permission was lost", e)
            }

            // Stop tracking when leaving the map
            onDispose {
                locationClient.removeLocationUpdates(locationCallback)

                userLocationMarker?.let { marker ->
                    currentMap.removeMarker(marker)
                }

                userLocationMarker = null
            }
        }
    }
    // Restore saved Journal and Firestore observations
    LaunchedEffect(activeUser.userId, mapStyleReady, resumeRevision, retryRevision) {

        if (!mapStyleReady) return@LaunchedEffect

        if (!activeUser.isSignedIn) {
            ownPins = emptyList()
            areaPins = emptyList()
            loadedCells = null
            observations.clear()

            map?.let { currentMap ->
                displayClusters(
                    context = context,
                    map = currentMap,
                    observations = filteredObservations,
                    markerObservations = markerObservations,
                    markerClusters = markerClusters,
                    userLocation = currentUserLocation,
                    connectorLines = connectorLines

                )
            }

            return@LaunchedEffect
        }

        ownPins = try {
            pinRepository.ownPins().also { ownPinsFailed = false }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            ownPinsFailed = true
            Log.e("MapPins", "Failed to load own pins", e)
            emptyList()
        }
        loadedCells = null   // the area is read again below
    }

    val resumeOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(resumeOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumeRevision++
        }
        resumeOwner.lifecycle.addObserver(observer)
        onDispose { resumeOwner.lifecycle.removeObserver(observer) }
    }

    // Public pins for the cells on screen, 600 ms after the camera stops
    LaunchedEffect(cameraRevision, mapStyleReady, activeUser.userId, loadedCells, retryRevision) {
        if (!mapStyleReady || !activeUser.isSignedIn) return@LaunchedEffect
        val currentMap = map ?: return@LaunchedEffect
        kotlinx.coroutines.delay(600)
        val region = currentMap.projection.visibleRegion.latLngBounds
        val cells = PinViewport.cellsFor(
            MapBounds(region.latitudeSouth, region.longitudeWest, region.latitudeNorth, region.longitudeEast)
        )
        if (cells == null) {
            zoomedOut = true
            publicPinsFailed = false
            areaPins = emptyList()
            loadedCells = emptySet()
            return@LaunchedEffect
        }
        zoomedOut = false
        if (!PinViewport.needsReload(loadedCells, cells)) return@LaunchedEffect
        try {
            areaPins = pinRepository.publicPinsIn(cells)
            loadedCells = cells
            publicPinsFailed = false
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            publicPinsFailed = true
            Log.e("MapPins", "Failed to load public pins for the screen", e)
            areaPins = emptyList()
        }
    }

    LaunchedEffect(ownPins, areaPins, activeUser.userId, resumeRevision) {
        while (true) {
            val now = System.currentTimeMillis()
            val pins = PinLoadRules.merge(ownPins, areaPins, now)
            shownPins = pins
            observations.clear()
            observations.addAll(pins.map { it.toObservationMarker(activeUser.userId) })
            expandedMarkers.clear()
            expandedCluster = null
            val nextExpiry = pins.minOfOrNull { it.expiresAtMillis } ?: break
            kotlinx.coroutines.delay((nextExpiry - System.currentTimeMillis()).coerceAtLeast(1))
        }
    }

    // Refresh map markers when search or filters change
    LaunchedEffect(filteredObservations, mapStyleReady, cameraRevision, currentUserLocation) {
        if (!mapStyleReady) return@LaunchedEffect

        map?.let { currentMap ->
            // Remove any expanded cluster markers
            collapseCluster(
                map = currentMap,
                expandedMarkers = expandedMarkers,
                markerObservations = markerObservations
            )

            expandedMarkers.clear()
            expandedCluster = null

            // Display only matching observations
            displayClusters(
                context = context,
                map = currentMap,
                observations = filteredObservations,
                markerObservations = markerObservations,
                markerClusters = markerClusters,
                userLocation = currentUserLocation,
                connectorLines = connectorLines
            )
        }
    }
    // Manage the MapView lifecycle
    DisposableEffect(mapView) {
        mapView.onStart()
        mapView.onResume()

        onDispose {
            // Remove trail paths before destroying the map
            trailLines.forEach { line ->
                map?.removePolyline(line)
            }
            trailLines.clear()

            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Display the MapLibre map
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        // Observation search panel
        if (showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search observations") },
                placeholder = { Text("Common or scientific name") },
                singleLine = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.85f)
                    .padding(top = AppStyle.dimens.lg)
            )
        }

        // Observation category filter panel
        if (showFilters) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.85f)
                    .padding(top = AppStyle.dimens.lg)
            ) {
                Column(
                    modifier = Modifier.padding(AppStyle.dimens.lg)
                ) {
                    Text("Filter by category")

                    ObservationCategory.values().forEach { category ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = category in selectedCategories,
                                onCheckedChange = { checked ->
                                    selectedCategories = if (checked) {
                                        selectedCategories + category
                                    } else {
                                        selectedCategories - category
                                    }
                                }
                            )

                            Text(
                                when (category) {
                                    ObservationCategory.PLANT -> "Plants"
                                    ObservationCategory.ANIMAL -> "Animals"
                                    ObservationCategory.INSECT -> "Insects"
                                    ObservationCategory.FUNGI -> "Fungi"
                                }
                            )
                        }
                    }
                    Text(
                        "Filter by trails",
                        modifier = Modifier.padding(top = AppStyle.dimens.md)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = showTrails,
                            onCheckedChange = { showTrails = it }
                        )
                        Text("Show trails")
                    }

                    Text(
                        "Filter by user",
                        modifier = Modifier.padding(top = AppStyle.dimens.md)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = showMyPins,
                            onCheckedChange = { showMyPins = it }
                        )
                        Text("My pins")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = showOtherUsersPins,
                            onCheckedChange = { showOtherUsersPins = it }
                        )
                        Text("Other users' pins")
                    }
                    val species = PinSpeciesRules.speciesIn(shownPins)
                    if (species.isNotEmpty()) {
                        Text("Show one species", modifier = Modifier.padding(top = AppStyle.dimens.md))
                        Column(
                            modifier = Modifier
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            species.forEach { item ->
                                TextButton(onClick = { speciesFilter = item.cardId }) {
                                    Text("${item.name} (${item.count})")
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = AppStyle.dimens.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppStyle.dimens.sm)
        ) {
            speciesFilter?.let { id ->
                val name = shownPins.firstOrNull { it.cardId == id }?.commonName?.ifBlank { null } ?: "one species"
                androidx.compose.material3.FilterChip(
                    selected = true,
                    onClick = { speciesFilter = null },
                    label = { Text("Showing: $name (tap to clear)") },
                    modifier = Modifier.testTag("map-species-chip")
                )
            }
            if (trailLoadFailed || ownPinsFailed || publicPinsFailed) {
                androidx.compose.material3.Surface(color = AppStyle.colors.surface) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val layers = listOfNotNull(
                            "trails".takeIf { trailLoadFailed },
                            "your pins".takeIf { ownPinsFailed },
                            "public pins".takeIf { publicPinsFailed },
                        )
                        Text("Couldn't load " + layers.joinToString(), modifier = Modifier.weight(1f))
                        TextButton(onClick = { retryRevision++ }) { Text("Retry") }
                    }
                }
            }
            locationMessage?.let { message ->
                androidx.compose.material3.Surface(color = AppStyle.colors.surface) {
                    TextButton(onClick = { locationMessage = null }) { Text(message) }
                }
            }
            if (zoomedOut) {
                androidx.compose.material3.Surface(
                    color = AppStyle.colors.surface,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(AppStyle.dimens.md),
                    modifier = Modifier.testTag("map-zoom-hint")
                ) {
                    Text(
                        "Zoom in to see other people's observations",
                        modifier = Modifier.padding(AppStyle.dimens.md),
                        style = AppStyle.type.caption
                    )
                }
            }
        }

        // Map controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(AppStyle.dimens.lg),
            verticalArrangement = Arrangement.spacedBy(AppStyle.dimens.sm)
        ) {
            FloatingActionButton(
                onClick = onNewObservation,
                containerColor = AppStyle.colors.accent,
                contentColor = AppStyle.colors.onAccent,
            ) {
                Icon(
                    imageVector = Icons.Filled.PhotoCamera,
                    contentDescription = "New observation"
                )
            }
        }
        // My Location button
        IconButton(
            onClick = {
                getObservationLocation(context) { location ->
                    if (location != null) {
                        locationMessage = null
                        map?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                location,
                                16.0
                            )
                        )
                    } else {
                        locationMessage = if (context.hasAnyLocationPermission()) {
                            "Location is unavailable. Try again in an open area."
                        } else "Allow location access to center the map."
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(AppStyle.dimens.lg)
        ) {
            Icon(
                imageVector = Icons.Filled.MyLocation,
                contentDescription = "My Location"
            )
        }
        // Show details for the selected observation
        selectedObservation?.let { observation ->
            ObservationDetails(
                observation = observation,
                loadPhoto = { pin ->
                    val own = runCatching { pinRepository.pinPhoto(pin.id) }.getOrNull()
                    own ?: if (pin.isOwn) runCatching { journalPhotos.observationPhoto(pin.id, 0) }.getOrNull() else null
                },
                onOpenCard = { id ->
                    selectedObservation = null
                    onOpenCard(id)
                },
                onDismiss = {
                    selectedObservation = null
                }
            )
        }
    }
}


// Creates the red icon for the user's location
private fun createUserLocationIcon(context: android.content.Context): MapIcon {
    val size = 64

    val bitmap = Bitmap.createBitmap(
        size,
        size,
        Bitmap.Config.ARGB_8888
    )

    val canvas = Canvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Light red outer circle
    paint.color = Color.argb(65, 244, 67, 54)
    canvas.drawCircle(32f, 32f, 30f, paint)

    // White border
    paint.color = Color.WHITE
    canvas.drawCircle(32f, 32f, 19f, paint)

    // Red center
    paint.color = Color.RED
    canvas.drawCircle(32f, 32f, 14f, paint)

    return IconFactory.getInstance(context).fromBitmap(bitmap)
}
