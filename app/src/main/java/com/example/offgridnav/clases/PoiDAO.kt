package com.example.offgridnav.clases

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Update
import androidx.room3.Upsert
import com.example.offgridnav.clases.PoiEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface PoiDao {

    // --- Observable Queries (update automatically when data changes) ---

    @Query("SELECT * FROM pois ORDER BY title ASC")
    fun observeAllPois(): Flow<List<PoiEntry>>

    @Query("SELECT * FROM pois WHERE category = :category ORDER BY title ASC")
    fun observeByCategory(category: String): Flow<List<PoiEntry>>

    @Query(
        """
        SELECT * FROM pois
        WHERE category = :category
          AND (subcategory = :subcategory)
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

    // --- One-Shot Reads & Writes ---

    @Query("SELECT COUNT(*) FROM pois")
    suspend fun getPoiCount(): Int

    @Query("SELECT * FROM pois WHERE id = :id LIMIT 1")
    suspend fun getPoiById(id: Long): PoiEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoi(poi: PoiEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(pois: List<PoiEntry>)

    @Upsert
    suspend fun upsertPoi(poi: PoiEntry): Long

    @Upsert
    suspend fun upsertAll(pois: List<PoiEntry>)

    @Update
    suspend fun updatePoi(poi: PoiEntry)

    @Delete
    suspend fun deletePoi(poi: PoiEntry)

    // --- Targeted Updates ---

    @Query("UPDATE pois SET isFavorite = CASE WHEN isFavorite = 0 THEN 1 ELSE 0 END WHERE id = :id")
    suspend fun toggleFavorite(id: Long)

    @Query("UPDATE pois SET openingTime = :openingTime, closingTime = :closingTime WHERE id = :id")
    suspend fun updateHours(id: Long, openingTime: String?, closingTime: String?)
}