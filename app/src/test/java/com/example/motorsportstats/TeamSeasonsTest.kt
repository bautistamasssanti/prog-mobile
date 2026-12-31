package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.functions.getTeamSeasons
import com.example.motorsportstats.seasonAnalysis.markStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamSeasonsTest {
    private fun result(driver: String, team: String, position: String, points: String = "0", grid: String = "9", number: String = driver) = Result(
        number = number, position = "1", positionText = position, points = points, Driver = Driver(driverId = driver, familyName = driver),
        Constructor = Constructor(constructorId = team, name = team), grid = grid, laps = "", status = "", Time = null, FastestLap = null,
    )

    private fun time(team: String, q1: String, q2: String? = null, q3: String? = null) =
        QualifyingResult(Constructor = Constructor(constructorId = team), Q1 = q1, Q2 = q2, Q3 = q3)

    private fun official(vararg points: Pair<String, String>) =
        points.map { (team, points) -> ConstructorStanding("1", "1", points, "0", Constructor(constructorId = team, name = team)) }

    private fun teams(
        results: Map<Int, List<Result>>,
        sprints: Map<Int, List<Result>> = emptyMap(),
        qualifying: Map<Int, List<QualifyingResult>> = emptyMap(),
        official: List<ConstructorStanding> = official("red" to "0", "blue" to "0"),
    ) = getTeamSeasons(results, sprints, qualifying, official)

    @Test fun `the points add up after each round, with the sprints`() {
        val season = teams(
            results = mapOf(2 to listOf(result("a", "red", "1", "25")), 1 to listOf(result("a", "red", "3", "15"), result("b", "red", "4", "12"), result("c", "blue", "R"))),
            sprints = mapOf(2 to listOf(result("b", "red", "1", "8"))),
        )
        val (red, blue) = season.teams
        assertEquals(listOf(1, 2), season.rounds)
        assertEquals(mapOf(1 to 27.0, 2 to 60.0), red.points)
        assertEquals(mapOf(1 to 0.0, 2 to 0.0), blue.points)
        assertEquals(listOf("a" to 40.0, "b" to 20.0), red.drivers.map { it.name to it.points })
        assertEquals(1, red.wins) // the sprint is not one
    }

    @Test fun `the order and the total are the official ones`() {
        val season = teams(
            mapOf(1 to listOf(result("a", "red", "1", "10"), result("c", "blue", "2", "8"), result("d", "green", "3"))),
            official = official("blue" to "8", "red" to "0"),
        )
        assertEquals(listOf("blue", "red", "green"), season.teams.map { it.id })
        assertNull(season.teams[0].differentOfficialPoints)
        assertEquals(0.0, season.teams[1].differentOfficialPoints!!, 0.0)
        assertNull(season.teams[2].differentOfficialPoints) // it is not in the table
    }

    @Test fun `with an odd number of rounds the middle one is in the second half`() {
        val points = listOf("1", "2", "3", "4", "5", "6", "7")
        val red = teams(points.withIndex().associate { (i, it) -> i + 1 to listOf(result("a", "red", "5", it)) }).teams[0]
        assertEquals(6.0 to 22.0, red.pointsByHalf)
        assertNull(teams((1..5).associateWith { listOf(result("a", "red", "5", "1")) }).teams[0].pointsByHalf)
    }

    @Test fun `each team is measured in the last part it reached`() {
        val season = teams(
            mapOf(1 to listOf(result("a", "red", "1"), result("c", "blue", "2"))),
            qualifying = mapOf(1 to listOf(time("red", "1:41.000", "1:40.500", "1:40.000"), time("red", "1:39.900"), time("blue", "1:42.000", "1:41.505"))),
        )
        assertEquals(0.0, season.teams[0].qualifyingGaps.getValue(1), 1e-9)
        assertEquals(1.0, season.teams[1].qualifyingGaps.getValue(1), 1e-9)
        assertTrue(season.hasQualifying)
    }

    @Test fun `qualifying needs times in half of the races`() {
        val results = (1..4).associateWith { listOf(result("a", "red", "1")) }
        fun timed(vararg rounds: Int) = teams(results, qualifying = rounds.associateWith { listOf(time("red", "59.500")) } + (4 to listOf(time("red", ""))))
        assertFalse(timed(1).hasQualifying)
        assertTrue(timed(1, 3).hasQualifying)
        assertEquals(setOf(1, 3), timed(1, 3).teams[0].qualifyingGaps.keys)
    }

    @Test fun `a wet qualifying does not move the usual gap`() {
        val season = teams(
            (1..6).associateWith { listOf(result("a", "red", "1"), result("c", "blue", "2")) },
            qualifying = (1..6).associateWith { listOf(time("red", "1:40.000"), time("blue", if (it == 2) "1:50.000" else if (it > 3) "1:42.000" else "1:41.000")) },
        )
        val (first, second) = season.teams[1].gapByHalf!!
        assertEquals(1.0, first!!, 1e-9)
        assertEquals(2.0, second!!, 1e-9)
    }

    @Test fun `race days count cars, also with more than two or a shared one`() {
        val red = teams(mapOf(
            1 to listOf(result("a", "red", "1", "9"), result("b", "red", "2", "6"), result("c", "red", "3", "4")),
            2 to listOf(result("a", "red", "5", "1", number = "7"), result("b", "red", "5", "1", number = "7")),
            3 to listOf(result("a", "red", "8"), result("b", "red", "R")),
            4 to listOf(result("x", "blue", "1", "9")),
        )).teams[0]
        assertEquals(1, red.racesWithTwoInPoints)
        assertEquals(1, red.racesWithOneInPoints)
        assertEquals(1, red.racesWithoutPoints) // it did not go to the last one
    }

    @Test fun `only who started can retire`() {
        val red = teams(mapOf(
            1 to listOf(result("a", "red", "R"), result("b", "red", "W")),
            2 to listOf(result("a", "red", "D"), result("b", "red", "F")),
            3 to listOf(result("a", "red", "12"), result("b", "red", "R")),
        )).teams[0]
        assertEquals(2, red.retirements)
        assertEquals(4, red.starts)
    }

    @Test fun `the marks of a chart are round numbers`() {
        assertEquals(listOf(200.0, 50.0, 0.2, 1.0, 1.0), listOf(736.0, 204.0, 1.0, 5.0, 0.0).map(::markStep).map { Math.round(it * 100) / 100.0 })
    }

    @Test fun `highlights`() {
        val red = teams(mapOf(
            1 to listOf(result("a", "red", "1", grid = "1"), result("b", "red", "2")),
            2 to listOf(result("a", "red", "2"), result("b", "red", "R", grid = "1")),
            3 to listOf(result("a", "red", "1"), result("b", "red", "3")),
        )).teams[0]
        assertEquals(listOf(2, 5, 1, 2), listOf(red.wins, red.podiums, red.oneTwos, red.firstPlaceStarts))
    }
}
