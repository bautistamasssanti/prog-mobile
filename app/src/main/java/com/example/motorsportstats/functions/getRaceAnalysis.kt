package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.AnalyzedDriver
import com.example.motorsportstats.data.f1.race.QualifyingLap
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceStart
import com.example.motorsportstats.data.f1.race.RaceStory
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.openf1.OpenF1Driver
import com.example.motorsportstats.data.openf1.OpenF1Lap
import com.example.motorsportstats.data.openf1.OpenF1Pit
import kotlin.math.abs
import kotlin.math.roundToLong

private const val FEWEST_CARS = 8
private const val NEAR_LAPS = 5
private const val MOST_SLOWER = 0.05
private const val FEWEST_LAPS = 0.5 // of the ones that count

/** Null without laps. Without [qualifyingLaps] only the qualifying is missing. */
fun getRaceAnalysis(
    story: RaceStory,
    results: List<Result>,
    allLaps: List<OpenF1Lap>,
    pits: List<OpenF1Pit> = emptyList(),
    teams: List<OpenF1Driver> = emptyList(),
    qualifying: List<QualifyingResult> = emptyList(),
    qualifyingLaps: List<OpenF1Lap> = emptyList(),
): RaceAnalysis? {
    val laps = getRaceLaps(allLaps, story.laps)
    val firstLap = getFirstLap(laps) ?: return null
    val byNumber = story.drivers.associate { driver ->
        val result = results.first { it.Driver == driver.driver }
        (result.number.toIntOrNull() ?: 0) to result
    }

    val gaps = getLapGaps(laps, pits, story)
    val counted = gaps.values.flatMap { it.keys }.distinct().size
    val drivers = byNumber.mapValues { (number, result) ->
        val own = gaps[number].orEmpty()
        AnalyzedDriver(
            code = result.Driver.code,
            name = result.Driver.familyName,
            teamColor = teams.find { it.driverNumber == number }?.argb,
            lapGaps = own,
            pace = if (own.isEmpty() || own.size < counted * FEWEST_LAPS) null else own.values.average(),
        )
    }

    val lapsByDriver = laps.groupBy { it.driverNumber }
    val ends = drivers.keys.associateWith { number ->
        getLapEnds(lapsByDriver[number].orEmpty(), firstLap..story.laps) { date, plus -> millis(date) + plus * 1000 }
    }
    val leaders = (firstLap..story.laps).mapNotNull { lap ->
        ends.filterValues { lap in it }.minByOrNull { it.value.getValue(lap) }?.let { drivers.getValue(it.key) to lap }
    }
    val isFirstLapKnown = firstLap == 1 && story.flags[RaceFlag.RED].orEmpty().none { 1 in it }
    val places = ends.filterValues { 1 in it }.entries.sortedBy { it.value.getValue(1) }.map { it.key }
    return RaceAnalysis(
        laps = story.laps,
        firstLap = firstLap,
        drivers = drivers.values.sortedBy { it.pace ?: Double.MAX_VALUE },
        leaders = leaders.fold(emptyList()) { stretches, (driver, lap) ->
            val last = stretches.lastOrNull()
            if (last != null && last.first == driver && last.second.last == lap - 1) stretches.dropLast(1) + (driver to last.second.first..lap)
            else stretches + (driver to lap..lap)
        },
        starts = if (!isFirstLapKnown) emptyList() else drivers.map { (number, driver) ->
            RaceStart(
                driver = driver,
                grid = byNumber.getValue(number).grid.toIntOrNull()?.takeIf { it > 0 },
                place = places.indexOf(number).takeIf { it >= 0 }?.plus(1),
            )
        }.sortedWith(compareByDescending<RaceStart> { it.change }.thenBy { it.place ?: Int.MAX_VALUE }),
        qualifying = qualifying.mapNotNull { getQualifyingLap(it, qualifyingLaps) },
    )
}

/** Comparing with the others in the same lap takes away most of what the fuel and the track change. */
private fun getLapGaps(laps: List<OpenF1Lap>, pits: List<OpenF1Pit>, story: RaceStory): Map<Int, Map<Int, Double>> {
    val inPits = pits.flatMap { listOf(it.driverNumber to it.lap, it.driverNumber to it.lap + 1) }.toSet()
    val flagged = story.flags.values.flatten().flatMap { it.first..it.last + 1 }.toSet()
    val byLap = laps.filter {
        it.number > 1 && it.duration != null && it.isPitOut != true && it.number !in flagged && (it.driverNumber to it.number) !in inPits
    }.groupBy { it.number }.filterValues { it.size >= FEWEST_CARS }
    val middles = byLap.mapValues { (_, cars) -> median(cars.map { it.duration!! }) }
    return byLap.filterKeys { lap ->
        // Only against the near laps, or a race with rain would lose all the wet ones
        val near = median(middles.filterKeys { abs(it - lap) <= NEAR_LAPS }.values)
        middles.getValue(lap) <= near * (1 + MOST_SLOWER)
    }.values.flatten()
        .map { Triple(it.driverNumber, it.number, it.duration!! - middles.getValue(it.number)) }
        .filter { (_, lap, gap) -> abs(gap) <= middles.getValue(lap) * MOST_SLOWER }
        .groupBy({ it.first }, { it.second to it.third })
        .mapValues { it.value.toMap() }
}

internal fun median(values: Collection<Double>): Double {
    val sorted = values.sorted()
    return (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2
}

/** "1:04.314" is 64.314, and null if it is not a time. */
internal fun lapSeconds(time: String): Double? =
    time.split(":").fold(0.0) { total, piece -> total * 60 + (piece.toDoubleOrNull() ?: return null) }

/** The API also has the deleted laps, and they can be faster. The official time tells which one counts. */
private fun getQualifyingLap(result: QualifyingResult, laps: List<OpenF1Lap>): QualifyingLap? {
    val (part, time) = listOf("Q3" to result.Q3, "Q2" to result.Q2, "Q1" to result.Q1).find { !it.second.isNullOrBlank() } ?: return null
    val official = lapSeconds(time!!) ?: return null
    val lap = laps.find { "${it.driverNumber}" == result.number && it.duration != null && (it.duration * 1000).roundToLong() == (official * 1000).roundToLong() }
    val sectors = listOfNotNull(lap?.sector1, lap?.sector2, lap?.sector3)
    return if (sectors.size == 3) QualifyingLap(result.Driver.code, part, official, sectors) else null
}
