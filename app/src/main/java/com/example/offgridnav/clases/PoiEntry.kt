package com.example.offgridnav.clases

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Ignore
import androidx.room3.Index
import androidx.room3.PrimaryKey
import org.osmdroid.util.GeoPoint
import java.time.LocalTime

@Entity(
    tableName = "pois",
    foreignKeys = [ForeignKey(
        entity = Town::class,
        parentColumns = ["id"],
        childColumns = ["townId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["townId"])])
data class PoiEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,                               // Ім'я
    val description: String,                        // Короткий опис
    val latitude: Double,                          // Широта (Latitude)
    val longitude: Double,                        // Довгота (Longitude)
    val category: String,                        // Категорія
    val subcategory: String,                    // Підкатегорія
    var rating: Float? = null,                 // Рейтинг
    val reviewCount: Int? = null,             // Кількість відгуків
    val photoLink: String? = null,           // Посилання на фото
    val isFavorite: Boolean = false,        // Чи є улюбленим
    val openingTime: String? = null,       // Час відкриття
    val closingTime: String? = null,      // Час закриття
    val entranceFee: Double? = null,     // Плата за вхід
    val hasParking: Boolean = false,    // Чи є парковка
    val parkingPrice: Double? = null,  // Ціна за паркування
    val inTown: Boolean = false,      // Чи в місті
    val townId: Long? = null           // Id міста

) {

    @Ignore
    fun toGeoPoint(): GeoPoint {
        return GeoPoint(latitude, longitude)
    }


}