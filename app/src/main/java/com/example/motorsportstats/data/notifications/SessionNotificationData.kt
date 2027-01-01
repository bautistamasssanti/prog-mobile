package com.example.motorsportstats.data.notifications

import java.time.Instant

data class SessionNotificationData(
    val raceName: String,
    val season: String,
    val round: String,
    val circuitName: String,
    val notificationSessionType: NotificationSession,
    val alertAt: Instant? // null while the session has no time
) {
    val id: Int get() = notificationId(season, round, notificationSessionType.name)
}

fun notificationId(season: String, round: String, sessionType: String): Int = "${season}_${round}_$sessionType".hashCode()
