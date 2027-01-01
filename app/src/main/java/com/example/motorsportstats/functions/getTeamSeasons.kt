package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.season.DriverPoints
import com.example.motorsportstats.data.f1.season.SeasonTeams
import com.example.motorsportstats.data.f1.season.TeamSeason
import com.example.motorsportstats.data.f1.standings.ConstructorStanding

private const val MIN_ROUNDS_FOR_HALVES = 6
internal val notStarted = setOf("W", "F") // withdrew and did not qualify

/** Everything comes by round. The [standings] give the order and the official points. */
fun getTeamSeasons(
    results: Map<Int, List<Result>>,
    sprints: Map<Int, List<Result>>,
    qualifying: Map<Int, List<QualifyingResult>>,
    standings: List<ConstructorStanding>,
): SeasonTeams {
    val rounds = (results.keys + sprints.keys).sorted()
    val gaps = qualifying.mapValues { race -> getQualifyingGaps(race.value) { it.Constructor.constructorId } }.filterValues { it.isNotEmpty() }
    val names = results.toSortedMap().values.flatten().associate { it.Constructor.constructorId to it.Constructor.name }
    val order = standings.map { it.Constructor.constructorId }.filter { it in names }
    return SeasonTeams(
        rounds = rounds,
        teams = (order + (names.keys - order.toSet())).map { id ->
            val official = standings.find { it.Constructor.constructorId == id }?.points?.toDoubleOrNull()
            getTeamSeason(id, names.getValue(id), rounds, results.of(id), sprints.of(id), gaps.mapNotNull { (round, teams) -> teams[id]?.let { round to it } }.toMap(), official)
        },
        hasQualifying = gaps.isNotEmpty() && gaps.size * 2 >= results.size,
    )
}

private fun Map<Int, List<Result>>.of(team: String) = mapValues { race -> race.value.filter { it.Constructor.constructorId == team } }
internal fun List<Result>.total() = sumOf { it.points.toDoubleOrNull() ?: 0.0 }

private fun getTeamSeason(
    id: String,
    name: String,
    rounds: List<Int>,
    results: Map<Int, List<Result>>,
    sprints: Map<Int, List<Result>>,
    gaps: Map<Int, Double>,
    official: Double?,
): TeamSeason {
    val scored = rounds.associateWith { results[it].orEmpty().total() + sprints[it].orEmpty().total() }
    val halves = getHalves(rounds)

    // By car, because in the sixties two drivers could share one
    val started = results.values.map { race -> race.filter { it.positionText !in notStarted }.groupBy { it.number }.values }.filter { it.isNotEmpty() }
    val inPoints = started.map { cars -> cars.count { it.total() > 0 } }
    val places = results.values.map { race -> race.map { it.positionText } }

    return TeamSeason(
        id = id,
        name = name,
        points = rounds.zip(scored.values.runningReduce(Double::plus)).toMap(),
        officialPoints = official,
        qualifyingGaps = gaps,
        drivers = (results.values + sprints.values).flatten().groupBy { it.Driver.driverId }.values
            .map { DriverPoints(it.first().Driver.familyName, it.total()) }.sortedByDescending { it.points },
        pointsByHalf = halves?.let { (first, second) -> first.sumOf(scored::getValue) to second.sumOf(scored::getValue) },
        gapByHalf = halves?.let { (first, second) -> usual(gaps, first) to usual(gaps, second) },
        racesWithTwoInPoints = inPoints.count { it >= 2 },
        racesWithOneInPoints = inPoints.count { it == 1 },
        racesWithoutPoints = inPoints.count { it == 0 },
        retirements = started.sumOf { cars -> cars.count { car -> car.any { it.positionText == "R" } } },
        starts = started.sumOf { it.size },
        wins = places.count { "1" in it },
        podiums = places.sumOf { race -> race.count { it in setOf("1", "2", "3") } },
        oneTwos = places.count { "1" in it && "2" in it },
        firstPlaceStarts = results.values.count { race -> race.any { it.grid == "1" } },
    )
}

internal fun getHalves(rounds: List<Int>) =
    if (rounds.size < MIN_ROUNDS_FOR_HALVES) null else rounds.take(rounds.size / 2) to rounds.drop(rounds.size / 2)

internal fun usual(gaps: Map<Int, Double>, rounds: List<Int>) = rounds.mapNotNull { gaps[it] }.takeIf { it.isNotEmpty() }?.let(::median)

/** The track gets faster from Q1 to Q3, so each team or driver is compared with the best one in the same part. */
internal fun getQualifyingGaps(results: List<QualifyingResult>, by: (QualifyingResult) -> String): Map<String, Double> {
    val gaps = mutableMapOf<String, Double>()
    for (part in listOf(QualifyingResult::Q3, QualifyingResult::Q2, QualifyingResult::Q1)) {
        val best = results.groupBy(by)
            .mapNotNull { (id, cars) -> cars.mapNotNull { car -> part(car)?.let(::lapSeconds) }.minOrNull()?.let { id to it } }
        val fastest = best.minOfOrNull { it.second } ?: continue
        for ((id, time) in best) gaps.putIfAbsent(id, (time / fastest - 1) * 100)
    }
    return gaps
}
