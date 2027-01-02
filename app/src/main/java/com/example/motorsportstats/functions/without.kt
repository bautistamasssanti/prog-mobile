package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.season.sprintScale
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.season.SeasonEntry
import com.example.motorsportstats.data.f1.season.pointsSystemOf

/** Who does not race. Without a team, only its cars are out: its drivers keep the races with another one. */
data class Out(val drivers: Set<String> = emptySet(), val teams: Set<String> = emptySet()) {
    val isNobody get() = drivers.isEmpty() && teams.isEmpty()
    fun has(car: Result) = car.Driver.driverId in drivers || car.Constructor.constructorId in teams
}

/** The same season without them: the ones behind move up, and take the points and the fastest lap they left. */
fun TitleData.without(out: Out): TitleData {
    if (out.isNobody) return this
    val system = pointsSystemOf(year, isTeams = false)
    val races = results.mapValues { (round, cars) ->
        val share = getShare(cars, year)
        cars.without(out) { share * system.pointsOf(it, isLast = round == rounds.last()) }
    }
    val scale = sprintScale(year)
    val shortRaces = sprints.mapValues { (_, cars) ->
        cars.without(out) { car -> car.place?.let { scale.getOrNull(it - 1) }?.toDouble() ?: 0.0 }
    }
    val cars = (races.values + shortRaces.values).flatten()
    val (driverIds, teamIds) = cars.map { it.Driver.driverId }.toSet() to cars.map { it.Constructor.constructorId }.toSet()
    return TitleData(
        year, rounds, races, shortRaces, roundWithoutTeams,
        drivers.filter { it.id in driverIds }, teams.filter { it.id in teamIds }, real = real ?: this,
    )
}

/** Each team with its drivers. The ones who raced for many are in the one with the most races. */
fun TitleData.lineUp(): List<Pair<SeasonEntry, List<SeasonEntry>>> {
    val teamOf = (results.values + sprints.values).flatten().groupBy({ it.Driver.driverId }, { it.Constructor.constructorId })
        .mapValues { (_, cars) -> cars.groupingBy { it }.eachCount().maxBy { it.value }.key }
    return teams.map { team -> team to drivers.filter { teamOf[it.id] == team.id } }
}

private val Result.place get() = positionText.toIntOrNull()
private val Result.lapRank get() = FastestLap?.rank?.toIntOrNull()?.takeIf { it > 0 }

/** The cars that end as they did keep their real [Result.points], that know more than the rules. */
private fun List<Result>.without(out: Out, pointsOf: (Result) -> Double): List<Result> {
    val (gone, left) = partition(out::has)
    if (gone.isEmpty()) return this
    // In the fifties two drivers could share a car, and its place is still taken if one stays
    val freePlaces = gone.mapNotNull { it.place }.toSet() - left.mapNotNull { it.place }.toSet()
    val fastest = left.filter { it.lapRank != null }.minByOrNull { it.lapRank!! }
    return left.map { car ->
        val place = car.place?.let { old -> old - freePlaces.count { it < old } }
        val isNewFastest = car === fastest && car.lapRank != 1
        if (place == car.place && !isNewFastest) return@map car
        val moved = car.copy(
            positionText = place?.toString() ?: car.positionText,
            FastestLap = if (isNewFastest) car.FastestLap?.copy(rank = "1") else car.FastestLap,
        )
        val sharing = if (place == null) 1 else left.count { it.place == car.place }
        moved.copy(points = "${pointsOf(moved) / sharing}")
    }
}
