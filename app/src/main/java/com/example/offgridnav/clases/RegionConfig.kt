package com.example.offgridnav.clases

import android.content.Context
import org.json.JSONObject
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint

data class RegionConfig(
    val slug: String,
    val displayName: String,
    val exploreTitle: String,
    val storage: StorageConfig,
    val map: MapConfig
) {
    data class StorageConfig(
        val database: DatabaseConfig,
        val mbtiles: MbtilesConfig,
        val photos: PhotosConfig
    )

    data class DatabaseConfig(
        val fileName: String,
        val assetPath: String
    )

    data class MbtilesConfig(
        val tileSourceName: String,
        val fileName: String,
        val assetPath: String,
        val defaultTileExtension: String,
        val defaultTileSizePixels: Int
    )

    data class PhotosConfig(
        val assetFolder: String,
        val supportedExtensions: List<String>
    )

    data class MapConfig(
        val initialCenter: GeoPoint,
        val initialZoom: Double,
        val minZoom: Int,
        val maxZoom: Int,
        val bounds: BoundingBox
    )

    val regionDirPath: String
        get() = "regions/$slug"

    val dbFileName: String
        get() = storage.database.fileName

    val dbAssetPath: String
        get() = storage.database.assetPath

    val photosAssetFolder: String
        get() = storage.photos.assetFolder

    companion object {
        @Volatile
        private var cachedConfig: RegionConfig? = null
        private var cachedSlug: String? = null

        fun load(context: Context, regionSlug: String): RegionConfig {
            val cleanSlug = regionSlug.trim()
            require(cleanSlug.isNotEmpty()) { "regionSlug must not be blank" }

            val existing = cachedConfig
            if (existing != null && cachedSlug == cleanSlug) {
                return existing
            }

            return synchronized(this) {
                val current = cachedConfig
                if (current != null && cachedSlug == cleanSlug) {
                    return@synchronized current
                }

                val configAssetPath = "regions/$cleanSlug/config.json"
                val jsonString = context.applicationContext.assets
                    .open(configAssetPath)
                    .bufferedReader()
                    .use { it.readText() }

                val root = JSONObject(jsonString)
                val storageObj = root.getJSONObject("storage")
                val dbObj = storageObj.optJSONObject("database")
                val mbtilesObj = storageObj.getJSONObject("mbtiles")
                val photosObj = storageObj.optJSONObject("photos")
                val mapObj = root.getJSONObject("map")
                val centerObj = mapObj.getJSONObject("initialCenter")
                val boundsObj = mapObj.getJSONObject("bounds")

                val resolvedSlug = root.optString("slug", cleanSlug).ifBlank { cleanSlug }

                val extArray = photosObj?.optJSONArray("supportedExtensions")
                val extensions = if (extArray != null) {
                    List(extArray.length()) { idx -> extArray.getString(idx) }
                } else {
                    listOf("jpg", "jpeg", "png", "webp")
                }

                val parsed = RegionConfig(
                    slug = resolvedSlug,
                    displayName = root.optString("displayName", resolvedSlug),
                    exploreTitle = root.optString("exploreTitle", "Explore"),
                    storage = StorageConfig(
                        database = DatabaseConfig(
                            fileName = dbObj?.optString("fileName", "$resolvedSlug.db")
                                ?.ifBlank { "$resolvedSlug.db" }
                                ?: "$resolvedSlug.db",
                            assetPath = dbObj?.optString(
                                "assetPath",
                                "regions/$resolvedSlug/$resolvedSlug.db"
                            )?.ifBlank { "regions/$resolvedSlug/$resolvedSlug.db" }
                                ?: "regions/$resolvedSlug/$resolvedSlug.db"
                        ),
                        mbtiles = MbtilesConfig(
                            tileSourceName = mbtilesObj.optString(
                                "tileSourceName",
                                "${resolvedSlug}Tiles"
                            ),
                            fileName = mbtilesObj.optString(
                                "fileName",
                                "${resolvedSlug}Tiles.mbtiles"
                            ),
                            assetPath = mbtilesObj.optString(
                                "assetPath",
                                "regions/$resolvedSlug/${resolvedSlug}Tiles.mbtiles"
                            ),
                            defaultTileExtension = mbtilesObj.optString(
                                "defaultTileExtension",
                                ".png"
                            ),
                            defaultTileSizePixels = mbtilesObj.optInt(
                                "defaultTileSizePixels",
                                256
                            )
                        ),
                        photos = PhotosConfig(
                            assetFolder = photosObj?.optString(
                                "assetFolder",
                                "regions/$resolvedSlug/photos"
                            )?.ifBlank { "regions/$resolvedSlug/photos" }
                                ?: "regions/$resolvedSlug/photos",
                            supportedExtensions = extensions
                        )
                    ),
                    map = MapConfig(
                        initialCenter = GeoPoint(
                            centerObj.getDouble("latitude"),
                            centerObj.getDouble("longitude")
                        ),
                        initialZoom = mapObj.getDouble("initialZoom"),
                        minZoom = mapObj.getInt("minZoom"),
                        maxZoom = mapObj.getInt("maxZoom"),
                        bounds = BoundingBox(
                            boundsObj.getDouble("north"),
                            boundsObj.getDouble("east"),
                            boundsObj.getDouble("south"),
                            boundsObj.getDouble("west")
                        )
                    )
                )

                cachedSlug = cleanSlug
                cachedConfig = parsed
                parsed
            }
        }
    }
}