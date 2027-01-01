package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.openf1.OpenF1Lap

/**
 * The places won in the first lap of each race, by driver. Everything comes by round.
 * Who began the second lap first had ended the first one in front. The [stopped] ones started again, so they say nothing.
 */
fun getSeasonStarts(
    results: Map<Int, List<Result>>,
    secondLaps: Map<Int, List<OpenF1Lap>>,
    stopped: Set<Int>,
): Map<String, List<Int>> = (results - stopped).flatMap { (round, cars) ->
    val order = secondLaps[round].orEmpty().filter { it.start != null }.sortedBy { millis(it.start!!) }.map { "${it.driverNumber}" }
    cars.mapNotNull { car ->
        val grid = car.grid.toIntOrNull()?.takeIf { it > 0 } // 0 is the pit lane
        val place = order.indexOf(car.number) + 1
        if (grid == null || place == 0) null else car.Driver.driverId to grid - place
    }
}.groupBy({ it.first }, { it.second })
