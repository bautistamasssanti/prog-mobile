package com.example.motorsportstats.data.f1.season

/** All who started a race in a year, in the order of the official table. */
class SeasonDrivers(
    val rounds: List<Int>, // only the ones already raced
    val drivers: List<DriverSeason>,
    val hasQualifying: Boolean, // false when most of the races lack the times
)

/** The races are counted without the sprints, except in the points. */
data class DriverSeason(
    override val id: String,
    override val name: String, // with the initial if another one has the same
    val teams: List<String>,
    override val points: Map<Int, Double>,
    override val officialPoints: Double?,
    override val qualifyingGaps: Map<Int, Double>,
    override val pointsByHalf: Pair<Double, Double>?,
    override val gapByHalf: Pair<Double?, Double?>?,
    val wins: Int,
    val podiums: Int,
    val firstPlaceStarts: Int,
    val racesInPoints: Int,
    val starts: Int,
    val retirements: Int,
    val finishes: Map<Int, Int>, // the place by round, only of the races where the driver was classified
    val gridToFinish: Double?, // places won per race, only among who finished
    val qualifyingPlaces: Map<Int, Int>,
    val qualifyingTimes: Map<Int, List<Double?>>, // seconds in Q1, Q2 and Q3
    val teammates: List<Teammate>, // the one with more races together goes first
) : SeasonEntry {
    val outs = starts - finishes.size
}

/** In the [rounds] both raced for the same team. */
data class Teammate(val id: String, val rounds: Set<Int>)

/** What each one won. The [pace] is how much slower the second one usually was, in %, or null without times. */
data class Duel(val races: Pair<Int, Int>, val qualifyings: Pair<Int, Int>, val pace: Double?)
