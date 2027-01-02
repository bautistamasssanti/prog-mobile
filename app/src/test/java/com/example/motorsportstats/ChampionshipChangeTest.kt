package com.example.motorsportstats

import com.example.motorsportstats.functions.ChampionshipChange
import com.example.motorsportstats.functions.PlaceChange
import com.example.motorsportstats.functions.Ranked
import com.example.motorsportstats.functions.getChampionshipChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChampionshipChangeTest {
    private fun table(vararg all: Pair<String, Int>) = all.mapIndexed { index, (name, points) -> Ranked(name, name, index + 1, points.toDouble()) }

    private fun change(
        before: List<Ranked>, after: List<Ranked>, year: Int = 2024, isTeams: Boolean = false, races: Int = 10, sprints: Int = 0, hadSprint: Boolean = false,
        toTitle: Int? = null,
    ) = getChampionshipChange(before, after, year, isTeams, races, sprints, hadSprint, toTitle)!!

    private val ChampionshipChange.flags get() = Triple(isDecided, hasNewLeader, isSwing)

    @Test fun `antonelli is champion in mexico 2026`() {
        // 123 points ahead with 125 left, and then 119 with 100
        val change = change(table("Antonelli" to 365, "Russell" to 242), table("Antonelli" to 380, "Verstappen" to 261), 2026, races = 4)
        assertEquals(Triple(true, false, false), change.flags)
        assertEquals(119.0, change.lead, 0.0)
        assertNull(change.leadBefore)
    }

    @Test fun `mclaren take the lead in azerbaijan 2024`() {
        val change = change(table("Red Bull" to 446, "McLaren" to 438), table("McLaren" to 476, "Red Bull" to 456), isTeams = true, races = 7, sprints = 3)
        assertEquals(Triple(false, true, false), change.flags)
        assertEquals(listOf(PlaceChange("McLaren", 2, 1), PlaceChange("Red Bull", 1, 2)), change.moves)
    }

    @Test fun `a swing is as much as a second place`() {
        fun lead(points: Int, year: Int) = change(table("a" to 100, "b" to 50), table("a" to 50 + points, "b" to 50), year).isSwing
        assertEquals(listOf(true, false, true), listOf(lead(68, 2026), lead(67, 2026), lead(32, 2026)))
        assertEquals(listOf(true, false), listOf(lead(58, 2007), lead(57, 2007)))
        assertEquals(50.0, change(table("a" to 100, "b" to 50), table("a" to 125, "b" to 50)).leadBefore!!, 0.0)
    }

    @Test fun `once decided there are no more swings nor champions`() {
        val change = change(table("a" to 300, "b" to 100), table("a" to 300, "b" to 125), races = 1)
        assertEquals(Triple(false, false, false), change.flags)
    }

    @Test fun `a sprint leaves more points to win`() {
        fun isDecided(sprints: Int) = change(table("a" to 100, "b" to 80), table("a" to 127, "b" to 100), races = 1, sprints = sprints).isDecided
        assertEquals(listOf(true, false), listOf(isDecided(0), isDecided(1))) // 26 or 34 left
    }

    @Test fun `if the race that decided it is known, the points do not matter`() {
        // Japan, 1988: one race left and 3 points ahead, but Prost had to drop more results
        val (before, after) = table("Prost" to 84, "Senna" to 79) to table("Senna" to 87, "Prost" to 84)
        fun decided(toTitle: Int?) = change(before, after, 1988, races = 1, toTitle = toTitle).isDecided
        assertEquals(listOf(false, true, false, false), listOf(decided(1), decided(0), decided(-1), decided(null)))
        assertEquals(false, change(table("a" to 100, "b" to 50), table("a" to 100, "b" to 59), 1988, races = 0, toTitle = -1).isSwing)
    }

    @Test fun `the first race has nothing before`() {
        val change = change(emptyList(), table("a" to 25, "b" to 18))
        assertEquals(Triple(false, false, false), change.flags)
        assertEquals(emptyList<PlaceChange>(), change.moves)
        assertNull(getChampionshipChange(emptyList(), emptyList(), 2024, false, 1, 0, false))
    }

    @Test fun `only the first ten drivers, but every team`() {
        val before = table(*Array(14) { "${'a' + it}" to 100 - it })
        val order = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 9, 11, 13, 12)
        val after = order.mapIndexed { index, old -> before[old].copy(place = index + 1) }
        assertEquals(listOf("k", "j"), change(before, after).moves.map { it.name })
        assertEquals(listOf("k", "j", "n", "m"), change(before, after, isTeams = true).moves.map { it.name })
    }
}
