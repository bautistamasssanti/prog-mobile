package com.example.motorsportstats.data.f1.race

import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.functions.ChampionshipChange
import com.example.motorsportstats.functions.PlaceChange

/** Something that made the race special, without its words. */
sealed interface RaceFact {
    data class Champion(val name: String) : RaceFact
    data class LatePass(val name: String, val lap: Int, val laps: Int) : RaceFact
    data class FirstWin(val name: String) : RaceFact
    data class FirstWinSince(val name: String, val year: Int) : RaceFact
    data class Comeback(val name: String, val grid: Int) : RaceFact
    data class NewLeader(val name: String) : RaceFact
    data class TeamChampion(val team: String) : RaceFact
    data class CloseFinish(val name: String, val seconds: String) : RaceFact
    data class Swing(val leader: String, val second: String, val lead: Double, val isCloser: Boolean) : RaceFact
    data class NewTeamLeader(val team: String) : RaceFact
    data class StartToFinish(val name: String) : RaceFact
    data class OneTwo(val team: String) : RaceFact
    data class Win(val name: String, val place: String) : RaceFact
}

enum class ReportNumber { LEADERS, LAPS_LED, SECONDS_TO_SECOND, WINNER_GRID, FINISHERS }

sealed interface KeyMoment {
    val lap: Int

    /** [passed] on track, or null if it was in another way. */
    data class NewLeader(override val lap: Int, val name: String, val passed: String?) : KeyMoment
    data class Flag(override val lap: Int, val flag: RaceFlag, val until: Int) : KeyMoment
    data class Rain(override val lap: Int, val until: Int) : KeyMoment
    data class Retirement(override val lap: Int, val name: String, val place: Int) : KeyMoment
}

data class RaceReport(
    val raceName: String,
    val season: Int,
    val round: Int,
    val winner: String,
    val winnerGrid: Int?, // null from the pit lane
    val second: String?,
    val gap: String?, // null if the second one was lapped
    val headline: RaceFact,
    val others: List<RaceFact>,
    val numbers: List<Pair<ReportNumber, String>>,
    val moments: List<KeyMoment>,
    val climber: PlaceChange?,
    val loser: PlaceChange?,
    val drivers: ChampionshipChange?,
    val teams: ChampionshipChange?,
    val winnerDriver: Driver,
    val storyPage: String,
    val isComplete: Boolean = true, // false if any request failed
)
