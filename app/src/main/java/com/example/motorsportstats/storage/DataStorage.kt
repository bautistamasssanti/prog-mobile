package com.example.motorsportstats.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.example.motorsportstats.data.dao.FavoriteConstructorDao
import com.example.motorsportstats.data.dao.FavoriteDriverDao
import com.example.motorsportstats.data.dao.FavoriteRaceWeekendDao
import com.example.motorsportstats.data.dao.SessionNotificationDao
import com.example.motorsportstats.data.entity.FavoriteConstructor
import com.example.motorsportstats.data.entity.FavoriteDriver
import com.example.motorsportstats.data.entity.FavoriteRaceWeekend
import com.example.motorsportstats.data.entity.SessionNotification

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    fun sessionNotificationDao(@ApplicationContext context: Context): SessionNotificationDao =
        MotorsportStatsDatabase.getDatabase(context).sessionNotificationDao()
}

@Database(
    entities = [FavoriteRaceWeekend::class, FavoriteDriver::class, FavoriteConstructor::class, SessionNotification::class],
    version = 6,
)
abstract class MotorsportStatsDatabase : RoomDatabase() {
    abstract fun favoriteRaceWeekendDao(): FavoriteRaceWeekendDao
    abstract fun favoriteDriverDao(): FavoriteDriverDao
    abstract fun favoriteConstructorDao(): FavoriteConstructorDao
    abstract fun sessionNotificationDao(): SessionNotificationDao

    companion object {
        @Volatile
        private var INSTANCE: MotorsportStatsDatabase? = null

        fun getDatabase(context: Context): MotorsportStatsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MotorsportStatsDatabase::class.java,
                    "motorsport_stats_database"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}