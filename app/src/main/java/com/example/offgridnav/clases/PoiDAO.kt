package com.example.offgridnav.clases

import androidx.room3.Dao
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PoiDao {

    // --- Read-only queries for region reference data ---

    @Query("SELECT * FROM pois ORDER BY title ASC")
    fun observeAllPois(): Flow<List<PoiEntry>>

    @Query("SELECT * FROM pois WHERE category = :category ORDER BY title ASC")
    fun observeByCategory(category: String): Flow<List<PoiEntry>>

    @Query(
        """
        SELECT * FROM pois
        WHERE category = :category
          AND subcategory = :subcategory
        ORDER BY title ASC
        """
    )
    fun observeByCategoryAndSubcategory(
        category: String,
        subcategory: String?
    ): Flow<List<PoiEntry>>

    @Query("SELECT * FROM pois WHERE isFavorite = 1 ORDER BY title ASC")
    fun observeFavorites(): Flow<List<PoiEntry>>

    @Query("SELECT * FROM pois WHERE id = :id LIMIT 1")
    fun observePoiById(id: Long): Flow<PoiEntry?>

    @Query("SELECT COUNT(*) FROM pois")
    suspend fun getPoiCount(): Int

    @Query("SELECT * FROM pois WHERE id = :id LIMIT 1")
    suspend fun getPoiById(id: Long): PoiEntry?

    // --- Allowed user-state mutations ---

    @Query("UPDATE pois SET isFavorite = CASE WHEN isFavorite = 0 THEN 1 ELSE 0 END WHERE id = :id")
    suspend fun toggleFavorite(id: Long)
}