package com.example.offgridnav.clases

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "towns")
data class Town(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val nameGa: String,
    val description: String,
    val latitude: Double,
    val placeType: String,
    val longitude: Double,
    val photoLink: String? = null,
    val minZoom: Double
    ) {

}