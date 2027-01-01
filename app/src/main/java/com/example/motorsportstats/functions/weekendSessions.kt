package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.data.notifications.NotificationSession
import java.time.Duration
import java.time.Instant

/** The shortest each one can last, so its data may still be missing after that. */
private val NotificationSession.duration get() = Duration.ofHours(if (this == NotificationSession.RACE) 2 else 1)

/** The ones of that weekend, in the order they happen. */
fun RaceWeekend.sessions(): Map<NotificationSession, Session> = listOf(
    NotificationSession.FREE_PRACTICE1 to FirstPractice,
    NotificationSession.FREE_PRACTICE2 to SecondPractice,
    NotificationSession.FREE_PRACTICE3 to ThirdPractice,
    NotificationSession.SPRINT_QUALIFYING to SprintQualifying,
    NotificationSession.SPRINT to Sprint,
    NotificationSession.QUALIFYING to Qualifying,
    NotificationSession.RACE to Session(date, time.orEmpty()),
).mapNotNull { (type, session) -> session?.let { type to it } }.toMap()

fun RaceWeekend.hasFinished(type: NotificationSession, now: Instant): Boolean =
    sessions()[type]?.let { it.start() + type.duration < now } ?: false

fun RaceWeekend.isInProgress(type: NotificationSession, now: Instant): Boolean =
    sessions()[type]?.let { it.start() < now } == true && !hasFinished(type, now)

/** Old seasons have no times, and then it counts from midnight. */
private fun Session.start(): Instant =
    Instant.parse("${date.ifEmpty { "2000-01-01" }}T${time.ifEmpty { "00:00:00" }.removeSuffix("Z")}Z")
