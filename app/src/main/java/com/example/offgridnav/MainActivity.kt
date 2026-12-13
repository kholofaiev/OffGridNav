package com.example.offgridnav

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.preference.PreferenceManager
import com.example.offgridnav.ui.screens.NavGraph
import com.example.offgridnav.ui.theme.OffGridNavTheme
import org.osmdroid.config.Configuration
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val ctx = applicationContext
        val config = Configuration.getInstance()
        config.load(ctx, PreferenceManager.getDefaultSharedPreferences(ctx))
        config.userAgentValue = packageName
        config.osmdroidBasePath = File(ctx.filesDir, "osmdroid").apply { mkdirs() }
        config.osmdroidTileCache = File(ctx.cacheDir, "osmdroid").apply { mkdirs() }

        val activeRegionSlug = "burren" // Points to assets/regions/burren/region.json

        setContent {
            OffGridNavTheme {
                NavGraph(regionSlug = activeRegionSlug)
            }
        }
    }
}