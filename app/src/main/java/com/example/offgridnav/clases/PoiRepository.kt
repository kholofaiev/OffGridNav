package com.example.offgridnav.clases

import android.content.Context
import kotlinx.coroutines.flow.Flow

class PoiRepository private constructor(
    private val appContext: Context,
    private val regionConfig: RegionConfig,
    private val poiDao: PoiDao
) {
    val activeRegion: RegionConfig
        get() = regionConfig

    // --- Read-only access to reference POI data ---

    fun observeAllPois(): Flow<List<PoiEntry>> = poiDao.observeAllPois()

    fun observeByCategory(category: String): Flow<List<PoiEntry>> =
        poiDao.observeByCategory(category)

    fun observeByCategoryAndSubcategory(
        category: String,
        subcategory: String?
    ): Flow<List<PoiEntry>> = poiDao.observeByCategoryAndSubcategory(category, subcategory)

    fun observeFavorites(): Flow<List<PoiEntry>> = poiDao.observeFavorites()

    fun observePoiById(id: Long): Flow<PoiEntry?> = poiDao.observePoiById(id)

    suspend fun getPoiCount(): Int = poiDao.getPoiCount()

    suspend fun getPoiById(id: Long): PoiEntry? = poiDao.getPoiById(id)

    // --- Permitted user-state mutation ---

    suspend fun toggleFavorite(id: Long) {
        poiDao.toggleFavorite(id)
    }

    companion object {
        @Volatile
        private var instance: PoiRepository? = null
        private var cachedSlug: String? = null

        fun getInstance(context: Context, regionSlug: String): PoiRepository {
            val appCtx = context.applicationContext
            val config = RegionConfig.load(appCtx, regionSlug)

            val existing = instance
            if (existing != null && cachedSlug == config.slug) {
                return existing
            }

            return synchronized(this) {
                val current = instance
                if (current != null && cachedSlug == config.slug) {
                    return@synchronized current
                }

                val db = AppDatabase.getInstance(appCtx, config.slug)
                val created = PoiRepository(
                    appContext = appCtx,
                    regionConfig = config,
                    poiDao = db.poiDao()
                )
                cachedSlug = config.slug
                instance = created
                created
            }
        }
    }
}