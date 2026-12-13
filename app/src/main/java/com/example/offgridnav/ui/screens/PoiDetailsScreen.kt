package com.example.offgridnav.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.offgridnav.R
import com.example.offgridnav.clases.AppDatabase
import com.example.offgridnav.clases.PoiRepository
import com.example.offgridnav.clases.RegionConfig
import com.example.offgridnav.ui.views.PoiDetailContent
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoiDetailScreen(
    regionSlug: String,
    poiId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember(regionSlug) { PoiRepository.getInstance(context, regionSlug) }
    val poi by repository.observePoiById(poiId).collectAsState(initial = null)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = "Details") },
                navigationIcon = {
                    IconButton (onClick = { onBack() }) {
                        Icon(
                            painter = painterResource(id = R.drawable.back),
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val currentPoi = poi
        if (currentPoi != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PoiDetailContent(
                    poi = currentPoi,
                    onToggleFavorite = { poiId -> repository.toggleFavorite(poiId) },
                    modifier = Modifier.fillMaxWidth()
                )

                PoiPhotoImage(
                    title = currentPoi.title,
                    contentDescription = currentPoi.title,
                    regionSlug = regionSlug,
                    folderPath = repository.activeRegion.photosAssetFolder,
                    extensions = repository.activeRegion.storage.photos.supportedExtensions,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
fun PoiPhotoImage(
    title: String,
    contentDescription: String?,
    regionSlug: String,
    modifier: Modifier = Modifier,
    folderPath: String? = null,
    extensions: List<String>? = null
) {
    val context = LocalContext.current
    val regionConfig = remember(regionSlug) { RegionConfig.load(context, regionSlug) }
    val resolvedFolderPath = folderPath ?: regionConfig.photosAssetFolder
    val resolvedExtensions = extensions ?: regionConfig.storage.photos.supportedExtensions

    val slug = remember(title) {
        title.trim().replace("\\s+".toRegex(), "").lowercase()
    }

    val imageBitmap: ImageBitmap? = remember(slug, resolvedFolderPath, resolvedExtensions) {
        loadAssetImageOrNull(
            context = context,
            folderPath = resolvedFolderPath,
            baseName = slug,
            extensions = resolvedExtensions
        )
    }
    // ... rest of PoiPhotoImage stays the same

    if (imageBitmap != null) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

private fun loadAssetImageOrNull(
    context: Context,
    folderPath: String,
    baseName: String,
    extensions: List<String>
): ImageBitmap? {
    if (baseName.isEmpty()) return null

    val candidates = buildList {
        for (ext in extensions) {
            add("$folderPath/$baseName.$ext")
        }
        add("$folderPath/$baseName")
    }

    for (candidatePath in candidates) {
        try {
            context.assets.open(candidatePath).use { inputStream ->
                val bitmap: Bitmap? = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    return bitmap.asImageBitmap()
                }
            }
        } catch (_: IOException) {
            // Asset does not exist for this filename/extension; try next candidate
        }
    }
    return null
}