package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.openf1.OpenF1Driver
import com.example.motorsportstats.data.openf1.OpenF1Result
import com.google.gson.JsonElement
import java.util.Locale

/** Drivers who are not in the season standings, like the reserves of a practice, have no id. */
fun getSessionResults(
    results: List<OpenF1Result>,
    drivers: List<OpenF1Driver>,
    seasonDrivers: List<Driver>,
): List<QualifyingResult> = results.sortedBy { it.position ?: Int.MAX_VALUE }.map { result ->
    val driver = drivers.find { it.sessionKey == result.sessionKey && it.driverNumber == result.driverNumber }
    val times = result.duration.let { if (it?.isJsonArray == true) it.asJsonArray.map(::lapTime) else listOf(lapTime(it)) }
    QualifyingResult(
        number = "${result.driverNumber}",
        position = result.position?.toString().orEmpty(),
        Driver = seasonDrivers.find { it.code == driver?.code }
            ?: Driver(familyName = driver?.lastName ?: "${result.driverNumber}"),
        Constructor = Constructor(name = driver?.teamName.orEmpty()),
        Q1 = times.firstOrNull().orEmpty(),
        Q2 = times.getOrNull(1),
        Q3 = times.getOrNull(2),
    )
}

/** The F1 API can lack the times of some drivers, or the whole qualifying (Miami 2025 has no times). */
fun fillMissingTimes(results: List<QualifyingResult>, fallback: List<QualifyingResult>): List<QualifyingResult> =
    if (results.isEmpty()) fallback
    else results.map { result ->
        val other = if (result.Q1.isEmpty()) fallback.find { it.number == result.number } else null
        if (other == null) result else result.copy(Q1 = other.Q1, Q2 = other.Q2, Q3 = other.Q3)
    }

private fun lapTime(seconds: JsonElement?): String? {
    if (seconds == null || seconds.isJsonNull) return null
    return lapTimeText(Math.round(seconds.asDouble * 1000))
}

/** 1:04.314 */
fun lapTimeText(millis: Long): String = "%d:%02d.%03d".format(Locale.US, millis / 60_000, millis / 1000 % 60, millis % 1000)
