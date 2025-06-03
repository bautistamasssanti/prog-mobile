package com.example.motorsportstats.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.motorsportstats.data.entity.FavoriteRaceWeekend

@Dao
interface FavoriteRaceWeekendDao {

    @Insert
    suspend fun addFavorite(favoriteRaceWeekend: FavoriteRaceWeekend)

    @Delete
    suspend fun deleteFavorite(favoriteRaceWeekend: FavoriteRaceWeekend)

    @Query("DELETE FROM favorite_race_weekends WHERE season = :season AND round = :round")
    suspend fun deleteFavoriteBySeasonAndRound(season: Int, round: Int)

    @Query("SELECT * FROM favorite_race_weekends WHERE season = :season AND round = :round")
    fun getFavoriteBySeasonAndRound(season: Int, round: Int): FavoriteRaceWeekend?

    @Query("SELECT * FROM favorite_race_weekends")
    fun getAllRaceWeekendsFavorites(): LiveData<List<FavoriteRaceWeekend>>
}