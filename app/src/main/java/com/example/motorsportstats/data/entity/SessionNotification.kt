package com.example.motorsportstats.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.data.notifications.NotificationSession

@Entity(tableName = "session_notifications")
data class SessionNotification (
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val notificationId: Int,
    val raceName: String,
    val season: String,
    val round: String,
    val notificationSessionType: NotificationSession
)



