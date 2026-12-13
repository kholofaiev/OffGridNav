package com.example.offgridnav.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.example.offgridnav.clases.AppDatabase
import com.example.offgridnav.clases.PoiEntry
import com.example.offgridnav.clases.PoiRepository
import com.example.offgridnav.clases.RegionConfig
import com.example.offgridnav.ui.views.AppMapView
import com.example.offgridnav.ui.views.NavigationRow
import com.example.offgridnav.ui.views.PoiDetailContent
import org.osmdroid.util.GeoPoint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    regionSlug: String,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember(regionSlug) { PoiRepository.getInstance(context, regionSlug) }
    val regionConfig = repository.activeRegion
    val pois by repository.observeAllPois().collectAsState(initial = emptyList())
    var selectedPoi by remember { mutableStateOf<PoiEntry?>(null) }

    var savedLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var savedLon by rememberSaveable { mutableStateOf<Double?>(null) }
    var savedZoom by rememberSaveable { mutableStateOf<Double?>(null) }
    val savedCenter = remember(savedLat, savedLon) {
        if (savedLat != null && savedLon != null) {
            GeoPoint(savedLat!!, savedLon!!)
        } else {
            null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {
        AppMapView(
            pois = pois,
            initialCenter = regionConfig.map.initialCenter,
            initialZoom = regionConfig.map.initialZoom,
            tileSourceName = regionConfig.storage.mbtiles.tileSourceName,
            minZoom = regionConfig.map.minZoom,
            maxZoom = regionConfig.map.maxZoom,
            onPoiClick = { selectedPoi = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            regionSlug = regionConfig.slug,
            mbtilesFileName = regionConfig.storage.mbtiles.fileName,
            assetMbtilesPath = regionConfig.storage.mbtiles.assetPath,
            tileExtension = regionConfig.storage.mbtiles.defaultTileExtension,
            tileSizePixels = regionConfig.storage.mbtiles.defaultTileSizePixels,
            scrollableAreaLimit = regionConfig.map.bounds,
            savedCenter = savedCenter,
            savedZoom = savedZoom,
            onCameraChanged = { center, zoom ->
                savedLat = center.latitude
                savedLon = center.longitude
                savedZoom = zoom
            }
        )

        NavigationRow(
            modifier = Modifier.fillMaxWidth(),
            navController = navController
        )
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val activePoi = selectedPoi
    if (activePoi != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedPoi = null },
            sheetState = sheetState
        ) {
            PoiDetailContent(
                poi = activePoi,
                onToggleFavorite = { poiId -> repository.toggleFavorite(poiId) }
            )
        }
    }
}