package com.example.motorsportstats.data.f1.season

import kotlin.math.roundToInt

const val FIRST_SEASON = 1950
private const val FIRST_TEAMS_SEASON = 1958

enum class FastestLapPoint { NO, ANY_PLACE, TOP_TEN }

/** The [best] results of a part of the year with [of] races. */
data class Counted(val best: Int, val of: Int)

/** How the points were given in a year. Without [counted] every race counts. */
data class PointsSystem(
    val scale: List<Int>,
    val fastestLap: FastestLapPoint,
    val onlyBestCar: Boolean, // the others of the same team do not score
    val counted: List<Counted>,
    val isLastDouble: Boolean,
)

class SystemYears(val years: List<Int>, val system: PointsSystem)

private val sixties = listOf(9, 6, 4, 3, 2, 1)

// Source: "List of Formula One points systems", Wikipedia
private val countedByYear: Map<Int, List<Counted>> = listOf(
    listOf(1950) to listOf(Counted(4, 7)),
    listOf(1951, 1952) to listOf(Counted(4, 8)),
    listOf(1953) to listOf(Counted(4, 9)),
    listOf(1954, 1959, 1962, 1966) to listOf(Counted(5, 9)),
    listOf(1955) to listOf(Counted(5, 7)),
    listOf(1956, 1957, 1961) to listOf(Counted(5, 8)),
    listOf(1958) to listOf(Counted(6, 11)),
    listOf(1960, 1963, 1964, 1965) to listOf(Counted(6, 10)),
    listOf(1967, 1969, 1971) to listOf(Counted(5, 6), Counted(4, 5)),
    listOf(1968, 1972) to listOf(Counted(5, 6), Counted(5, 6)),
    listOf(1970) to listOf(Counted(6, 7), Counted(5, 6)),
    listOf(1973, 1974) to listOf(Counted(7, 8), Counted(6, 7)),
    listOf(1975) to listOf(Counted(6, 7), Counted(6, 7)),
    listOf(1976, 1978) to listOf(Counted(7, 8), Counted(7, 8)),
    listOf(1977) to listOf(Counted(8, 9), Counted(7, 8)),
    listOf(1979) to listOf(Counted(4, 7), Counted(4, 8)),
    listOf(1980) to listOf(Counted(5, 7), Counted(5, 7)),
    listOf(1981) to listOf(Counted(10, 15)),
    listOf(1983) to listOf(Counted(11, 15)),
    listOf(1982) + (1984..1990) to listOf(Counted(11, 16)),
).flatMap { (years, counted) -> years.map { it to counted } }.toMap()

fun pointsSystemOf(year: Int, isTeams: Boolean): PointsSystem {
    val counted = countedByYear[year].orEmpty()
    return PointsSystem(
        scale = when {
            year < 1960 -> listOf(8, 6, 4, 3, 2)
            year == 1960 || year == 1961 && isTeams -> listOf(8, 6, 4, 3, 2, 1)
            year < 1991 -> sixties
            year < 2003 -> listOf(10, 6, 4, 3, 2, 1)
            year < 2010 -> listOf(10, 8, 6, 5, 4, 3, 2, 1)
            else -> listOf(25, 18, 15, 12, 10, 8, 6, 4, 2, 1)
        },
        fastestLap = when (year) {
            in FIRST_SEASON..1959 -> if (isTeams) FastestLapPoint.NO else FastestLapPoint.ANY_PLACE
            in 2019..2024 -> FastestLapPoint.TOP_TEN
            else -> FastestLapPoint.NO
        },
        onlyBestCar = isTeams && year < 1979,
        counted = when {
            !isTeams -> counted
            year >= 1979 -> emptyList()
            year <= 1960 -> counted.map { it.copy(of = it.of - 1) } // Indianapolis was not for teams
            else -> counted
        },
        isLastDouble = year == 2014,
    )
}

/** Only from 2021, when they began. */
fun sprintScale(year: Int): List<Int> = if (year == 2021) listOf(3, 2, 1) else (8 downTo 1).toList()

/** Every system until [lastYear], the newest first. With [everyRace] the ones that only dropped other results become the same. */
fun pointsSystems(isTeams: Boolean, everyRace: Boolean, lastYear: Int): List<SystemYears> =
    ((if (isTeams) FIRST_TEAMS_SEASON else FIRST_SEASON)..lastYear)
        .groupBy { year -> pointsSystemOf(year, isTeams).let { if (everyRace) it.copy(counted = emptyList()) else it } }
        .map { (system, years) -> SystemYears(years, system) }
        .sortedByDescending { it.years.last() }

/** Where to look, and how many results to take from there. Out of its own year the rule is applied in proportion. */
fun PointsSystem.countedRaces(rounds: List<Int>, isOwnYear: Boolean): List<Pair<List<Int>, Int>> {
    if (counted.isEmpty()) return listOf(rounds to rounds.size)
    val total = counted.sumOf { it.of }
    var rest = rounds
    return counted.mapIndexed { index, part ->
        val size = when {
            index == counted.lastIndex -> rest.size
            isOwnYear -> part.of
            else -> (part.of * rounds.size / total.toDouble()).roundToInt()
        }
        val races = rest.take(size)
        rest = rest.drop(size)
        races to if (isOwnYear) part.best else (part.best * races.size / part.of.toDouble()).roundToInt()
    }
}
