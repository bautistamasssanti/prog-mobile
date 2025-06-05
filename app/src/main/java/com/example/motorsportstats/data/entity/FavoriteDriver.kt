package com.example.motorsportstats.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_drivers")
data class FavoriteDriver(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val driverId: String,
    val driverName: String,
    val driverSurname: String,
    val driverNationality: String,
    val driverNumber : String = "",
    val driverUrl : String = ""
)
