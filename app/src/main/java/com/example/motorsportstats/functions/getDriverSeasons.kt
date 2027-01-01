package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.season.DriverSeason
import com.example.motorsportstats.data.f1.season.Duel
import com.example.motorsportstats.data.f1.season.SeasonDrivers
import com.example.motorsportstats.data.f1.season.Teammate
import com.example.motorsportstats.data.f1.standings.DriverStanding

private val podium = 1..3

/** Everything comes by round. The [standings] give the order and the official points. */
fun getDriverSeasons(
    results: Map<Int, List<Result>>,
    sprints: Map<Int, List<Result>>,
    qualifying: Map<Int, List<QualifyingResult>>,
    standings: List<DriverStanding>,
): SeasonDrivers {
    val rounds = (results.keys + sprints.keys).sorted()
    val gaps = qualifying.mapValues { race -> getQualifyingGaps(race.value) { it.Driver.driverId } }.filterValues { it.isNotEmpty() }
    // In the sixties a driver could have two cars in a race: the best one counts
    val started = results.toSortedMap().mapValues { (_, cars) ->
        cars.filter { it.positionText !in notStarted }.sortedBy { it.place ?: Int.MAX_VALUE }.distinctBy { it.Driver.driverId }
    }
    val drivers = started.values.flatten().map { it.Driver }.associateBy { it.driverId }
    val surnames = drivers.values.groupingBy { it.familyName }.eachCount()
    val official = standings.associate { it.Driver.driverId to it.points.toDoubleOrNull() }
    val placesWon = started.values.flatMap(::getPlacesWon).groupBy({ it.first }, { it.second })
    val halves = getHalves(rounds)

    return SeasonDrivers(
        rounds = rounds,
        drivers = (official.keys.filter { it in drivers } + (drivers.keys - official.keys)).map { id ->
            val driver = drivers.getValue(id)
            val races = started.mapNotNull { (round, cars) -> cars.find { it.Driver.driverId == id }?.let { round to it } }.toMap()
            val scored = rounds.associateWith { round ->
                (results[round].orEmpty() + sprints[round].orEmpty()).filter { it.Driver.driverId == id }.total()
            }
            val ownGaps = gaps.mapNotNull { (round, all) -> all[id]?.let { round to it } }.toMap()
            val finishes = races.mapNotNull { (round, race) -> race.place?.let { round to it } }.toMap()
            val qualified = qualifying.mapNotNull { (round, all) -> all.find { it.Driver.driverId == id }?.let { round to it } }.toMap()
            DriverSeason(
                id = id,
                name = if (surnames.getValue(driver.familyName) > 1) "${driver.givenName.take(1)}. ${driver.familyName}" else driver.familyName,
                teams = races.values.map { it.Constructor.name }.distinct(),
                points = rounds.zip(scored.values.runningReduce(Double::plus)).toMap(),
                officialPoints = official[id],
                qualifyingGaps = ownGaps,
                pointsByHalf = halves?.let { (first, second) -> first.sumOf(scored::getValue) to second.sumOf(scored::getValue) },
                gapByHalf = halves?.let { (first, second) -> usual(ownGaps, first) to usual(ownGaps, second) },
                wins = finishes.values.count { it == 1 },
                podiums = finishes.values.count { it in podium },
                firstPlaceStarts = races.values.count { it.grid == "1" },
                racesInPoints = races.values.count { listOf(it).total() > 0 },
                starts = races.size,
                retirements = races.values.count { it.positionText == "R" },
                finishes = finishes,
                gridToFinish = placesWon[id]?.average(),
                qualifyingPlaces = qualified.mapNotNull { (round, own) -> own.position.toIntOrNull()?.let { round to it } }.toMap(),
                qualifyingTimes = qualified.mapValues { (_, own) -> listOf(own.Q1, own.Q2, own.Q3).map { time -> time?.let(::lapSeconds) } },
                teammates = races.flatMap { (round, race) ->
                    started.getValue(round).filter { it.Constructor.constructorId == race.Constructor.constructorId && it.Driver.driverId != id }
                        .map { it.Driver.driverId to round }
                }.groupBy({ it.first }, { it.second }).map { (mate, shared) -> Teammate(mate, shared.toSet()) }.sortedByDescending { it.rounds.size },
            )
        },
        hasQualifying = gaps.isNotEmpty() && gaps.size * 2 >= results.size,
    )
}

private val Result.place get() = positionText.toIntOrNull()

/** Who did not finish is taken out of the grid too, so a retirement does not give places to the others. */
private fun getPlacesWon(cars: List<Result>): List<Pair<String, Int>> {
    val finished = cars.filter { it.place != null && (it.grid.toIntOrNull() ?: 0) > 0 }
    val grid = finished.sortedBy { it.grid.toInt() }
    return finished.sortedBy { it.place }.mapIndexed { index, car -> car.Driver.driverId to grid.indexOf(car) - index }
}

/** Only the races both ended, and the last part of each qualifying both ran. With [rounds], only those. */
fun getDuel(first: DriverSeason, second: DriverSeason, rounds: Set<Int>? = null): Duel {
    fun won(one: Map<Int, Int>, other: Map<Int, Int>): Pair<Int, Int> {
        val common = (one.keys intersect other.keys).filter { rounds == null || it in rounds }
        return common.count { one.getValue(it) < other.getValue(it) } to common.count { one.getValue(it) > other.getValue(it) }
    }
    val paces = first.qualifyingTimes.filterKeys { rounds == null || it in rounds }.mapNotNull { (round, own) ->
        val parts = own.zip(second.qualifyingTimes[round] ?: return@mapNotNull null)
        parts.lastOrNull { it.first != null && it.second != null }?.let { (one, other) -> (other!! / one!! - 1) * 100 }
    }
    return Duel(won(first.finishes, second.finishes), won(first.qualifyingPlaces, second.qualifyingPlaces), paces.takeIf { it.isNotEmpty() }?.let(::median))
}
