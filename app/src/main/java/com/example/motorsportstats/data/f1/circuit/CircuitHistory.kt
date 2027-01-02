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
    val best: Lap? = null, // the best one in qualifying, if it was not the pole
    val fastest: Lap? = null,
    val isDecider: Boolean = false, // of the drivers' championship
)

/** Who won a race. Three times in the fifties two drivers shared the car. */
data class CircuitWin(val season: Int, val round: Int, val winners: List<Result>, val gapMillis: Long?)
