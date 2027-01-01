package com.example.motorsportstats

import com.example.motorsportstats.data.f1.season.countedRaces
import com.example.motorsportstats.data.f1.season.pointsSystemOf
import com.example.motorsportstats.data.f1.season.pointsSystems
import com.example.motorsportstats.seasonAnalysis.rangesText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PointsSystemTest {
    @Test fun `the years with the same rule are one system`() {
        fun amount(isTeams: Boolean, everyRace: Boolean) = pointsSystems(isTeams, everyRace, 2026).size
        assertEquals(listOf(28, 8, 19, 9), listOf(amount(false, false), amount(false, true), amount(true, false), amount(true, true)))
        val drivers = pointsSystems(isTeams = false, everyRace = false, lastYear = 2026).map { it.years }
        assertEquals(listOf(2010, 2011, 2012, 2013, 2015, 2016, 2017, 2018, 2025, 2026), drivers.first()) // the newest goes first
        assertTrue(listOf(1982) + (1984..1990) in drivers)
        assertEquals((1950..2026).toSet(), drivers.flatten().toSet())
        assertEquals(1958, pointsSystems(isTeams = true, everyRace = false, lastYear = 2026).minOf { it.years.first() })
    }

    @Test fun `the years are written as ranges`() {
        assertEquals("1982, 1984–1990", rangesText(listOf(1982) + (1984..1990), "–", 2026, "Since"))
        assertEquals("2010–2013, Since 2025", rangesText((2010..2013) + listOf(2025, 2026), "–", 2026, "Since"))
        assertEquals("4, 6 to 16", rangesText(listOf(4) + (6..16), " to "))
    }

    @Test fun `teams have their own rules`() {
        assertEquals(9 to 8, pointsSystemOf(1961, false).scale.first() to pointsSystemOf(1961, true).scale.first())
        assertTrue(pointsSystemOf(1978, true).onlyBestCar)
        assertFalse(pointsSystemOf(1979, true).onlyBestCar)
        assertFalse(pointsSystemOf(1978, false).onlyBestCar)
        assertEquals(listOf(10, 8, 9), listOf(1958, 1959, 1960).map { pointsSystemOf(it, true).counted.single().of }) // without Indianapolis
        assertTrue(pointsSystemOf(1985, true).counted.isEmpty())
    }

    @Test fun `in its year the rule is exact, and in another one in proportion`() {
        val eleven = pointsSystemOf(1988, false)
        assertEquals(listOf((1..16).toList() to 11), eleven.countedRaces((1..16).toList(), isOwnYear = true))
        assertEquals(listOf((1..24).toList() to 17), eleven.countedRaces((1..24).toList(), isOwnYear = false))
        val twoParts = pointsSystemOf(1979, false) // 4 of 7 and 4 of 8
        assertEquals(listOf((1..7).toList() to 4, (8..15).toList() to 4), twoParts.countedRaces((1..15).toList(), isOwnYear = true))
        assertEquals(listOf((1..11).toList() to 6, (12..24).toList() to 7), twoParts.countedRaces((1..24).toList(), isOwnYear = false))
        assertEquals(listOf((1..24).toList() to 24), pointsSystemOf(2024, false).countedRaces((1..24).toList(), isOwnYear = false))
    }
}
