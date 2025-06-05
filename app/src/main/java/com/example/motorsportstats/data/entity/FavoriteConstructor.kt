package com.example.motorsportstats.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_constructors")
data class FavoriteConstructor(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val constructorId: String,
    val constructorName: String,
    val nationality: String,
    val url: String = ""
)
