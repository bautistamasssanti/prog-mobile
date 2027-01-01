package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.season.FastestLapPoint
import com.example.motorsportstats.data.f1.season.PointsSystem
import com.example.motorsportstats.data.f1.season.SeasonEntry
import com.example.motorsportstats.data.f1.season.countedRaces
import com.example.motorsportstats.data.f1.season.pointsSystemOf
import com.example.motorsportstats.data.f1.season.pointsSystems
import java.time.LocalDate

/** What the season already has. The [drivers] and [teams] come in the order of the official tables. */
class TitleData(
    val year: Int,
    val rounds: List<Int>, // of the whole calendar
    val results: Map<Int, List<Result>>,
    val sprints: Map<Int, List<Result>>,
    val roundWithoutTeams: Int?, // Indianapolis, until 1960
    val drivers: List<SeasonEntry>,
    val teams: List<SeasonEntry>,
    val real: TitleData? = null, // the whole season, when somebody was taken out of this one
) {
    fun entries(isTeams: Boolean) = if (isTeams) teams else drivers
}

/** [change] are the places won against the official table. */
data class TitleEntry(val name: String, val points: Double, val change: Int)

/** After the race of a [round]. With the same points, the [lead] is 0 and the better places decide. */
data class RoundLeader(val round: Int, val leader: String, val second: String?, val lead: Double)

/** The [tables] are after each race, compared with the real one of that day. */
class SeasonTitle(val standings: List<TitleEntry>, val leaders: List<RoundLeader>, val tables: Map<Int, List<TitleEntry>>)

/** The championship with the system of another year, or as it was without a [systemYear]. */
fun getTitle(data: TitleData, isTeams: Boolean, systemYear: Int?, everyRace: Boolean): SeasonTitle {
    val entries = data.entries(isTeams)
    val names = entries.associate { it.id to it.name }
    val scores = Scores(data, isTeams, systemYear, everyRace)
    val real = Scores(data.real ?: data, isTeams, systemYear = null, everyRace = false)
    val tables = if (entries.isEmpty()) emptyMap() else scores.raced.associateWith { round ->
        val realOrder = real.standingsAfter(round).map { it.first }.filter { it in names }
        scores.standingsAfter(round).mapIndexed { index, (id, points) -> TitleEntry(names.getValue(id), points, realOrder.indexOf(id) - index) }
    }
    val end = scores.standingsAfter(scores.raced.lastOrNull() ?: 0)
    return SeasonTitle(
        standings = if (systemYear == null && !everyRace && data.real == null) entries.map { TitleEntry(it.name, it.officialPoints ?: it.totalPoints, 0) }
        else end.mapIndexed { index, (id, points) -> TitleEntry(names.getValue(id), points, entries.indexOfFirst { it.id == id } - index) },
        leaders = tables.map { (round, table) ->
            val second = table.getOrNull(1)
            RoundLeader(round, table[0].name, second?.name, table[0].points - (second?.points ?: 0.0))
        },
        tables = tables,
    )
}

/** With how many systems each one wins, the most first. */
fun getChampions(data: TitleData, isTeams: Boolean, everyRace: Boolean, lastYear: Int = LocalDate.now().year): List<Pair<String, Int>> {
    val names = data.entries(isTeams).associate { it.id to it.name }
    return pointsSystems(isTeams, everyRace, maxOf(lastYear, data.year)).mapNotNull { group ->
        val scores = Scores(data, isTeams, group.years.first().takeIf { data.year !in group.years }, everyRace)
        scores.standingsAfter(scores.raced.lastOrNull() ?: 0).firstOrNull()?.first
    }.groupingBy { names.getValue(it) }.eachCount().toList().sortedByDescending { it.second }
}

private class Scores(data: TitleData, isTeams: Boolean, systemYear: Int?, everyRace: Boolean) {
    private val system = pointsSystemOf(systemYear ?: data.year, isTeams)
    private val rounds = if (isTeams) data.rounds - setOfNotNull(data.roundWithoutTeams) else data.rounds
    private val counted = if (everyRace) listOf(rounds to rounds.size) else system.countedRaces(rounds, isOwnYear = systemYear == null)
    private val results = if (isTeams) data.results - setOfNotNull(data.roundWithoutTeams) else data.results
    private val ids = data.entries(isTeams).map { it.id }
    val raced = (results.keys + data.sprints.keys).sorted()

    private fun idOf(car: Result, isTeams: Boolean) = if (isTeams) car.Constructor.constructorId else car.Driver.driverId

    /** By driver or team and by round. */
    private val points: Map<String, Map<Int, Double>> = raced.flatMap { round ->
        val cars = results[round].orEmpty()
        // The points of the API are the real ones, but for the old teams they have the fastest lap, that was of the driver
        val isReal = systemYear == null && !system.onlyBestCar
        val share = if (isReal) 1.0 else getShare(cars, data.year)
        val scored = cars.map { car ->
            idOf(car, isTeams) to if (isReal) car.points.toDoubleOrNull() ?: 0.0 else share * system.pointsOf(car, isLast = round == rounds.last())
        } + if (isReal) data.sprints[round].orEmpty().map { idOf(it, isTeams) to (it.points.toDoubleOrNull() ?: 0.0) } else emptyList()
        scored.groupBy({ it.first }, { it.second }).map { (id, all) -> Triple(id, round, if (system.onlyBestCar) all.max() else all.sum()) }
    }.groupBy { it.first }.mapValues { (_, all) -> all.associate { it.second to it.third } }

    private val places: Map<String, List<Pair<Int, Int>>> = results.flatMap { (round, cars) ->
        cars.mapNotNull { car -> car.positionText.toIntOrNull()?.let { idOf(car, isTeams) to (round to it) } }
    }.groupBy({ it.first }, { it.second })

    fun standingsAfter(round: Int): List<Pair<String, Double>> {
        val totals = ids.associateWith { id ->
            val own = points[id].orEmpty()
            counted.sumOf { (races, best) -> races.filter { it <= round }.mapNotNull(own::get).sortedDescending().take(best).sum() }
        }
        val amounts = ids.associateWith { id -> places[id].orEmpty().filter { it.first <= round }.groupingBy { it.second }.eachCount() }
        val last = amounts.values.flatMap { it.keys }.maxOrNull() ?: 0
        // More wins, then more second places, and so on
        val byPlaces = Comparator<String> { one, other ->
            (1..last).map { (amounts.getValue(other)[it] ?: 0) - (amounts.getValue(one)[it] ?: 0) }.firstOrNull { it != 0 } ?: 0
        }
        return ids.sortedWith(compareByDescending<String> { totals.getValue(it) }.then(byPlaces)).map { it to totals.getValue(it) }
    }
}

/** Some races stopped early gave half of the points. The winner could also have the one of the fastest lap, or share the car. */
internal fun getShare(cars: List<Result>, year: Int): Double {
    val won = cars.filter { it.positionText == "1" }.sumOf { it.points.toDoubleOrNull() ?: 0.0 }
    val half = pointsSystemOf(year, isTeams = false).scale.first() / 2.0
    return if (won == half || won == half + 1) 0.5 else 1.0
}

internal fun PointsSystem.pointsOf(car: Result, isLast: Boolean): Int {
    val place = car.positionText.toIntOrNull()
    val isFastest = car.FastestLap?.rank == "1" && when (fastestLap) {
        FastestLapPoint.NO -> false
        FastestLapPoint.ANY_PLACE -> true
        FastestLapPoint.TOP_TEN -> place != null && place <= scale.size
    }
    val own = place?.let { scale.getOrNull(it - 1) } ?: 0
    return (if (isLastDouble && isLast) own * 2 else own) + if (isFastest) 1 else 0
}
