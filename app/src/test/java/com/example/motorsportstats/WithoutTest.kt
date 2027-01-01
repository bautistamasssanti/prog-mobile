package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.FastestLap
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Time
import com.example.motorsportstats.functions.Out
import com.example.motorsportstats.functions.SeasonTitle
import com.example.motorsportstats.functions.TitleData
import com.example.motorsportstats.functions.getDriverSeasons
import com.example.motorsportstats.functions.getTeamSeasons
import com.example.motorsportstats.functions.getTitle
import com.example.motorsportstats.functions.lineUp
import com.example.motorsportstats.functions.without
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class WithoutTest {
    private fun car(driver: String, team: String, place: String, points: String = "0", lapRank: Int? = null) = Result(
        number = driver, position = "1", positionText = place, points = points, Driver = Driver(driverId = driver, familyName = driver),
        Constructor = Constructor(constructorId = team, name = team), grid = "9", laps = "", status = "", Time = null,
        FastestLap = lapRank?.let { FastestLap("$it", "9", Time("", "")) },
    )

    private fun data(year: Int, results: Map<Int, List<Result>>, sprints: Map<Int, List<Result>> = emptyMap()) = TitleData(
        year, results.keys.toList(), results, sprints, null,
        getDriverSeasons(results, sprints, emptyMap(), emptyList()).drivers.sortedByDescending { it.totalPoints }, getTeamSeasons(results, sprints, emptyMap(), emptyList()).teams,
    )

    private fun TitleData.title(isTeams: Boolean = false, systemYear: Int? = null) = getTitle(this, isTeams, systemYear, everyRace = false)
    private val SeasonTitle.points get() = standings.associate { it.name to it.points }

    private val max = Out(drivers = setOf("max"))
    private val race = listOf(
        car("max", "red", "1", "26", lapRank = 1), car("lewis", "silver", "2", "18", lapRank = 3),
        car("checo", "red", "3", "15", lapRank = 2), car("lando", "orange", "R"),
    )

    @Test fun `the ones behind take the places, the points and the fastest lap`() {
        val without = data(2023, mapOf(1 to race)).without(max)
        assertEquals(mapOf("lewis" to 25.0, "checo" to 19.0, "lando" to 0.0), without.title().points)
        assertEquals(mapOf("silver" to 25.0, "red" to 19.0, "orange" to 0.0), without.title(isTeams = true).points)
        assertEquals(mapOf("lewis" to 9.0, "checo" to 6.0, "lando" to 0.0), without.title(systemYear = 1970).points)
    }

    @Test fun `nobody out is the real season`() {
        val data = data(2023, mapOf(1 to race))
        assertSame(data, data.without(Out()))
    }

    @Test fun `the ones ahead keep their real points`() {
        // A point that the rules do not explain
        val data = data(2023, mapOf(1 to listOf(car("lewis", "silver", "1", "27"), car("max", "red", "2", "18"), car("checo", "red", "3", "15"))))
        assertEquals(mapOf("lewis" to 27.0, "checo" to 18.0), data.without(max).title().points)
    }

    @Test fun `each year has its points for the sprints`() {
        val sprint = mapOf(1 to listOf(car("max", "red", "1", "8"), car("lewis", "silver", "2", "7")))
        fun points(year: Int) = data(year, mapOf(1 to race), sprint).without(max).title().points.getValue("lewis")
        assertEquals(listOf(25.0 + 3, 25.0 + 8), listOf(points(2021), points(2023)))
    }

    @Test fun `half of the points are still half`() {
        val data = data(2021, mapOf(1 to listOf(car("max", "red", "1", "12.5"), car("lewis", "silver", "2", "9"), car("checo", "red", "3", "7.5"))))
        assertEquals(mapOf("lewis" to 12.5, "checo" to 9.0), data.without(max).title().points)
    }

    @Test fun `a shared car keeps its place while one of its drivers stays`() {
        val cars = listOf(car("fangio", "a", "1", "4"), car("moss", "a", "1", "4"), car("hawthorn", "b", "2", "6"), car("collins", "b", "2", "6"), car("max", "c", "3", "4"))
        fun points(out: String) = data(1957, mapOf(1 to cars)).without(Out(drivers = setOf(out))).title().points
        assertEquals(6.0, points("moss").getValue("hawthorn"), 0.0)
        val both = data(1957, mapOf(1 to cars)).without(Out(teams = setOf("a"))).title().points
        assertEquals(mapOf("hawthorn" to 4.0, "collins" to 4.0, "max" to 6.0), both)
    }

    @Test fun `without a team its drivers keep the other races`() {
        val data = data(2024, mapOf(
            1 to listOf(car("ollie", "red", "1", "25"), car("nico", "haas", "2", "18")),
            2 to listOf(car("nico", "haas", "1", "25"), car("ollie", "haas", "2", "18")),
            3 to listOf(car("ollie", "haas", "1", "25"), car("carlos", "red", "2", "18")),
        ))
        assertEquals(mapOf("ollie" to 43.0, "nico" to 50.0), data.without(Out(teams = setOf("red"))).title().points)
        assertEquals(mapOf("haas" to listOf("nico", "ollie"), "red" to listOf("carlos")), data.lineUp().associate { (team, all) -> team.name to all.map { it.name }.sorted() })
    }

    @Test fun `places gained are against the real order without them`() {
        // Checo is ahead with the real points, and behind when Max leaves his places to Lewis
        val data = data(2023, mapOf(
            1 to listOf(car("max", "red", "1", "25"), car("lewis", "silver", "2", "18"), car("checo", "red", "3", "15")),
            2 to listOf(car("max", "red", "1", "25"), car("lewis", "silver", "2", "18"), car("checo", "red", "3", "15")),
            3 to listOf(car("checo", "red", "1", "25"), car("lewis", "silver", "3", "15")),
            4 to listOf(car("lando", "orange", "1", "25"), car("checo", "red", "9", "2")),
        ))
        assertEquals(listOf("checo" to 57.0, "lewis" to 51.0), data.title().standings.take(2).map { it.name to it.points })
        val without = data.without(max).title()
        assertEquals(listOf("lewis" to 1, "checo" to -1, "lando" to 0), without.standings.map { it.name to it.change })
        assertEquals(listOf("lewis" to 0, "checo" to 0), without.tables.getValue(2).take(2).map { it.name to it.change })
    }

    @Test fun `without anybody there is no table`() {
        val title = data(2023, mapOf(1 to race)).without(Out(teams = setOf("red", "silver", "orange"))).title()
        assertEquals(listOf(0, 0, 0), listOf(title.standings.size, title.leaders.size, title.tables.size))
    }

    @Test fun `the table of each day`() {
        val title = data(2023, mapOf(1 to race, 2 to listOf(car("checo", "red", "1", "25")))).title(systemYear = 1970)
        assertEquals(listOf("max" to 9.0, "lewis" to 6.0, "checo" to 4.0), title.tables.getValue(1).take(3).map { it.name to it.points })
        assertEquals(listOf("checo" to 13.0, "max" to 9.0, "lewis" to 6.0), title.tables.getValue(2).take(3).map { it.name to it.points })
    }
}
