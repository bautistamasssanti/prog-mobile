package com.example.motorsportstats.data.notifications

import com.example.motorsportstats.data.f1.weekend.Session

data class SessionNotificationData(
    val raceName: String,
    val season: String,
    val round: String,
    val circuitName: String,
    val notificationSessionType: NotificationSession,
    val sessionDate: Session
)
