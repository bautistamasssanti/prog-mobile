package com.example.motorsportstats.seasonAnalysis

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.functions.getDriverSeasons
import java.util.Locale

private val previewTeamOf = mapOf(
    "Norris" to "McLaren", "Piastri" to "McLaren", "Verstappen" to "Red Bull", "Pérez" to "Red Bull", "Lawson" to "Red Bull", "Leclerc" to "Ferrari",
)

private fun previewDriver(name: String) = Driver(driverId = name.lowercase(), familyName = name)
private fun previewTeamFor(name: String) = previewTeamOf.getValue(name).let { Constructor(constructorId = it, name = it) }

/** In the order of the finish and of the grid, which is the one of the qualifying too. */
private fun previewRace(finished: List<String>, out: List<String>, grid: List<String>) = (finished + out).mapIndexed { index, name ->
    Result(
        number = name, position = "${index + 1}", positionText = if (name in out) "R" else "${index + 1}",
        points = if (name in out) "0" else "${listOf(25, 18, 15, 12, 10)[index]}",
        Driver = previewDriver(name), Constructor = previewTeamFor(name), grid = "${grid.indexOf(name) + 1}", laps = "", status = "", Time = null, FastestLap = null,
    )
}

private val previewGrids = listOf(
    listOf("Verstappen", "Norris", "Piastri", "Leclerc", "Pérez"), listOf("Norris", "Verstappen", "Leclerc", "Piastri", "Pérez"),
    listOf("Norris", "Verstappen", "Leclerc", "Piastri", "Pérez"), listOf("Verstappen", "Norris", "Piastri", "Leclerc", "Pérez"),
    listOf("Norris", "Verstappen", "Piastri", "Leclerc", "Lawson"), listOf("Norris", "Piastri", "Verstappen", "Leclerc", "Lawson"),
)

private val previewFinishes = listOf(
    listOf("Verstappen", "Norris", "Leclerc", "Piastri", "Pérez"), listOf("Verstappen", "Leclerc", "Norris", "Pérez", "Piastri"),
    listOf("Norris", "Verstappen", "Piastri", "Leclerc"), listOf("Norris", "Piastri", "Leclerc", "Verstappen"),
    listOf("Piastri", "Norris", "Verstappen", "Leclerc", "Lawson"), listOf("Norris", "Leclerc", "Verstappen", "Lawson"),
)

val previewDrivers = getDriverSeasons(
    results = previewFinishes.withIndex().associate { (index, finished) -> index + 1 to previewRace(finished, previewGrids[index] - finished.toSet(), previewGrids[index]) },
    sprints = emptyMap(),
    qualifying = previewGrids.withIndex().associate { (index, grid) ->
        index + 1 to grid.mapIndexed { place, name ->
            QualifyingResult(
                position = "${place + 1}", Driver = previewDriver(name), Constructor = previewTeamFor(name),
                Q1 = String.format(Locale.US, "1:%06.3f", 20 + place * 0.08),
            )
        }
    },
    standings = listOf("Norris" to "126", "Verstappen" to "105", "Leclerc" to "90", "Piastri" to "80", "Pérez" to "22", "Lawson" to "22")
        .mapIndexed { index, (name, points) -> DriverStanding("${index + 1}", "${index + 1}", points, "0", previewDriver(name), listOf(previewTeamFor(name))) },
)
