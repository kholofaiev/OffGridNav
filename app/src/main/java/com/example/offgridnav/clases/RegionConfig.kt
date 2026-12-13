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
        val regionsBaseDir: String,
        val regionDirPattern: String,
        val database: DatabaseConfig,
        val mbtiles: MbtilesConfig,
        val photos: PhotosConfig
    )

    data class DatabaseConfig(
        val fileNamePattern: String,
        val assetPathPattern: String,
        val defaultFileName: String,
        val defaultAssetPath: String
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
        val assetFolderPattern: String,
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
        get() = regionDirPattern.ifBlank { "${storage.regionsBaseDir}/$slug" }
            .replace("{slug}", slug)

    val dbFileName: String
        get() = storage.database.fileNamePattern.replace("{slug}", slug)
            .ifBlank { storage.database.defaultFileName }

    val dbAssetPath: String
        get() = storage.database.assetPathPattern.replace("{slug}", slug)
            .ifBlank { storage.database.defaultAssetPath }

    val photosAssetFolder: String
        get() = storage.photos.assetFolderPattern.replace("{slug}", slug)
            .ifBlank { storage.photos.assetFolder }

    private val regionDirPattern: String
        get() = storage.regionDirPattern

    companion object {
        @Volatile
        private var cachedConfig: RegionConfig? = null
        private var cachedSlug: String? = null

        fun load(context: Context, regionSlug: String = "burren"): RegionConfig {
            val existing = cachedConfig
            if (existing != null && cachedSlug == regionSlug) {
                return existing
            }

            return synchronized(this) {
                val current = cachedConfig
                if (current != null && cachedSlug == regionSlug) {
                    return@synchronized current
                }

                val jsonString = context.applicationContext.assets
                    .open("regions/$regionSlug/config.json")
                    .bufferedReader()
                    .use { it.readText() }

                val root = JSONObject(jsonString)
                val storageObj = root.getJSONObject("storage")
                val dbObj = storageObj.getJSONObject("database")
                val mbtilesObj = storageObj.getJSONObject("mbtiles")
                val photosObj = storageObj.getJSONObject("photos")
                val mapObj = root.getJSONObject("map")
                val centerObj = mapObj.getJSONObject("initialCenter")
                val boundsObj = mapObj.getJSONObject("bounds")

                val extArray = photosObj.optJSONArray("supportedExtensions")
                val extensions = if (extArray != null) {
                    List(extArray.length()) { idx -> extArray.getString(idx) }
                } else {
                    listOf("jpg", "jpeg", "png", "webp")
                }

                val parsed = RegionConfig(
                    slug = root.optString("slug", regionSlug),
                    displayName = root.optString("displayName", regionSlug),
                    exploreTitle = root.optString("exploreTitle", "Explore"),
                    storage = StorageConfig(
                        regionsBaseDir = storageObj.optString("regionsBaseDir", "regions"),
                        regionDirPattern = storageObj.optString("regionDirPattern", "regions/{slug}"),
                        database = DatabaseConfig(
                            fileNamePattern = dbObj.optString("fileNamePattern", "{slug}.db"),
                            assetPathPattern = dbObj.optString(
                                "assetPathPattern",
                                "regions/{slug}/{slug}.db"
                            ),
                            defaultFileName = dbObj.optString("defaultFileName", "$regionSlug.db"),
                            defaultAssetPath = dbObj.optString(
                                "defaultAssetPath",
                                "regions/$regionSlug/$regionSlug.db"
                            )
                        ),
                        mbtiles = MbtilesConfig(
                            tileSourceName = mbtilesObj.optString("tileSourceName", "${regionSlug}Tiles"),
                            fileName = mbtilesObj.optString("fileName", "${regionSlug}Tiles.mbtiles"),
                            assetPath = mbtilesObj.optString(
                                "assetPath",
                                "regions/$regionSlug/${regionSlug}Tiles.mbtiles"
                            ),
                            defaultTileExtension = mbtilesObj.optString("defaultTileExtension", ".png"),
                            defaultTileSizePixels = mbtilesObj.optInt("defaultTileSizePixels", 256)
                        ),
                        photos = PhotosConfig(
                            assetFolder = photosObj.optString(
                                "assetFolder",
                                "regions/$regionSlug/photos"
                            ),
                            assetFolderPattern = photosObj.optString(
                                "assetFolderPattern",
                                "regions/{slug}/photos"
                            ),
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

                cachedSlug = regionSlug
                cachedConfig = parsed
                parsed
            }
        }
    }
}