package com.example.motorsportstats.data.f1.race

import com.example.motorsportstats.data.f1.Driver

enum class Tyre { SOFT, MEDIUM, HARD, INTERMEDIATE, WET, UNKNOWN }

enum class RaceFlag { SAFETY_CAR, VIRTUAL_SAFETY_CAR, RED }

/** What happened in a race, lap by lap. */
data class RaceStory(
    val laps: Int,
    val drivers: List<DriverStory>, // in finishing order
    val flags: Map<RaceFlag, List<IntRange>>,
    val rain: List<IntRange>,
    val weather: RaceWeather?,
)

data class RaceWeather(
    val track: ClosedFloatingPointRange<Double>,
    val air: ClosedFloatingPointRange<Double>,
)

data class DriverStory(
    val driver: Driver,
    val laps: Int,
    val isRetired: Boolean,
    val stints: List<Stint>,
    val stops: List<TyreChange>,
)

data class Stint(val tyre: Tyre, val laps: IntRange)

data class TyreChange(
    val lap: Int,
    val from: Tyre,
    val to: Tyre,
    val stopSeconds: Double? = null,
    val pitLaneSeconds: Double? = null,
    val underRedFlag: Boolean = false, // then no time counts
)
