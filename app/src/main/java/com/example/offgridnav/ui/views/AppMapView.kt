package com.example.offgridnav.ui.views

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.offgridnav.clases.PoiEntry
import com.example.offgridnav.clases.RegionConfig
import com.example.offgridnav.ui.factories.PoiMarkerIconFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.modules.OfflineTileProvider
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.tileprovider.util.SimpleRegisterReceiver
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.io.FileOutputStream
import com.example.offgridnav.R

private const val USER_LOCATION_MARKER_ID = "user_location"

@SuppressLint("MissingPermission")
@Composable
fun AppMapView(
    pois: List<PoiEntry>,
    initialZoom: Double,
    tileSourceName: String,
    minZoom: Int,
    maxZoom: Int,
    onPoiClick: (PoiEntry) -> Unit,
    modifier: Modifier = Modifier,
    regionSlug: String,
    mbtilesFileName: String? = null,
    assetMbtilesPath: String? = null,
    tileExtension: String? = null,
    tileSizePixels: Int? = null,
    scrollableAreaLimit: BoundingBox? = null,
    savedCenter: GeoPoint? = null,
    savedZoom: Double? = null,
    onCameraChanged: ((center: GeoPoint, zoom: Double) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val regionConfig = remember(regionSlug) {
        RegionConfig.load(context, regionSlug)
    }

    val bounds = scrollableAreaLimit ?: regionConfig.map.bounds

    val regionCenter = remember(bounds) {
        GeoPoint(
            (bounds.latNorth + bounds.latSouth) / 2.0,
            (bounds.lonEast + bounds.lonWest) / 2.0
        )
    }
    var hasAppliedInitialLocationCenter by remember(bounds) { mutableStateOf(false) }
    var hasUserMovedCamera by remember(bounds) { mutableStateOf(false) }

    var hasLocationPermission by remember {
        mutableStateOf(hasLocationPermission(context))
    }

    var mapViewRef by remember(bounds) { mutableStateOf<MapView?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasLocationPermission =
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    var userLocationInBounds by remember(bounds) { mutableStateOf<GeoPoint?>(null) }

    DisposableEffect(lifecycleOwner, hasLocationPermission, bounds) {
        if (!hasLocationPermission) {
            userLocationInBounds = null
            return@DisposableEffect onDispose {}
        }

        val locationManager =
            context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@DisposableEffect onDispose {}

        fun updateIfInside(location: Location?) {
            if (location == null) return
            val point = if (bounds.containsPoint(location.latitude, location.longitude)) {
                GeoPoint(location.latitude, location.longitude)
            } else {
                null
            }
            userLocationInBounds = point

            if (point != null && !hasAppliedInitialLocationCenter && !hasUserMovedCamera && savedCenter == null) {
                hasAppliedInitialLocationCenter = true
                mapViewRef?.controller?.setCenter(point)
                mapViewRef?.invalidate()
            }
        }

        val listener = LocationListener { location -> updateIfInside(location) }

        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { locationManager.isProviderEnabled(it) }.getOrDefault(false) }

        val lastKnown = providers
            .mapNotNull { provider ->
                runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }
        updateIfInside(lastKnown)

        providers.forEach { provider ->
            runCatching {
                locationManager.requestLocationUpdates(
                    provider,
                    3_000L,
                    5f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }

        onDispose {
            locationManager.removeUpdates(listener)
        }
    }

    val resolvedSlug = regionConfig.slug
    val resolvedFileName = mbtilesFileName ?: regionConfig.storage.mbtiles.fileName
    val resolvedAssetPath = assetMbtilesPath ?: regionConfig.storage.mbtiles.assetPath
    val resolvedTileExtension = tileExtension ?: regionConfig.storage.mbtiles.defaultTileExtension
    val resolvedTileSize = tileSizePixels ?: regionConfig.storage.mbtiles.defaultTileSizePixels

    var mbtilesFile by remember(resolvedSlug, resolvedFileName, resolvedAssetPath) {
        mutableStateOf<File?>(null)
    }

    LaunchedEffect(resolvedSlug, resolvedFileName, resolvedAssetPath) {
        mbtilesFile = null
        mbtilesFile = ensureMbtilesCopiedToRegionDir(
            context = context,
            regionConfig = regionConfig,
            mbtilesFileName = resolvedFileName,
            assetMbtilesPath = resolvedAssetPath
        )
    }

    Box(modifier = modifier) {
        val archiveFile = mbtilesFile
        if (archiveFile != null && archiveFile.exists()) {
            val tileSource = remember(
                tileSourceName,
                minZoom,
                maxZoom,
                resolvedTileExtension,
                resolvedTileSize
            ) {
                XYTileSource(
                    tileSourceName,
                    minZoom,
                    maxZoom,
                    resolvedTileSize,
                    resolvedTileExtension,
                    emptyArray()
                )
            }

            val mapView = remember(archiveFile.absolutePath, tileSource) {
                MapView(context).apply {
                    val registerReceiver = SimpleRegisterReceiver(context)
                    val offlineProvider = OfflineTileProvider(
                        registerReceiver,
                        arrayOf(archiveFile)
                    )
                    tileProvider = offlineProvider
                    setTileSource(tileSource)

                    isTilesScaledToDpi = true
                    tilesScaleFactor = 1.5f

                    setUseDataConnection(false)
                    setMultiTouchControls(true)
                    setBackgroundColor(Color.LTGRAY)
                    minZoomLevel = minZoom.toDouble()
                    maxZoomLevel = maxZoom.toDouble()
                    setScrollableAreaLimitDouble(bounds)

                    val startCenter = savedCenter ?: userLocationInBounds ?: regionCenter
                    val startZoom = savedZoom ?: initialZoom
                    controller.setCenter(startCenter)
                    controller.setZoom(startZoom)

                    addMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean {
                            val c = mapCenter
                            onCameraChanged?.invoke(
                                GeoPoint(c.latitude, c.longitude),
                                zoomLevelDouble
                            )
                            return false
                        }

                        override fun onZoom(event: ZoomEvent?): Boolean {
                            val c = mapCenter
                            onCameraChanged?.invoke(
                                GeoPoint(c.latitude, c.longitude),
                                event?.zoomLevel ?: zoomLevelDouble
                            )
                            return false
                        }
                    })
                }
            }
            mapViewRef = mapView

            DisposableEffect(lifecycleOwner, mapView) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> mapView.onResume()
                        Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    mapView.tileProvider.detach()
                    mapView.onDetach()
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { mapView },
                update = { map ->
                    map.setUseDataConnection(false)
                    map.minZoomLevel = minZoom.toDouble()
                    map.maxZoomLevel = maxZoom.toDouble()
                    map.setScrollableAreaLimitDouble(bounds)

                    val existingUserMarker = map.overlays
                        .filterIsInstance<Marker>()
                        .firstOrNull { it.id == USER_LOCATION_MARKER_ID }

                    map.overlays.removeAll { it is Marker && it.id != USER_LOCATION_MARKER_ID }

                    pois.forEach { poi ->
                        val marker = Marker(map).apply {
                            position = GeoPoint(poi.latitude, poi.longitude)
                            title = poi.title
                            snippet = null
                            infoWindow = null
                            icon = PoiMarkerIconFactory.getMarkerIcon(
                                context = context,
                                category = poi.category,
                                subcategory = poi.subcategory
                            )
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                            setOnMarkerClickListener { _, _ ->
                                onPoiClick(poi)
                                true
                            }
                        }
                        map.overlays.add(marker)
                    }

                    val userPoint = userLocationInBounds
                    if (userPoint != null) {
                        val userMarker = existingUserMarker ?: Marker(map).apply {
                            id = USER_LOCATION_MARKER_ID
                            title = "Your location"
                            snippet = null
                            infoWindow = null
                            icon = ContextCompat.getDrawable(context, R.drawable.location)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        }
                        userMarker.position = userPoint
                        if (existingUserMarker == null) {
                            map.overlays.add(userMarker)
                        }
                    } else if (existingUserMarker != null) {
                        map.overlays.remove(existingUserMarker)
                    }

                    map.invalidate()
                }
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

private fun hasLocationPermission(context: Context): Boolean {
    val fineGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fineGranted || coarseGranted
}

private suspend fun ensureMbtilesCopiedToRegionDir(
    context: Context,
    regionConfig: RegionConfig,
    mbtilesFileName: String,
    assetMbtilesPath: String
): File = withContext(Dispatchers.IO) {
    val regionDir = File(context.applicationContext.filesDir, regionConfig.regionDirPath).apply {
        mkdirs()
    }
    val destFile = File(regionDir, mbtilesFileName)
    if (destFile.exists() && destFile.length() > 0L) {
        return@withContext destFile
    }

    val tempFile = File(regionDir, "$mbtilesFileName.tmp")
    context.applicationContext.assets.open(assetMbtilesPath).use { input ->
        FileOutputStream(tempFile).use { output ->
            input.copyTo(output)
        }
    }
    if (!tempFile.renameTo(destFile)) {
        tempFile.copyTo(destFile, overwrite = true)
        tempFile.delete()
    }
    destFile
}

fun BoundingBox.containsPoint(lat: Double, lon: Double): Boolean {
    val withinLat = lat in latSouth..latNorth
    val withinLon = if (lonWest <= lonEast) {
        lon in lonWest..lonEast
    } else {
        lon >= lonWest || lon <= lonEast
    }
    return withinLat && withinLon
}