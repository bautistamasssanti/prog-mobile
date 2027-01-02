package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.circuit.CircuitRace
import com.example.motorsportstats.data.f1.circuit.CircuitWin
import com.example.motorsportstats.data.f1.circuit.Lap

private const val LAST_BAR = 11
private const val FEWEST_POLES = 3
private const val NEIGHBOURS = 2
private const val SLOW = 1.1

data class LapRecord(val season: Int, val lap: Lap, val km: Double) {
    val speed get() = km / (lap.millis / 3_600_000.0) // km/h, and 0 if the length is not known
}

data class Winner(val name: String, val seasons: List<Int>)

data class Streak(val name: String, val wins: Int, val first: Int, val last: Int)

/** Where the winners started. In [places] the last one is for all the ones from there back. */
data class WinnerGrids(val races: Int, val fromPole: Int, val fromFirstThree: Int, val furthest: Int, val furthestWin: CircuitWin, val places: List<Int>)

data class CircuitStats(
    val raceRecords: List<LapRecord>, // the one with the least time and, if it is another, the fastest one in average
    val qualifyingRecords: List<LapRecord>,
    val poles: List<LapRecord>, // empty if they are too few for a chart
    val titles: List<Int>,
    val wins: List<CircuitWin>, // newest first. The rest is empty without them
    val grids: WinnerGrids?,
    val drivers: List<Winner>,
    val teams: List<Winner>,
    val closest: CircuitWin?,
    val streak: Streak?,
    val homeWins: Int,
)

/** All that is told about some races of a circuit, from the oldest to the newest. */
fun getCircuitStats(races: List<CircuitRace>, wins: List<CircuitWin>, country: String): CircuitStats {
    val poles = races.mapNotNull { race -> race.pole?.let { LapRecord(race.season, it, race.km) } }
    return CircuitStats(
        raceRecords = getRecords(races.mapNotNull { race -> race.fastest?.let { LapRecord(race.season, it, race.km) } }),
        qualifyingRecords = getRecords(races.mapNotNull { race -> (race.best ?: race.pole)?.let { LapRecord(race.season, it, race.km) } }),
        poles = if (poles.size < FEWEST_POLES) emptyList() else poles,
        titles = races.filter { it.isDecider }.map { it.season },
        wins = wins.reversed(),
        grids = getGrids(wins),
        drivers = getWinners(wins) { win -> win.winners.map { it.Driver.run { driverId to "$givenName $familyName" } } },
        teams = getWinners(wins) { win -> win.winners.map { it.Constructor.run { constructorId to name } }.distinct() },
        closest = wins.filter { it.gapMillis != null }.minByOrNull { it.gapMillis!! },
        streak = getStreak(wins),
        homeWins = wins.sumOf { win -> win.winners.count { homes[it.Driver.nationality] == country } },
    )
}

private fun getRecords(laps: List<LapRecord>) =
    listOfNotNull(laps.minByOrNull { it.lap.millis }, laps.filter { it.km > 0 }.maxByOrNull { it.speed }).distinct()

private fun getGrids(wins: List<CircuitWin>): WinnerGrids? {
    if (wins.size < 2) return null
    // Of two who shared the car, it was the one who started further back who lent it
    val grids = wins.map { win -> win.winners.maxOf { it.grid.toInt() } }
    val furthest = grids.max()
    return WinnerGrids(
        races = wins.size,
        fromPole = grids.count { it == 1 },
        fromFirstThree = grids.count { it in 1..3 },
        furthest = furthest,
        furthestWin = wins[grids.lastIndexOf(furthest)],
        places = (1..LAST_BAR).map { place -> grids.count { it == place || place == LAST_BAR && it > place } },
    )
}

/** By number of wins, and the ones with the same by the newest one. */
private fun getWinners(wins: List<CircuitWin>, names: (CircuitWin) -> List<Pair<String, String>>): List<Winner> =
    wins.flatMap { win -> names(win).map { it to win.season } }
        .groupBy({ it.first.first }, { it.first.second to it.second })
        .values.map { own -> Winner(own.last().first, own.map { it.second }) }
        .sortedWith(compareByDescending<Winner> { it.seasons.size }.thenByDescending { it.seasons.last() })

/** The newest of the longest ones, or null if nobody won two in a row. */
private fun getStreak(wins: List<CircuitWin>): Streak? {
    var current = emptyMap<String, Streak>()
    var longest: Streak? = null
    for (win in wins) {
        current = win.winners.associate { result ->
            val before = current[result.Driver.driverId]
            result.Driver.driverId to Streak(result.Driver.run { "$givenName $familyName" }, (before?.wins ?: 0) + 1, before?.first ?: win.season, win.season)
        }
        longest = (listOfNotNull(longest) + current.values).sortedBy { it.wins }.last()
    }
    return longest?.takeIf { it.wins > 1 }
}

/** What is shown of one [layout], or of all of them if it is null. */
class CircuitVersion(
    val layout: TrackLayout?,
    val stats: CircuitStats,
    val records: List<Pair<TrackLayout, LapRecord>> = emptyList(), // the race record of each layout, newest first
    val firstPoles: Set<Int> = emptySet(), // the places in the chart where another layout begins
)

/** All the layouts together, and then each one from the newest to the oldest. Only one if the circuit never changed. */
fun getCircuitVersions(layouts: List<TrackLayout>, races: List<CircuitRace>, wins: List<CircuitWin>, country: String): List<CircuitVersion> {
    fun layoutOf(season: Int, round: Int) = layouts.usedIn(season, round) ?: layouts.newest()
    val all = getCircuitStats(races, wins, country)
    if (layouts.size < 2) return listOf(CircuitVersion(layouts.firstOrNull(), all))
    val each = layouts.sortedByDescending { it.years.last().last() }.map { layout ->
        CircuitVersion(layout, getCircuitStats(races.filter { layoutOf(it.season, it.round) == layout }, wins.filter { layoutOf(it.season, it.round) == layout }, country))
    }
    val ofPoles = races.filter { it.pole != null }.map { layoutOf(it.season, it.round) }
    val total = CircuitVersion(
        layout = null,
        stats = all,
        records = each.mapNotNull { version -> version.stats.raceRecords.firstOrNull()?.let { version.layout!! to it } },
        firstPoles = ofPoles.indices.filter { it > 0 && ofPoles[it] != ofPoles[it - 1] }.toSet(),
    )
    return listOf(total) + each
}

/** The ones that are much slower than the races around them, so the rest of the chart can be seen. */
fun List<LapRecord>.outOfScale(): Set<Int> = indices.filter { index ->
    val around = subList((index - NEIGHBOURS).coerceAtLeast(0), (index + NEIGHBOURS + 1).coerceAtMost(size))
    this[index].lap.millis > SLOW * median(around.map { it.lap.millis.toDouble() })
}.toSet()

// Only the countries that had a race and a winner
private val homes = mapOf(
    "American" to "USA", "Argentine" to "Argentina", "Australian" to "Australia", "Austrian" to "Austria", "Belgian" to "Belgium", "Brazilian" to "Brazil",
    "British" to "UK", "Canadian" to "Canada", "Dutch" to "Netherlands", "French" to "France", "German" to "Germany", "Italian" to "Italy", "Mexican" to "Mexico",
    "Monegasque" to "Monaco", "South African" to "South Africa", "Spanish" to "Spain", "Swedish" to "Sweden", "Swiss" to "Switzerland",
)
