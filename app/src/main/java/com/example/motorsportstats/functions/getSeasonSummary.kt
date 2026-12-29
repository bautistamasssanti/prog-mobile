package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import java.math.BigDecimal
import java.time.LocalDate

data class SeasonSummary(
    val rounds: Int,
    val completedRounds: Int,
    val sprints: Int,
    val driver: Driver?, // champion, or leader while the season is in progress
    val pointsAhead: String?, // null if there is nobody behind or they are tied
    val constructor: Constructor?,
    val topWinners: List<Driver>, // more than one if they are tied
    val mostWins: Int,
    val winners: Int,
) {
    val isFinished = completedRounds == rounds
}

fun getSeasonSummary(
    raceWeekends: List<RaceWeekend>,
    driverStandings: List<DriverStanding>,
    constructorStandings: List<ConstructorStanding>,
    today: LocalDate,
): SeasonSummary {
    val completed = raceWeekends.count { it.date < today.toString() }
    // Before the first race the standings can already be there, all with 0 points
    val drivers = if (completed == 0) emptyList() else driverStandings
    val constructors = if (completed == 0) emptyList() else constructorStandings
    val wins = drivers.associate { it.Driver to (it.wins.toIntOrNull() ?: 0) }.filterValues { it > 0 }
    val mostWins = wins.values.maxOrNull() ?: 0
    return SeasonSummary(
        rounds = raceWeekends.size,
        completedRounds = completed,
        sprints = raceWeekends.count { it.Sprint != null },
        driver = drivers.firstOrNull()?.Driver,
        pointsAhead = drivers.take(2).mapNotNull { it.points.toBigDecimalOrNull() }
            .takeIf { it.size == 2 }
            ?.let { (first, second) -> first - second }
            ?.takeIf { it > BigDecimal.ZERO }
            ?.stripTrailingZeros()?.toPlainString(),
        constructor = constructors.firstOrNull()?.Constructor,
        topWinners = wins.filterValues { it == mostWins }.keys.toList(),
        mostWins = mostWins,
        winners = wins.size,
    )
}
