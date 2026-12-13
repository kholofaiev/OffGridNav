package com.example.offgridnav.ui.views

import android.content.Context
import android.graphics.Color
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.offgridnav.clases.PoiEntry
import com.example.offgridnav.clases.RegionConfig
import com.example.offgridnav.ui.factories.PoiMarkerIconFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.tileprovider.util.SimpleRegisterReceiver
import org.osmdroid.tileprovider.modules.OfflineTileProvider
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.io.FileOutputStream
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent


@Composable
fun AppMapView(
    pois: List<PoiEntry>,
    initialCenter: GeoPoint,
    initialZoom: Double,
    tileSourceName: String,
    minZoom: Int,
    maxZoom: Int,
    onPoiClick: (PoiEntry) -> Unit,
    modifier: Modifier = Modifier,
    regionSlug: String? = null,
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
        RegionConfig.load(context, regionSlug ?: RegionConfig.load(context).slug)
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
            val tileSource = remember(tileSourceName, minZoom, maxZoom, tileExtension, tileSizePixels) {
                XYTileSource(
                    tileSourceName,
                    minZoom,
                    maxZoom,
                    resolvedTileSize,
                    tileExtension,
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
                    scrollableAreaLimit?.let { bounds ->
                        setScrollableAreaLimitDouble(bounds)
                    }

                    val startCenter = savedCenter ?: initialCenter
                    val startZoom = savedZoom ?: initialZoom
                    controller.setCenter(startCenter)
                    controller.setZoom(startZoom)

                    addMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean {
                            val c = mapCenter
                            onCameraChanged?.invoke(GeoPoint(c.latitude, c.longitude), zoomLevelDouble)
                            return false
                        }

                        override fun onZoom(event: ZoomEvent?): Boolean {
                            val c = mapCenter
                            onCameraChanged?.invoke(GeoPoint(c.latitude, c.longitude), event?.zoomLevel ?: zoomLevelDouble)
                            return false
                        }
                    })
                }
            }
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

                    map.overlays.removeAll { it is Marker }
                    pois.forEach { poi ->
                        val marker = Marker(mapView).apply {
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
                        mapView.overlays.add(marker)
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