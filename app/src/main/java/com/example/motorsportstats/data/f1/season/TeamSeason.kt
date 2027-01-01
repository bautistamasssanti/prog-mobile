package com.example.motorsportstats.data.f1.season

import kotlin.math.abs

/** All the teams of a year, in the order of the official table. */
class SeasonTeams(
    val rounds: List<Int>, // only the ones already raced
    val teams: List<TeamSeason>,
    val hasQualifying: Boolean, // false when most of the races lack the times
)

/** What a team and a driver have in common. */
interface SeasonEntry {
    val id: String
    val name: String
    val points: Map<Int, Double> // the total after each round, with the sprints
    val officialPoints: Double? // null if it is not in the table
    val qualifyingGaps: Map<Int, Double> // % slower than the best one, in the last part it reached
    val pointsByHalf: Pair<Double, Double>? // null with too few races
    val gapByHalf: Pair<Double?, Double?>?

    val totalPoints get() = points.values.lastOrNull() ?: 0.0

    /** The table has penalties and, in old years, only the best car or the best races. */
    val differentOfficialPoints get() = officialPoints?.takeIf { abs(it - totalPoints) > 0.01 }
}

data class TeamSeason(
    override val id: String,
    override val name: String,
    override val points: Map<Int, Double>,
    override val officialPoints: Double?,
    override val qualifyingGaps: Map<Int, Double>,
    val drivers: List<DriverPoints>, // the one who scored the most goes first
    override val pointsByHalf: Pair<Double, Double>?,
    override val gapByHalf: Pair<Double?, Double?>?,
    val racesWithTwoInPoints: Int, // or more: there were teams with five cars
    val racesWithOneInPoints: Int,
    val racesWithoutPoints: Int,
    val retirements: Int,
    val starts: Int,
    val wins: Int,
    val podiums: Int,
    val oneTwos: Int,
    val firstPlaceStarts: Int, // not always the pole, because of the penalties
) : SeasonEntry

data class DriverPoints(val name: String, val points: Double)
