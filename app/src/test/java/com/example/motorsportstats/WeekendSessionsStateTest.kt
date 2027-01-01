package com.example.motorsportstats

import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.data.notifications.NotificationSession
import com.example.motorsportstats.data.notifications.NotificationSession.FREE_PRACTICE1
import com.example.motorsportstats.data.notifications.NotificationSession.QUALIFYING
import com.example.motorsportstats.data.notifications.NotificationSession.RACE
import com.example.motorsportstats.data.notifications.NotificationSession.SPRINT
import com.example.motorsportstats.data.notifications.NotificationSession.SPRINT_QUALIFYING
import com.example.motorsportstats.functions.hasFinished
import com.example.motorsportstats.functions.isInProgress
import com.example.motorsportstats.functions.sessions
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class WeekendSessionsStateTest {
    private val sprintWeekend = RaceWeekend(
        date = "2024-04-21", time = "07:00:00Z", FirstPractice = Session("2024-04-19", "03:30:00Z"),
        SprintQualifying = Session("2024-04-19", "07:30:00Z"), Sprint = Session("2024-04-20", "03:00:00Z"), Qualifying = Session("2024-04-20", "07:00:00Z"),
    )

    /** In progress and finished. */
    private fun RaceWeekend.at(now: String, session: NotificationSession) = Instant.parse(now).let { isInProgress(session, it) to hasFinished(session, it) }

    @Test fun `only the sessions of that weekend, in the order they happen`() {
        assertEquals(listOf(FREE_PRACTICE1, SPRINT_QUALIFYING, SPRINT, QUALIFYING, RACE), sprintWeekend.sessions().keys.toList())
        assertEquals(listOf(RACE), RaceWeekend(date = "1970-03-07").sessions().keys.toList())
    }

    @Test fun `a race lasts two hours`() {
        assertEquals(false to false, sprintWeekend.at("2024-04-21T06:59:00Z", RACE))
        assertEquals(true to false, sprintWeekend.at("2024-04-21T08:59:00Z", RACE))
        assertEquals(false to true, sprintWeekend.at("2024-04-21T09:01:00Z", RACE))
    }

    @Test fun `the others last one`() {
        for ((session, start) in listOf(FREE_PRACTICE1 to "2024-04-19T03:30", SPRINT_QUALIFYING to "2024-04-19T07:30", SPRINT to "2024-04-20T03:00", QUALIFYING to "2024-04-20T07:00")) {
            val begins = Instant.parse("$start:00Z")
            assertEquals("$session", false to false, sprintWeekend.at("${begins.minusSeconds(60)}", session))
            assertEquals("$session", true to false, sprintWeekend.at("${begins.plusSeconds(59 * 60)}", session))
            assertEquals("$session", false to true, sprintWeekend.at("${begins.plusSeconds(61 * 60)}", session))
        }
    }

    @Test fun `without a time it starts at midnight`() {
        val old = RaceWeekend(date = "1970-03-07", time = "")
        assertEquals(true to false, old.at("1970-03-07T01:00:00Z", RACE))
        assertEquals(false to true, old.at("1970-03-07T02:01:00Z", RACE))
    }

    @Test fun `without a date it already happened`() {
        assertEquals(false to true, RaceWeekend(Qualifying = Session()).at("2024-04-21T00:00:00Z", QUALIFYING))
    }

    @Test fun `a session that is not there never happens`() {
        assertEquals(false to false, RaceWeekend(date = "1970-03-07").at("2024-04-21T00:00:00Z", QUALIFYING))
    }
}
