package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import java.time.LocalDate

data class SeasonSummary(
    val rounds: Int,
    val completedRounds: Int,
    val sprints: Int,
    val driver: Driver?, // champion, or leader while the season is in progress
    val constructor: Constructor?,
    val winners: List<DriverStanding>, // the ones who won the most go first
) {
    val isFinished = completedRounds == rounds
    val mostWins = winners.firstOrNull()?.wins?.toIntOrNull() ?: 0
    val topWinners = winners.takeWhile { it.wins == winners.first().wins } // more than one if they are tied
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
    return SeasonSummary(
        rounds = raceWeekends.size,
        completedRounds = completed,
        sprints = raceWeekends.count { it.Sprint != null },
        driver = drivers.firstOrNull()?.Driver,
        constructor = constructors.firstOrNull()?.Constructor,
        winners = drivers.filter { (it.wins.toIntOrNull() ?: 0) > 0 }.sortedByDescending { it.wins.toInt() },
    )
}
