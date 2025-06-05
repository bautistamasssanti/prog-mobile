package com.example.motorsportstats.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.motorsportstats.data.entity.FavoriteDriver

@Dao
interface FavoriteDriverDao {

    @Insert
    suspend fun addFavorite(favoriteRaceDriver: FavoriteDriver)

    @Delete
    suspend fun deleteFavorite(favoriteRaceDriver: FavoriteDriver)

    @Query("DELETE FROM favorite_drivers WHERE driverId = :driverId")
    suspend fun deleteFavoriteByDriverId(driverId: String)

    @Query("SELECT * FROM favorite_drivers WHERE driverId = :driverId")
    fun getFavoriteByDriverId(driverId: String): FavoriteDriver?

    @Query("SELECT * FROM favorite_drivers")
    fun getAllDriversFavorites(): LiveData<List<FavoriteDriver>>
}