package com.despiertame.app.ui.home

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.despiertame.app.data.Favorite
import com.despiertame.app.data.FavoritesDataStore
import com.despiertame.app.data.DestinationDataStore
import com.despiertame.app.data.NominatimApi
import com.despiertame.app.data.NominatimResult
import com.despiertame.app.data.SettingsDataStore
import com.despiertame.app.service.AlarmForegroundService
import com.despiertame.app.util.AvatarLocationOverlay
import com.despiertame.app.util.PermissionHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.MapEventsOverlay



@Composable
fun HomeScreen(
    dataStore: DestinationDataStore,
    onNavigateToAlarm: () -> Unit
) {
    val context = LocalContext.current
    val destination by dataStore.destinationFlow.collectAsState(initial = null)
    val isAlarmActive by dataStore.isAlarmActiveFlow.collectAsState(initial = false)
    val scope = rememberCoroutineScope()

    val favoritesDataStore = remember { FavoritesDataStore(context) }
    val settingsDataStore = remember { SettingsDataStore(context) }
    val favorites by favoritesDataStore.favoritesFlow.collectAsState(initial = emptyList())
    val nickname by settingsDataStore.nicknameFlow.collectAsState(initial = "")
    val avatarPath by settingsDataStore.avatarPathFlow.collectAsState(initial = "")

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<NominatimResult>>(emptyList()) }
    var showDropdown by remember { mutableStateOf(false) }
    var selectedLat by remember { mutableStateOf(destination?.lat) }
    var selectedLng by remember { mutableStateOf(destination?.lng) }
    var radiusKm by remember { mutableFloatStateOf(destination?.radius ?: 3f) }
    var isSearching by remember { mutableStateOf(false) }
    var map by remember { mutableStateOf<MapView?>(null) }
    var isLocating by remember { mutableStateOf(false) }
    var avatarOverlay by remember { mutableStateOf<AvatarLocationOverlay?>(null) }
    var showFavoritesSheet by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showSaveFavoriteDialog by remember { mutableStateOf(false) }

    val nominatimApi = remember { NominatimApi() }

    val fineLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    val backgroundLocationLauncher = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }
    } else null
    val notificationLauncher = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }
    } else null

    LaunchedEffect(searchQuery) {
        if (searchQuery.length < 3) {
            searchResults = emptyList()
            showDropdown = false
            return@LaunchedEffect
        }
        delay(1000)
        isSearching = true
        searchResults = nominatimApi.search(searchQuery)
        isSearching = false
        showDropdown = searchResults.isNotEmpty()
    }

val primaryColor = MaterialTheme.colorScheme.primary

    fun updateMarker() {
        map?.let { mv ->
            mv.overlays.removeAll { it is Marker }
            val lat = selectedLat ?: return@let
            val lng = selectedLng ?: return@let
            val marker = Marker(mv).apply {
                position = GeoPoint(lat, lng)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = searchQuery.ifBlank { "Destino" }
            }
            mv.overlays.add(marker)
            mv.invalidate()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AndroidMapView(
            modifier = Modifier.fillMaxSize(),
            onMapReady = { mapView ->
                map = mapView
                val overlay = AvatarLocationOverlay(
                    context = context,
                    mapView = mapView,
                    tintColor = primaryColor
                )
                mapView.overlays.add(overlay)
                avatarOverlay = overlay

                destination?.let { dest ->
                    selectedLat = dest.lat
                    selectedLng = dest.lng
                    radiusKm = dest.radius
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(dest.lat, dest.lng)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = dest.name
                    }
                    mapView.overlays.add(marker)
                    mapView.controller.setCenter(GeoPoint(dest.lat, dest.lng))
                    mapView.controller.setZoom(14.0)
                }
            },
            onMapClick = { lat, lng ->
                selectedLat = lat
                selectedLng = lng
                searchQuery = ""
                updateMarker()
            }
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 53.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Buscar dirección…",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.5.dp
                            )
                        }
                    },
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    modifier = Modifier.size(36.dp),
                    onClick = { showProfileDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Perfil",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    modifier = Modifier.size(36.dp),
                    onClick = { showFavoritesSheet = true }
                ) {
                    Icon(
                        imageVector = if (favorites.isNotEmpty()) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Favoritos",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = showDropdown,
                onDismissRequest = { showDropdown = false },
                modifier = Modifier.fillMaxWidth()
            ) {
                searchResults.forEach { result ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = result.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2
                            )
                        },
                        onClick = {
                            selectedLat = result.lat
                            selectedLng = result.lng
                            searchQuery = result.displayName
                            showDropdown = false
                            updateMarker()
                            map?.let { mv ->
                                mv.controller.animateTo(
                                    GeoPoint(result.lat, result.lng),
                                    14.0, 1000L
                                )
                            }
                        }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = {
                        map?.let { mv ->
val myLocOverlay = mv.overlays.find {
                            it is AvatarLocationOverlay
                        } as? AvatarLocationOverlay
                        myLocOverlay?.centerOnLastFix(mv)
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Mi ubicación",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Radio: %.1f km".format(radiusKm),
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (isAlarmActive) {
                            Text(
                                text = "Alarma activa",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Slider(
                        value = radiusKm,
                        onValueChange = { radiusKm = it },
                        valueRange = 0.5f..10f,
                        steps = 18,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    if (selectedLat != null && selectedLng != null) {
                        Text(
                            text = "Destino seleccionado",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (selectedLat != null && selectedLng != null && !isAlarmActive) {
                        OutlinedButton(
                            onClick = { showSaveFavoriteDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Guardar como favorito",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Button(
                        onClick = {
                            val lat = selectedLat
                            val lng = selectedLng
                            if (lat == null || lng == null) return@Button

                            if (isAlarmActive) {
                                val stopIntent = Intent(context, AlarmForegroundService::class.java).apply {
                                    action = AlarmForegroundService.ACTION_STOP
                                }
                                context.startForegroundService(stopIntent)
                                scope.launch {
                                    dataStore.setAlarmActive(false)
                                }
                            } else {
                                if (!PermissionHelper.hasFineLocation(context)) {
                                    fineLocationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                    return@Button
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                                    !PermissionHelper.hasBackgroundLocation(context)) {
                                    backgroundLocationLauncher?.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                                    return@Button
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !PermissionHelper.hasNotificationPermission(context)) {
                                    notificationLauncher?.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    return@Button
                                }

                                scope.launch {
                                    dataStore.saveDestination(
                                        DestinationDataStore.Destination(
                                            lat = lat,
                                            lng = lng,
                                            radius = radiusKm,
                                            name = searchQuery
                                        )
                                    )
                                    dataStore.setAlarmActive(true)
                                }

                                val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                                    action = AlarmForegroundService.ACTION_START
                                    putExtra(AlarmForegroundService.EXTRA_LAT, lat)
                                    putExtra(AlarmForegroundService.EXTRA_LNG, lng)
                                    putExtra(AlarmForegroundService.EXTRA_RADIUS, radiusKm * 1000f)
                                }
                                context.startForegroundService(serviceIntent)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAlarmActive)
                                MaterialTheme.colorScheme.error
                            else
                                MaterialTheme.colorScheme.primary
                        ),
                        enabled = selectedLat != null && selectedLng != null
                    ) {
                        Icon(
                            imageVector = if (isAlarmActive) Icons.Default.Adjust
                            else Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isAlarmActive) "Desactivar alarma"
                            else "Activar alarma",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }

    if (showFavoritesSheet) {
        FavoritesSheet(
            favorites = favorites,
            onDismiss = { showFavoritesSheet = false },
            onSelectFavorite = { favorite ->
                selectedLat = favorite.lat
                selectedLng = favorite.lng
                radiusKm = favorite.radius
                searchQuery = favorite.name
                showFavoritesSheet = false
                updateMarker()
                map?.let { mv ->
                    mv.controller.animateTo(
                        GeoPoint(favorite.lat, favorite.lng),
                        14.0, 1000L
                    )
                }
            },
            onDeleteFavorite = { id ->
                scope.launch { favoritesDataStore.removeFavorite(id) }
            }
        )
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("Cerrar")
                }
            },
            title = {},
            text = {
                ProfileDialog(
                    currentNickname = nickname,
                    currentAvatarPath = avatarPath,
                    onSave = { nick, avPath ->
                        scope.launch {
                            settingsDataStore.setNickname(nick)
                            settingsDataStore.setAvatarPath(avPath)
                        }
                        updateMarker()
                    },
                    onDismiss = { showProfileDialog = false }
                )
            }
        )
    }

    if (showSaveFavoriteDialog) {
        var favName by remember { mutableStateOf(searchQuery) }
        AlertDialog(
            onDismissRequest = { showSaveFavoriteDialog = false },
            title = { Text("Guardar favorito") },
            text = {
                OutlinedTextField(
                    value = favName,
                    onValueChange = { favName = it },
                    label = { Text("Nombre del destino") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val lat = selectedLat ?: return@Button
                        val lng = selectedLng ?: return@Button
                        if (favorites.size >= 10) return@Button
                        scope.launch {
                            favoritesDataStore.addFavorite(favName, lat, lng, radiusKm)
                        }
                        showSaveFavoriteDialog = false
                    },
                    enabled = favorites.size < 10
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveFavoriteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    LaunchedEffect(avatarPath, nickname) {
        avatarOverlay?.updateAvatar(
            path = avatarPath.ifBlank { null },
            nickname = nickname
        )
    }

    LaunchedEffect(Unit) {
        if (false) {
            onNavigateToAlarm()
        }
    }
}

@Composable
fun AndroidMapView(
    modifier: Modifier = Modifier,
    onMapReady: (MapView) -> Unit,
    onMapClick: (Double, Double) -> Unit
) {
    val context = LocalContext.current

    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = "com.despiertame.app/1.0"
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(6.0)
            controller.setCenter(GeoPoint(-34.6037, -58.3816))
            isTilesScaledToDpi = true
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> mapView.onResume()
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(mapView) {
        val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                p?.let { onMapClick(it.latitude, it.longitude) }
                return true
            }

            override fun longPressHelper(p: GeoPoint?): Boolean = false
        })
        mapView.overlays.add(0, eventsOverlay)
        onMapReady(mapView)
    }

    androidx.compose.ui.viewinterop.AndroidView(
        factory = { mapView },
        modifier = modifier
    )
}


