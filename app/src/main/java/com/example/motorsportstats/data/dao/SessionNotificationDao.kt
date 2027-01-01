package com.example.motorsportstats.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.motorsportstats.data.entity.SessionNotification

@Dao
interface SessionNotificationDao {

    @Insert
    suspend fun addSessionNotifications(sessionNotifications: List<SessionNotification>)

    @Query("DELETE FROM session_notifications")
    suspend fun deleteAllSessionNotifications()

    @Query("SELECT * FROM session_notifications")
    suspend fun getAllSessionNotifications(): List<SessionNotification>

    @Transaction
    suspend fun replaceAllSessionNotifications(sessionNotifications: List<SessionNotification>) {
        deleteAllSessionNotifications()
        addSessionNotifications(sessionNotifications)
    }
}