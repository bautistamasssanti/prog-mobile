package com.example.motorsportstats.data.f1.circuit

import com.example.motorsportstats.data.f1.race.Result

data class CircuitHistory(val name: String, val url: String, val country: String, val races: List<CircuitRace>)

data class Lap(val millis: Long, val driver: String, val team: String)

/** The laps of a race. */
data class CircuitRace(
    val season: Int,
    val round: Int,
    val km: Double,
    val pole: Lap?,
    val best: Lap? = null, // the best one of all the qualifying, if it was not the pole
    val fastest: Lap? = null,
    val isDecider: Boolean = false, // of the drivers' championship
    val isTeamDecider: Boolean = false,
)

/** Who won a race. Three times in the fifties two drivers shared the car. */
data class CircuitWin(val season: Int, val round: Int, val winners: List<Result>, val gapMillis: Long?)

/** What the API knows. The [circuit] is only for the ones that are not in the file. */
data class LoadedCircuit(val circuit: Circuit?, val newer: List<CircuitRace>, val wins: List<CircuitWin>, val isComplete: Boolean)

/** The rounds of a season where each championship was decided, or null if it is not known yet. */
data class TitleRounds(val drivers: Int? = null, val teams: Int? = null)
