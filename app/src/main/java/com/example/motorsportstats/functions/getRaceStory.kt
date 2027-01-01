package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.race.DriverStory
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceStory
import com.example.motorsportstats.data.f1.race.RaceWeather
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Stint
import com.example.motorsportstats.data.f1.race.Tyre
import com.example.motorsportstats.data.f1.race.TyreChange
import com.example.motorsportstats.data.openf1.OpenF1Lap
import com.example.motorsportstats.data.openf1.OpenF1Message
import com.example.motorsportstats.data.openf1.OpenF1Pit
import com.example.motorsportstats.data.openf1.OpenF1Stint
import com.example.motorsportstats.data.openf1.OpenF1Weather
import java.time.OffsetDateTime

private const val LONGEST_STOP_SECONDS = 120

/** Null without tyres. Everything else is optional: what is missing is just not told. */
fun getRaceStory(
    results: List<Result>,
    stints: List<OpenF1Stint>,
    pits: List<OpenF1Pit> = emptyList(),
    messages: List<OpenF1Message> = emptyList(),
    weather: List<OpenF1Weather> = emptyList(),
    winnerLaps: List<OpenF1Lap> = emptyList(),
): RaceStory? {
    val total = results.maxOfOrNull { it.laps.toIntOrNull() ?: 0 } ?: 0
    if (total == 0 || stints.isEmpty()) return null

    val raceMessages = messages.sortedBy { millis(it.date) }
    val flags = getFlags(raceMessages, total)
    val lapAt = lapClock(winnerLaps, raceMessages, total)
    val samples = weather.mapNotNull { sample -> lapAt(millis(sample.date))?.let { it to sample } }
    return RaceStory(
        laps = total,
        drivers = results.filter { it.positionText !in setOf("W", "F") }.map { result ->
            getDriverStory(
                result = result,
                stints = stints.filter { "${it.driverNumber}" == result.number },
                pits = pits.filter { "${it.driverNumber}" == result.number }.sortedBy { it.lap },
                redFlags = flags[RaceFlag.RED].orEmpty(),
            )
        },
        flags = flags,
        rain = samples.filter { (_, sample) -> sample.rainfall > 0 }.map { it.first }.distinct().toRanges(),
        weather = if (samples.isEmpty()) null else RaceWeather(
            track = samples.minOf { it.second.trackTemperature }..samples.maxOf { it.second.trackTemperature },
            air = samples.minOf { it.second.airTemperature }..samples.maxOf { it.second.airTemperature },
        ),
    )
}

private fun getDriverStory(
    result: Result,
    stints: List<OpenF1Stint>,
    pits: List<OpenF1Pit>,
    redFlags: List<IntRange>,
): DriverStory {
    val laps = result.laps.toIntOrNull() ?: 0
    val sorted = stints.sortedBy { it.number }
    val changes = sorted.zipWithNext()
    // In some races, like Monaco 2024, the stops are one lap later than the tyres
    val sameMoment = changes.map { (before, after) -> pits.find { it.lap in before.lapEnd..after.lapStart } }
    // In Miami 2025 the laps of the tyres are wrong. With a stop for each change, the stops tell the right ones
    val matches = if (sameMoment.all { it == null } && pits.size == changes.size) pits else sameMoment
    val stops = changes.mapIndexed { index, (before, after) ->
        val pit = matches[index]
        val lap = pit?.lap ?: before.lapEnd.coerceAtLeast(1)
        // The tyres can be changed while the cars wait. The API gives the whole wait as the time in the
        // pit lane (Monaco 2024, 40 minutes) or no stop at all (Spa 2025)
        val underRedFlag = (pit == null || (pit.laneSeconds ?: 0.0) > LONGEST_STOP_SECONDS) &&
            redFlags.any { lap in it.first - 1..it.last + 1 }
        if (underRedFlag) TyreChange(lap, tyre(before), tyre(after), underRedFlag = true)
        else TyreChange(lap, tyre(before), tyre(after), pit?.stopSeconds, pit?.laneSeconds)
    }
    return DriverStory(
        driver = result.Driver,
        laps = laps,
        isRetired = result.positionText == "R",
        stints = sorted.mapIndexed { index, stint ->
            val start = if (index == 0) 1 else stops[index - 1].lap + 1
            Stint(tyre(stint), start..minOf(stops.getOrNull(index)?.lap ?: laps, laps))
        }.filterNot { it.laps.isEmpty() },
        stops = stops,
    )
}

private fun tyre(stint: OpenF1Stint) = Tyre.entries.find { it.name == stint.compound } ?: Tyre.UNKNOWN

private fun getFlags(messages: List<OpenF1Message>, total: Int): Map<RaceFlag, List<IntRange>> {
    val periods = mutableListOf<Pair<RaceFlag, IntRange>>()
    var open: Pair<RaceFlag, Int>? = null
    fun close(lastLap: Int) {
        open?.let { (flag, start) -> if (lastLap >= start) periods += flag to start..lastLap }
        open = null
    }
    for (message in messages.takeWhile { it.flag != "CHEQUERED" }) {
        val lap = message.lap?.coerceIn(1, total) ?: continue
        val isSafetyCar = message.category == "SafetyCar"
        val starting = when {
            message.flag == "RED" -> RaceFlag.RED
            isSafetyCar && "DEPLOYED" in message.message ->
                if ("VIRTUAL" in message.message || "VSC" in message.message) RaceFlag.VIRTUAL_SAFETY_CAR else RaceFlag.SAFETY_CAR
            else -> null
        }
        val current = open
        when {
            starting != null -> {
                close(lap - 1) // a safety car often becomes a red flag
                open = starting to lap
            }
            current == null -> {}
            current.first == RaceFlag.RED ->
                if (message.message in setOf("SESSION STARTED", "SESSION RESUMED")) close(maxOf(current.second, lap - 1))
            isSafetyCar && ("IN THIS LAP" in message.message || "ENDING" in message.message) -> close(lap)
        }
    }
    close(total)
    return periods.groupBy({ it.first }, { it.second })
}

/** The lap of the winner at each moment, or null out of the race. Laps without data share the time between the known ones. */
private fun lapClock(laps: List<OpenF1Lap>, messages: List<OpenF1Message>, total: Int): (Long) -> Int? {
    val starts = buildMap {
        messages.find { it.message == "SESSION STARTED" }?.let { put(1, millis(it.date)) }
        laps.forEach { lap -> lap.start?.let { put(lap.number, millis(it)) } }
        messages.find { it.flag == "CHEQUERED" }?.let { put(total + 1, millis(it.date)) }
    }.toList().sortedBy { it.second }
    return { time ->
        val next = starts.indexOfFirst { it.second > time }
        if (next <= 0) null else {
            val (lap, start) = starts[next - 1]
            val (nextLap, end) = starts[next]
            lap + ((nextLap - lap) * (time - start) / (end - start)).toInt()
        }
    }
}

private fun List<Int>.toRanges(): List<IntRange> = sorted().fold(emptyList()) { ranges, lap ->
    val last = ranges.lastOrNull()
    if (last != null && lap == last.last + 1) ranges.dropLast(1) + listOf(last.first..lap) else ranges + listOf(lap..lap)
}

internal fun millis(date: String) = OffsetDateTime.parse(date).toInstant().toEpochMilli()
