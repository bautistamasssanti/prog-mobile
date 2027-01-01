package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.functions.getConstructorRaceResults
import org.junit.Assert.assertEquals
import org.junit.Test

class ConstructorRaceResultsTest {
    private fun cars(vararg cars: Pair<String, String>) = cars.mapIndexed { index, (team, points) ->
        Result(
            number = "$index", position = "${index + 1}", positionText = "${index + 1}", points = points, Driver = Driver(driverId = "$index"),
            Constructor = Constructor(constructorId = team, name = team), grid = "1", laps = "", status = "", Time = null, FastestLap = null,
        )
    }

    private fun points(year: Int, race: List<Result>, sprint: List<Result>? = null) =
        getConstructorRaceResults(race, sprint, year).associate { it.constructor.name to it.points }

    @Test fun `half points are kept, and whole ones have no decimals`() {
        // Belgium 2021, with half of the points
        val race = cars(
            "Red Bull" to "12.5", "Williams" to "9", "Mercedes" to "7.5", "McLaren" to "6", "Ferrari" to "2", "Williams" to "1", "Ferrari" to "0.5",
            "Mercedes" to "0", "Haas" to "0", "Haas" to "0",
        )
        assertEquals(mapOf("Red Bull" to "12.5", "Williams" to "10", "Mercedes" to "7.5", "McLaren" to "6", "Ferrari" to "2.5", "Haas" to "0"), points(2021, race))
    }

    @Test fun `the sprint is added`() {
        assertEquals(mapOf("Red Bull" to "20.5"), points(2021, cars("Red Bull" to "12.5"), cars("Red Bull" to "8")))
    }

    @Test fun `until 1978 only the best car counted`() {
        assertEquals(mapOf("Lotus" to "9"), points(1970, cars("Lotus" to "9", "Lotus" to "4")))
    }
}
