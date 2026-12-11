package com.example.offgridnav.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.example.offgridnav.clases.AppDatabase
import com.example.offgridnav.clases.PoiEntry
import com.example.offgridnav.ui.views.AppMapView
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.offgridnav.ui.views.NavigationRow
import com.example.offgridnav.ui.views.PoiDetailContent
import androidx.compose.runtime.saveable.rememberSaveable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.getInstance(context).poiDao() }
    val pois by dao.observeAllPois().collectAsState(initial = emptyList())
    var selectedPoi by remember { mutableStateOf<PoiEntry?>(null) }
    val Bounds = remember {
        BoundingBox(
            /* north = */ 53.175,
            /* east = */ -8.85,
            /* south = */ 52.88,
            /* west = */ -9.50
        )
    }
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
            initialCenter = GeoPoint(53.00, -9.15),
            initialZoom = 13.0,
            tileSourceName = "burrenTiles",
            minZoom = 11,
            maxZoom = 15,
            onPoiClick = { selectedPoi = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            regionSlug = "burren",
            mbtilesFileName = "burrenTiles.mbtiles",
            assetMbtilesPath = "regions/burren/burrenTiles.mbtiles",
            scrollableAreaLimit = Bounds,
            savedCenter = savedCenter,
            savedZoom = savedZoom,
            onCameraChanged = { center, zoom ->
                savedLat = center.latitude
                savedLon = center.longitude
                savedZoom = zoom
            }
        )

        NavigationRow(modifier = Modifier.fillMaxWidth(),
            navController = navController)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val activePoi = selectedPoi
    if (activePoi != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedPoi = null },
            sheetState = sheetState
        ) {
            PoiDetailContent(poi = activePoi, dao)
        }
    }
}