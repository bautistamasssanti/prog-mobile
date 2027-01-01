package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.race.ConstructorResult
import com.example.motorsportstats.data.f1.race.Result

fun getConstructorRaceResults(
    raceResults: List<Result>,
    sprintResults: List<Result>? = null,
    year: Int
): List<ConstructorResult> {
    if (year < 1958) { // Pre-1958 seasons do not have constructor points
        return emptyList()
    }
    // Combine sprint and feature race
    val allResults = if (sprintResults != null) {
        raceResults + sprintResults
    } else {
        raceResults
    }

    val resultsByConstructor = allResults.groupBy { it.Constructor }

    return when {
        year in 1958..1978 -> { // Constructors only scored points from their best result
            resultsByConstructor.map { (constructor, results) ->
                val bestResult = results.maxWithOrNull(compareBy<Result> {
                    it.points.toDoubleOrNull() ?: 0.0
                }.thenBy {
                    it.position.toIntOrNull() ?: Int.MAX_VALUE
                })!!

                ConstructorResult(
                    constructor = constructor,
                    points = bestResult.points,
                    driverResults = results
                )
            }.sortedByDescending { it.points.toDoubleOrNull() ?: 0.0 }
        }

        else -> {
            resultsByConstructor.map { (constructor, results) ->
                val totalPoints = results.sumOf { it.points.toDoubleOrNull() ?: 0.0 }
                ConstructorResult(
                    constructor = constructor,
                    points = totalPoints.toString().removeSuffix(".0"), // some races gave half points
                    driverResults = results
                )
            }.sortedByDescending { it.points.toDoubleOrNull() ?: 0.0 }
        }
    }
}