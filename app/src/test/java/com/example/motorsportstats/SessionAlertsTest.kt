package com.example.motorsportstats

import com.example.motorsportstats.data.entity.SessionNotification
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.data.notifications.NotificationSession.FREE_PRACTICE1
import com.example.motorsportstats.data.notifications.NotificationSession.QUALIFYING
import com.example.motorsportstats.data.notifications.NotificationSession.RACE
import com.example.motorsportstats.functions.getNewRaces
import com.example.motorsportstats.functions.getSessionAlerts
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SessionAlertsTest {
    private val australia = RaceWeekend(
        season = "2027", round = "1", raceName = "Australian Grand Prix", date = "2027-03-07", time = "04:00:00Z",
        FirstPractice = Session("2027-03-05", "01:30:00Z"), Qualifying = Session("2027-03-06", "05:00:00Z"),
    )
    private val china = RaceWeekend(season = "2027", round = "2", raceName = "Chinese Grand Prix", date = "2027-03-14", time = null)

    private fun alerts(now: String, vararg weekends: RaceWeekend) = getSessionAlerts(weekends.toList(), Instant.parse(now))
    private fun known(season: String, round: String, name: String) =
        SessionNotification(notificationId = 1, raceName = name, circuitName = "", season = season, round = round, notificationSessionType = RACE)

    @Test fun `each session is alerted 15 minutes before`() {
        assertEquals(
            listOf(FREE_PRACTICE1 to "2027-03-05T01:15:00Z", QUALIFYING to "2027-03-06T04:45:00Z", RACE to "2027-03-07T03:45:00Z"),
            alerts("2027-01-01T00:00:00Z", australia).map { it.notificationSessionType to "${it.alertAt}" },
        )
    }

    @Test fun `what already happened has no alert`() {
        assertEquals(listOf(QUALIFYING, RACE), alerts("2027-03-05T01:20:00Z", australia).map { it.notificationSessionType })
        assertEquals(emptyList<Any>(), alerts("2027-03-08T00:00:00Z", australia))
    }

    @Test fun `without a time only the race comes, and without alert`() {
        val weekend = china.copy(FirstPractice = Session("2027-03-12", ""))
        assertEquals(listOf(RACE to null), alerts("2027-01-01T00:00:00Z", weekend).map { it.notificationSessionType to it.alertAt })
    }

    @Test fun `new races are found by name, not by round`() {
        val all = alerts("2027-01-01T00:00:00Z", australia, china)
        fun names(vararg known: SessionNotification) = getNewRaces(all, known.toList()).map { it.raceName }
        assertEquals(listOf("Australian Grand Prix", "Chinese Grand Prix"), names())
        assertEquals(listOf("Chinese Grand Prix"), names(known("2027", "2", "Australian Grand Prix")))
        assertEquals(listOf("Australian Grand Prix"), names(known("2026", "1", "Australian Grand Prix"), known("2027", "1", "Chinese Grand Prix")))
    }
}
