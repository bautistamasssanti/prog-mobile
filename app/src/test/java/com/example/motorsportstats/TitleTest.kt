package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.FastestLap
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Time
import com.example.motorsportstats.functions.SeasonTitle
import com.example.motorsportstats.functions.TitleData
import com.example.motorsportstats.functions.getChampions
import com.example.motorsportstats.functions.getDriverSeasons
import com.example.motorsportstats.functions.getTeamSeasons
import com.example.motorsportstats.functions.getTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleTest {
    private fun result(driver: String, team: String, position: String, points: String = "0", isFastest: Boolean = false) = Result(
        number = driver, position = "1", positionText = position, points = points, Driver = Driver(driverId = driver, familyName = driver),
        Constructor = Constructor(constructorId = team, name = team), grid = "9", laps = "", status = "", Time = null,
        FastestLap = if (isFastest) FastestLap("1", "9", Time("", "")) else null,
    )

    private fun data(
        year: Int, results: Map<Int, List<Result>>, races: Int = results.size, sprints: Map<Int, List<Result>> = emptyMap(), withoutTeams: Int? = null,
    ) = TitleData(
        year, (1..races).toList(), results, sprints, withoutTeams,
        getDriverSeasons(results, sprints, emptyMap(), emptyList()).drivers, getTeamSeasons(results, sprints, emptyMap(), emptyList()).teams,
    )

    private val SeasonTitle.points get() = standings.associate { it.name to it.points }

    // "often" is always second, and "fast" wins four races and retires in the others. In 1961 five of eight counted
    private val often = data(1961, (1..8).associateWith { round ->
        listOf(result("often", "red", "2", "6"), if (round > 4) result("fast", "blue", "R") else result("fast", "blue", "1", "9"))
    })

    @Test fun `the dropped results can change the champion`() {
        val dropped = getTitle(often, isTeams = false, systemYear = null, everyRace = false)
        assertEquals("fast", dropped.leaders.last().leader)
        assertEquals(6.0, dropped.leaders.last().lead, 0.0) // 36 and 30
        val every = getTitle(often, isTeams = false, systemYear = null, everyRace = true)
        assertEquals(mapOf("often" to 48.0, "fast" to 36.0), every.points)
        assertEquals(List(6) { "fast" } + listOf("often", "often"), every.leaders.map { it.leader }) // level after the sixth, with more wins
    }

    private val cars = listOf(result("a", "blue", "1", "9"), result("b", "red", "2", "6"), result("c", "red", "3", "4"), result("d", "red", "R"))

    @Test fun `each system says how many cars of a team count, in both directions`() {
        val old = data(1970, mapOf(1 to cars), races = 13)
        assertEquals(mapOf("blue" to 9.0, "red" to 6.0), getTitle(old, true, null, false).leaders.last().let { mapOf(it.leader to 9.0, it.second!! to 9.0 - it.lead) })
        assertEquals(mapOf("red" to 33.0, "blue" to 25.0), getTitle(old, true, 2015, false).points)
        val new = data(2015, mapOf(1 to cars))
        assertEquals(mapOf("blue" to 9.0, "red" to 6.0), getTitle(new, true, 1970, false).points)
    }

    @Test fun `places gained against the official table`() {
        val title = getTitle(data(1970, mapOf(1 to cars), races = 13), true, 2015, false)
        assertEquals(listOf("red" to 1, "blue" to -1), title.standings.map { it.name to it.change })
    }

    @Test fun `indianapolis did not count for teams`() {
        val data = data(1960, mapOf(1 to cars, 2 to listOf(result("b", "red", "1", "8"))), withoutTeams = 1)
        assertEquals(mapOf("red" to 25.0, "blue" to 0.0), getTitle(data, true, 2015, false).points)
        assertEquals(2, getTitle(data, false, 2015, false).leaders.size)
        assertEquals(listOf(2), getTitle(data, true, 2015, false).leaders.map { it.round })
    }

    @Test fun `the last race counted double in 2014`() {
        val data = data(2005, mapOf(1 to cars, 2 to cars))
        assertEquals(75.0, getTitle(data, false, 2014, false).points.getValue("a"), 0.0)
        assertEquals(25.0, getTitle(data(2005, mapOf(1 to cars), races = 2), false, 2014, false).points.getValue("a"), 0.0) // it is not the last one yet
    }

    @Test fun `the fastest lap needs the top ten in 2019, and in the fifties it does not`() {
        val data = data(2005, mapOf(1 to listOf(result("a", "red", "1", "10"), result("b", "blue", "11", isFastest = true))))
        assertEquals(mapOf("a" to 25.0, "b" to 0.0), getTitle(data, false, 2019, false).points)
        assertEquals(mapOf("a" to 8.0, "b" to 1.0), getTitle(data, false, 1950, true).points)
        assertEquals(mapOf("red" to 8.0, "blue" to 0.0), getTitle(data, true, 1958, true).points) // it was for the driver
    }

    @Test fun `a race with half of the points has half in every system`() {
        val data = data(1984, mapOf(1 to listOf(result("prost", "red", "1", "4.5"), result("senna", "blue", "2", "3"))))
        assertEquals(mapOf("prost" to 12.5, "senna" to 9.0), getTitle(data, false, 2010, false).points)
    }

    @Test fun `the sprints and the real points are only in its own table`() {
        val data = data(2024, mapOf(1 to listOf(result("a", "red", "1", "26"), result("b", "blue", "2", "18"))), sprints = mapOf(1 to listOf(result("b", "blue", "1", "8"))))
        assertEquals(mapOf("a" to 26.0, "b" to 26.0), getTitle(data, false, null, true).points)
        assertEquals(mapOf("a" to 25.0, "b" to 18.0), getTitle(data, false, 2010, false).points)
    }

    @Test fun `with the same points the better places decide`() {
        fun race(vararg places: Pair<String, String>) = places.map { (driver, place) -> result(driver, driver, place, mapOf("1" to "9", "2" to "6", "3" to "4", "5" to "2")[place] ?: "0") }
        val data = data(1985, mapOf(1 to race("x" to "2", "y" to "3"), 2 to race("x" to "R", "y" to "5")), races = 16)
        val end = getTitle(data, false, null, false).leaders.last()
        assertEquals(listOf("x", "y", 0.0), listOf(end.leader, end.second, end.lead)) // 6 and 4 + 2
    }

    @Test fun `a driver alone has nobody behind`() {
        val leader = getTitle(data(1985, mapOf(1 to listOf(result("a", "red", "1", "9")))), false, null, false).leaders.single()
        assertNull(leader.second)
        assertEquals(9.0, leader.lead, 0.0)
    }

    @Test fun `who wins with each system`() {
        val dropped = getChampions(often, isTeams = false, everyRace = false)
        assertEquals(setOf("fast", "often"), dropped.map { it.first }.toSet())
        assertEquals(28, dropped.sumOf { it.second })
        assertEquals(8, getChampions(often, isTeams = false, everyRace = true).sumOf { it.second })
    }
}
