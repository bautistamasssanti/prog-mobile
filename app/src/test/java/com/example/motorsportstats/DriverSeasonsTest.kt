package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.season.SeasonDrivers
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.functions.getDriverSeasons
import com.example.motorsportstats.functions.getDuel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DriverSeasonsTest {
    private fun driver(id: String, name: String = id, given: String = "") = Driver(driverId = id, familyName = name, givenName = given)

    private fun result(driver: String, team: String, position: String, points: String = "0", grid: String = "9", name: String = driver, given: String = "") = Result(
        number = driver, position = "1", positionText = position, points = points, Driver = driver(driver, name, given),
        Constructor = Constructor(constructorId = team, name = team), grid = grid, laps = "", status = "", Time = null, FastestLap = null,
    )

    private fun qualified(driver: String, place: Int, q1: String = "", q2: String? = null, q3: String? = null, team: String = "red") =
        QualifyingResult(position = "$place", Driver = driver(driver), Constructor = Constructor(constructorId = team), Q1 = q1, Q2 = q2, Q3 = q3)

    private fun drivers(
        results: Map<Int, List<Result>>,
        sprints: Map<Int, List<Result>> = emptyMap(),
        qualifying: Map<Int, List<QualifyingResult>> = emptyMap(),
        official: List<Pair<String, String>> = emptyList(),
    ) = getDriverSeasons(results, sprints, qualifying, official.map { (id, points) -> DriverStanding("1", "1", points, "0", driver(id), emptyList()) })

    private fun SeasonDrivers.get(id: String) = drivers.first { it.id == id }

    @Test fun `points with the sprints, in the official order, and another official total`() {
        val season = drivers(
            mapOf(1 to listOf(result("senna", "red", "1", "9"), result("prost", "red", "2", "6"), result("x", "blue", "3")), 2 to listOf(result("prost", "red", "1", "9"))),
            sprints = mapOf(2 to listOf(result("senna", "red", "1", "8"))),
            official = listOf("prost" to "15", "senna" to "9"),
        )
        assertEquals(listOf("prost", "senna", "x"), season.drivers.map { it.id })
        assertEquals(mapOf(1 to 9.0, 2 to 17.0), season.get("senna").points)
        assertEquals(1, season.get("senna").wins) // the sprint is not one
        assertEquals(9.0, season.get("senna").differentOfficialPoints!!, 0.0)
        assertNull(season.get("prost").differentOfficialPoints)
    }

    @Test fun `highlights, without who never started`() {
        val season = drivers(mapOf(
            1 to listOf(result("a", "red", "1", "25", grid = "1"), result("b", "red", "R"), result("never", "blue", "F")),
            2 to listOf(result("a", "blue", "3", "15"), result("b", "red", "D", grid = "1")),
            3 to listOf(result("a", "red", "W"), result("b", "red", "12")),
        ))
        assertEquals(listOf("a", "b"), season.drivers.map { it.id })
        val (a, b) = season.drivers
        assertEquals(listOf(1, 2, 1, 2, 2, 0, 0), listOf(a.wins, a.podiums, a.firstPlaceStarts, a.racesInPoints, a.starts, a.retirements, a.outs))
        assertEquals(listOf(0, 0, 1, 0, 3, 1, 2), listOf(b.wins, b.podiums, b.firstPlaceStarts, b.racesInPoints, b.starts, b.retirements, b.outs))
        assertEquals(listOf("red", "blue"), a.teams)
        assertEquals(mapOf(1 to 1, 2 to 3), a.finishes)
    }

    @Test fun `a repeated surname has the initial`() {
        val season = drivers(mapOf(1 to listOf(
            result("michael", "red", "1", name = "Schumacher", given = "Michael"), result("ralf", "blue", "2", name = "Schumacher", given = "Ralf"), result("a", "blue", "3", name = "Montoya"),
        )))
        assertEquals(listOf("M. Schumacher", "R. Schumacher", "Montoya"), season.drivers.map { it.name })
    }

    @Test fun `a teammate is who was in the same team in the same race`() {
        val season = drivers(mapOf(
            1 to listOf(result("leclerc", "red", "1"), result("bearman", "red", "2"), result("hulk", "blue", "3")),
            2 to listOf(result("leclerc", "red", "1"), result("sainz", "red", "2"), result("bearman", "blue", "3"), result("hulk", "blue", "4")),
            3 to listOf(result("leclerc", "red", "1"), result("sainz", "red", "2"), result("alone", "green", "3")),
        ))
        assertEquals(listOf("sainz" to setOf(2, 3), "bearman" to setOf(1)), season.get("leclerc").teammates.map { it.id to it.rounds })
        assertEquals(listOf("leclerc" to setOf(1), "hulk" to setOf(2)), season.get("bearman").teammates.map { it.id to it.rounds })
        assertEquals(emptyList<Any>(), season.get("alone").teammates)
    }

    @Test fun `a duel only counts the races both ended and the last part both ran`() {
        val season = drivers(
            mapOf(
                1 to listOf(result("a", "red", "1"), result("b", "red", "2")), 2 to listOf(result("a", "red", "5"), result("b", "red", "4")),
                3 to listOf(result("a", "red", "1"), result("b", "red", "R")), 4 to listOf(result("a", "red", "7"), result("b", "red", "9")),
            ),
            qualifying = mapOf(
                1 to listOf(qualified("a", 1, "1:42.000", "1:40.000", "1:39.000"), qualified("b", 11, "1:41.000", "1:41.000")),
                2 to listOf(qualified("a", 2, "1:40.000"), qualified("b", 1, "1:42.000")), // the place is another one, as with a deleted lap
                3 to listOf(qualified("a", 1, "1:40.000"), qualified("b", 2)),
            ),
        )
        val (a, b) = season.drivers
        val duel = getDuel(a, b)
        assertEquals(2 to 1, duel.races)
        assertEquals(2 to 1, duel.qualifyings)
        assertEquals(1.5, duel.pace!!, 1e-9) // between 1% and 2%
        assertEquals(-duel.pace!!, getDuel(b, a).pace!!, 0.05)
        assertEquals(1 to 0, getDuel(a, b, setOf(4)).races)
        assertEquals(0 to 0, getDuel(a, b, setOf(3)).races)
        assertNull(getDuel(a, b, setOf(4)).pace)
    }

    @Test fun `each driver is measured against the fastest in the last part`() {
        val season = drivers(
            mapOf(1 to listOf(result("a", "red", "1"), result("b", "red", "2"))),
            qualifying = mapOf(1 to listOf(qualified("a", 1, "1:42.000", "1:40.000"), qualified("b", 2, "1:41.000", "1:41.000"))),
        )
        assertEquals(listOf(0.0, 1.0), season.drivers.map { Math.round(it.qualifyingGaps.getValue(1) * 1e6) / 1e6 })
        assertEquals(true, season.hasQualifying)
    }

    @Test fun `the retirements of others do not give places until the finish`() {
        val season = drivers(mapOf(
            1 to listOf(result("a", "red", "1", grid = "4"), result("b", "red", "2", grid = "1"), result("c", "blue", "R", grid = "2"), result("d", "blue", "R", grid = "3")),
            2 to listOf(result("a", "red", "2", grid = "1"), result("b", "red", "1", grid = "2"), result("c", "blue", "3", grid = "0"), result("d", "blue", "R", grid = "3")),
        ))
        assertEquals(0.0, season.get("a").gridToFinish!!, 0.0) // one place up and one down, and not three up
        assertEquals(0.0, season.get("b").gridToFinish!!, 0.0)
        assertNull(season.get("c").gridToFinish)
    }
}
