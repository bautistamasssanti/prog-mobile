package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.functions.getSeasonSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SeasonSummaryTest {
    private val races = listOf("2025-03-16", "2025-03-23", "2025-12-07").mapIndexed { index, date ->
        RaceWeekend(round = "${index + 1}", date = date, Sprint = if (index == 1) Session("2025-03-22", "") else null)
    }

    private fun driver(id: String, points: String, wins: String) =
        DriverStanding("1", "1", points, wins, Driver(driverId = id), emptyList())

    private fun summary(vararg drivers: DriverStanding, today: String = "2025-12-08") = getSeasonSummary(
        races, drivers.toList(),
        listOf(ConstructorStanding("1", "1", "833", "14", Constructor(constructorId = "mclaren"))),
        LocalDate.parse(today),
    )

    @Test fun `the champion is not always who won the most`() {
        val result = summary(driver("norris", "423", "7"), driver("verstappen", "421", "8"), driver("stroll", "33", "0"))
        assertTrue(result.isFinished)
        assertEquals(3 to 1, result.rounds to result.sprints)
        assertEquals("norris", result.driver?.driverId)
        assertEquals("2", result.pointsAhead)
        assertEquals("mclaren", result.constructor?.constructorId)
        assertEquals(listOf("verstappen"), result.topWinners.map { it.driverId })
        assertEquals(8 to 2, result.mostWins to result.winners)
    }

    @Test fun `half points and ties`() {
        assertEquals("0.5", summary(driver("lauda", "72", "5"), driver("prost", "71.5", "7")).pointsAhead)
        assertEquals("10", summary(driver("a", "30", "1"), driver("b", "20.0", "1")).pointsAhead)
        val tied = summary(driver("a", "20", "2"), driver("b", "20", "2"), driver("c", "9", "1"))
        assertNull(tied.pointsAhead)
        assertEquals(listOf("a", "b"), tied.topWinners.map { it.driverId })
        assertEquals(3, tied.winners)
    }

    @Test fun `a season in progress is not finished until the day after the last race`() {
        val drivers = arrayOf(driver("a", "25", "1"), driver("b", "18", "0"))
        assertEquals(2, summary(*drivers, today = "2025-06-01").completedRounds)
        assertFalse(summary(*drivers, today = "2025-06-01").isFinished)
        assertFalse(summary(*drivers, today = "2025-12-07").isFinished)
    }

    @Test fun `before the first race there is no leader`() {
        val result = summary(driver("a", "0", "0"), driver("b", "0", "0"), today = "2025-01-10")
        assertNull(result.driver)
        assertNull(result.constructor)
        assertEquals(0, result.winners)
    }
}
