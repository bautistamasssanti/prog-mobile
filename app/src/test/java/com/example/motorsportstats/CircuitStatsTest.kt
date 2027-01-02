package com.example.motorsportstats

import com.example.motorsportstats.functions.getCircuitVersions
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.CircuitRace
import com.example.motorsportstats.data.f1.circuit.CircuitWin
import com.example.motorsportstats.data.f1.circuit.Lap
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.functions.LapRecord
import com.example.motorsportstats.functions.Streak
import com.example.motorsportstats.functions.Winner
import com.example.motorsportstats.functions.getCircuitStats
import com.example.motorsportstats.functions.outOfScale
import com.example.motorsportstats.functions.usedIn
import com.example.motorsportstats.storage.readHistories
import com.example.motorsportstats.storage.readTracks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CircuitStatsTest {
    private val histories = readHistories(File("src/main/assets/laps.json").readText())
    private val tracks = readTracks(File("src/main/assets/tracks.json").readText())

    private fun win(season: Int, vararg winners: String, grid: Int = 1, gap: Long? = null, team: String = "red", nationality: String = "Italian") = CircuitWin(
        season, 1,
        winners.map {
            Result("", "1", "1", "", Driver(driverId = it, givenName = "A", familyName = it, nationality = nationality), Constructor(constructorId = team, name = team), "$grid", "", "", null, null)
        },
        gap,
    )

    private fun stats(vararg wins: CircuitWin) = getCircuitStats(emptyList(), wins.toList(), "Italy")
    private fun laps(circuit: String, filter: (CircuitRace) -> Boolean = { true }) = getCircuitStats(histories.getValue(circuit).races.filter { it.season <= 2026 && filter(it) }, emptyList(), "")
    private fun LapRecord.text() = "${lap.millis} ${lap.driver} $season"

    @Test fun `the file has every race, and every layout has its records`() {
        assertEquals(1172, histories.values.sumOf { history -> history.races.count { it.season <= 2026 } })
        for ((circuit, layouts) in tracks) {
            val used = histories.getValue(circuit).races.groupBy { layouts.usedIn(it.season, it.round)!! }
            assertEquals(circuit, layouts.filter { it.turns != null }.toSet(), used.keys)
            for ((layout, races) in used) {
                assertTrue("$circuit ${layout.years}", getCircuitStats(races, emptyList(), "").run { raceRecords.isNotEmpty() && qualifyingRecords.isNotEmpty() } && layout.turns!! > 0)
            }
        }
    }

    @Test fun `in monza the same lap is the historic one in both ways`() {
        val stats = laps("monza")
        assertEquals(listOf("80901 Norris 2025"), stats.raceRecords.map { it.text() })
        assertEquals(257.8, stats.raceRecords.single().speed, 0.05)
        assertEquals(listOf("78792 Verstappen 2025"), stats.qualifyingRecords.map { it.text() })
        assertEquals(11, stats.titles.size)
        assertEquals("83800 Pescarolo 1971", laps("monza") { it.season == 1971 }.raceRecords.single().text())
    }

    @Test fun `in buenos aires the shortest layout has the least time, not the most speed`() {
        val records = laps("galvez").raceRecords
        assertEquals(listOf("71220 Fittipaldi 1973", "105287 Piquet 1981"), records.map { it.text() })
        assertEquals(204.1, records.last().speed, 0.1)
    }

    @Test fun `the best qualifying lap can be of another one`() {
        val bahrain = laps("bahrain") { it.season == 2024 }
        assertEquals("89165 Leclerc 2024", bahrain.qualifyingRecords.single().text())
        assertEquals("Verstappen", histories.getValue("bahrain").races.last { it.season == 2024 }.pole!!.driver)
    }

    @Test fun `the poles of 2005 are one lap, not two`() {
        val poles = histories.values.flatMap { it.races }.filter { it.season == 2005 }.map { it.pole!!.millis }
        assertTrue("$poles", poles.max() < 110_000)
    }

    @Test fun `the pole is the lap of the last session`() {
        val monza = histories.getValue("monza").races
        assertEquals(listOf(97_555L, 95_554L, 79_327L), listOf(2008, 2017, 2024).map { season -> monza.first { it.season == season }.pole!!.millis })
    }

    @Test fun `only the slow years stay out of scale`() {
        fun out(circuit: String, years: IntRange) = laps(circuit) { it.season in years }.poles.let { poles -> poles.outOfScale().map { poles[it].season } }
        assertEquals(listOf(2008, 2017), out("monza", 2000..2026))
        assertEquals(emptyList<Int>(), out("monza", 1976..1999))
        assertEquals(0, laps("madring").poles.size)
    }

    @Test fun `where the winners started`() {
        val grids = stats(win(2000, "a"), win(2001, "b", grid = 3), win(2002, "c", grid = 19), win(2003, "d")).grids!!
        assertEquals(listOf(4, 2, 3, 19), grids.run { listOf(races, fromPole, fromFirstThree, furthest) })
        assertEquals(2002, grids.furthestWin.season)
        assertEquals(listOf(2, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1), grids.places)
        assertNull(stats(win(2000, "a")).grids)
    }

    @Test fun `the winners, with the newest first when they are level`() {
        val stats = stats(win(2000, "a"), win(2001, "b"), win(2002, "b"), win(2003, "a"), win(2004, "c"))
        assertEquals(listOf(Winner("A a", listOf(2000, 2003)), Winner("A b", listOf(2001, 2002)), Winner("A c", listOf(2004))), stats.drivers)
        assertEquals(listOf(Winner("red", (2000..2004).toList())), stats.teams)
        assertEquals(2004, stats.wins.first().season)
    }

    @Test fun `a shared car is a win for both, and one for the team`() {
        val stats = stats(win(1956, "a", "b"), win(1957, "b"))
        assertEquals(listOf(Winner("A b", listOf(1956, 1957)), Winner("A a", listOf(1956))), stats.drivers)
        assertEquals(listOf(1956, 1957), stats.teams.single().seasons)
        assertEquals(Streak("A b", 2, 1956, 1957), stats.streak)
        assertEquals(2, stats.grids!!.races)
    }

    @Test fun `the newest streak wins a tie, and one win is not a streak`() {
        assertEquals(Streak("A b", 2, 2003, 2004), stats(win(2000, "a"), win(2001, "a"), win(2002, "c"), win(2003, "b"), win(2004, "b")).streak)
        assertNull(stats(win(2000, "a"), win(2001, "b"), win(2002, "a")).streak)
    }

    @Test fun `the closest finish and the wins at home`() {
        val stats = stats(win(2000, "a", gap = 500), win(2001, "b", gap = 10, nationality = "British"), win(2002, "c"))
        assertEquals(2001 to 2, stats.closest!!.season to stats.homeWins)
        assertNull(stats(win(2000, "a")).closest)
    }

    @Test fun `each layout with its races, and all of them together first`() {
        val monza = histories.getValue("monza")
        val versions = getCircuitVersions(tracks.getValue("monza"), monza.races, listOf(win(1971, "a"), win(2025, "b"), win(2030, "c")), "Italy")
        assertEquals(listOf(null, 2000, 1976, 1974, 1972, 1957, 1955, 1950), versions.map { it.layout?.years?.first()?.first() })
        assertEquals(listOf(3, 2, 0, 0, 0, 1, 0, 0), versions.map { it.stats.wins.size }) // the newest one for an unknown season
        assertEquals(listOf("Norris", "D. Hill", "Regazzoni", "Stewart", "Pescarolo", "P. Hill", "Farina"), versions.first().records.map { it.second.lap.driver })
        assertEquals(8, versions.first().firstPoles.size) // it went back to an old layout twice
        assertEquals(1, getCircuitVersions(tracks.getValue("madring"), histories.getValue("madring").races, emptyList(), "Spain").size)
    }
}
