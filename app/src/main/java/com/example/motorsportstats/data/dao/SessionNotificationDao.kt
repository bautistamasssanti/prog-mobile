package com.example.motorsportstats.data.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.motorsportstats.data.entity.SessionNotification

@Dao
interface SessionNotificationDao {

    @Insert
    suspend fun addSessionNotification(sessionNotification: SessionNotification)

    @Insert
    suspend fun addSessionNotifications(sessionNotifications: List<SessionNotification>)

    @Delete
    suspend fun deleteSessionNotification(sessionNotification: SessionNotification)

    @Query("DELETE FROM session_notifications WHERE notificationId = :notificationId")
    fun deleteSessionNotificationById(notificationId: Int)

    @Query("DELETE FROM session_notifications")
    suspend fun deleteAllSessionNotifications()

    @Query("SELECT * FROM session_notifications")
    fun getAllSessionNotifications(): LiveData<List<SessionNotification>>

    @Query("SELECT * FROM session_notifications WHERE notificationId = :notificationId LIMIT 1")
    fun getSessionNotificationById(notificationId: Int): SessionNotification
}