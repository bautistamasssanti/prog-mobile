package com.example.motorsportstats.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_race_weekends")
data class FavoriteRaceWeekend(
    @PrimaryKey(autoGenerate = true)
    val id : Long = 0,
    val season: Int,
    val round: Int,
    val name: String,
    val raceDate: String,
)