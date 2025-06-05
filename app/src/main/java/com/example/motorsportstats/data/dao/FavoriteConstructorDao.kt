package com.example.motorsportstats.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.motorsportstats.data.entity.FavoriteConstructor

@Dao
interface FavoriteConstructorDao {
    @Insert
    suspend fun addFavorite(favoriteConstructor: FavoriteConstructor)

    @Delete
    suspend fun deleteFavorite(favoriteConstructor: FavoriteConstructor)

    @Query("DELETE FROM favorite_constructors WHERE constructorId = :constructorId")
    suspend fun deleteFavoriteByConstructorId(constructorId: String)

    @Query("SELECT * FROM favorite_constructors WHERE constructorId = :constructorId")
    fun getFavoriteByConstructorId(constructorId: String): FavoriteConstructor?

    @Query("SELECT * FROM favorite_constructors")
    fun getAllConstructorsFavorites(): LiveData<List<FavoriteConstructor>>

}