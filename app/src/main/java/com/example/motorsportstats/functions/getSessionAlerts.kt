package com.example.motorsportstats.functions

import com.example.motorsportstats.data.entity.SessionNotification
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.data.notifications.NotificationSession
import com.example.motorsportstats.data.notifications.SessionNotificationData
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

private val BEFORE_SESSION = Duration.ofMinutes(15)

/** The sessions still to alert. The races of today or later always come, even without a time, to know which ones are new. */
fun getSessionAlerts(weekends: List<RaceWeekend>, now: Instant): List<SessionNotificationData> = weekends.flatMap { weekend ->
    val isRaceAhead = weekend.date >= now.atOffset(ZoneOffset.UTC).toLocalDate().toString()
    listOf(
        NotificationSession.FREE_PRACTICE1 to weekend.FirstPractice,
        NotificationSession.FREE_PRACTICE2 to weekend.SecondPractice,
        NotificationSession.FREE_PRACTICE3 to weekend.ThirdPractice,
        NotificationSession.SPRINT_QUALIFYING to weekend.SprintQualifying,
        NotificationSession.SPRINT to weekend.Sprint,
        NotificationSession.QUALIFYING to weekend.Qualifying,
        NotificationSession.RACE to Session(weekend.date, weekend.time.orEmpty()),
    ).mapNotNull { (type, session) ->
        val alertAt = session?.start()?.minus(BEFORE_SESSION)
        val isAhead = if (type == NotificationSession.RACE) isRaceAhead else alertAt != null && alertAt > now
        if (!isAhead) null
        else SessionNotificationData(
            raceName = weekend.raceName,
            season = weekend.season,
            round = weekend.round,
            circuitName = weekend.Circuit.circuitName,
            notificationSessionType = type,
            alertAt = alertAt,
        )
    }
}

/** By name: when a race is cancelled, the rounds after it change their number. */
fun getNewRaces(alerts: List<SessionNotificationData>, known: List<SessionNotification>): List<SessionNotificationData> {
    val knownRaces = known.map { it.season to it.raceName }.toSet()
    return alerts.filter { it.notificationSessionType == NotificationSession.RACE && (it.season to it.raceName) !in knownRaces }
}

/** Null if the API does not have the time yet. */
private fun Session.start(): Instant? = try {
    Instant.parse("${date}T$time")
} catch (e: DateTimeParseException) {
    null
}
