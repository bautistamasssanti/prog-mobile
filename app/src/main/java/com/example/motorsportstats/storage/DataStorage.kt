package com.example.motorsportstats.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.motorsportstats.data.dao.FavoriteRaceWeekendDao
import com.example.motorsportstats.data.entity.FavoriteRaceWeekend

@Database(
    entities = [FavoriteRaceWeekend::class],
    version = 1,
)
abstract class MotorsportStatsDatabase : RoomDatabase() {
    abstract fun favoriteRaceWeekendDao(): FavoriteRaceWeekendDao

    companion object {
        @Volatile
        private var INSTANCE: MotorsportStatsDatabase? = null

        fun getDatabase(context: Context): MotorsportStatsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MotorsportStatsDatabase::class.java,
                    "motorsport_stats_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}