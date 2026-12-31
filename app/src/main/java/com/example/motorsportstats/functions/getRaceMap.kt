package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.race.Circuit
import com.example.motorsportstats.data.f1.race.DriverGaps
import com.example.motorsportstats.data.f1.race.Line
import com.example.motorsportstats.data.f1.race.MapDriver
import com.example.motorsportstats.data.f1.race.Overtake
import com.example.motorsportstats.data.f1.race.PitBattle
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceGaps
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.data.f1.race.RaceStory
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.openf1.OpenF1Driver
import com.example.motorsportstats.data.openf1.OpenF1Lap
import com.example.motorsportstats.data.openf1.OpenF1Location
import com.example.motorsportstats.data.openf1.OpenF1Message
import com.example.motorsportstats.data.openf1.OpenF1Overtake
import com.example.motorsportstats.data.openf1.OpenF1Pit
import com.example.motorsportstats.data.openf1.OpenF1Position
import kotlin.math.abs

private const val MOST_CARS = 0.75
private const val LATEST_START_MILLIS = 60_000 // from the pit lane
private const val USUAL_PIT_LANE_SECONDS = 25.0
private const val MOST_LAPS_BETWEEN_STOPS = 6
private const val BATTLE_SECONDS = 4.0
private const val LONG_STOP_SECONDS = 5.0 // more than usual

/** The lap that draws the circuit: whole, with its sectors and not from the pit lane. */
fun fastestLap(laps: List<OpenF1Lap>): OpenF1Lap? = laps
    .filter { it.start != null && it.duration != null && it.sector1 != null && it.sector2 != null && it.sector3 != null && it.isPitOut != true }
    .minByOrNull { it.duration!! }

/** Without the lap back to the pits after the finish, nor a first one that begins long after the start. */
internal fun getRaceLaps(allLaps: List<OpenF1Lap>, total: Int): List<OpenF1Lap> {
    val start = allLaps.filter { it.number == 1 && it.start != null }.minOfOrNull { millis(it.start!!) } ?: 0
    return allLaps.filter { it.start != null && it.number <= total && (it.number > 1 || millis(it.start) < start + LATEST_START_MILLIS) }
}

/** The first one with most of the cars. */
internal fun getFirstLap(laps: List<OpenF1Lap>): Int? {
    val cars = laps.distinctBy { it.driverNumber }.size
    return laps.groupBy { it.number }.toSortedMap().entries.find { it.value.size >= cars * MOST_CARS }?.key
}

/** When a driver ends each lap: the start of the next one, or its duration after the start. */
internal fun getLapEnds(laps: List<OpenF1Lap>, shown: IntRange, at: (date: String, plus: Double) -> Double): Map<Int, Double> {
    val byNumber = laps.associateBy { it.number }
    return shown.mapNotNull { number ->
        val end = byNumber[number + 1]?.let { at(it.start!!, 0.0) }
            ?: byNumber[number]?.let { lap -> lap.duration?.let { at(lap.start!!, it) } }
        end?.let { number to it }
    }.toMap()
}

/** Null without laps. Everything else is optional. */
fun getRaceMap(
    story: RaceStory,
    results: List<Result>,
    allLaps: List<OpenF1Lap>,
    positions: List<OpenF1Position> = emptyList(),
    overtakes: List<OpenF1Overtake> = emptyList(),
    pits: List<OpenF1Pit> = emptyList(),
    messages: List<OpenF1Message> = emptyList(),
    teams: List<OpenF1Driver> = emptyList(),
    location: List<OpenF1Location> = emptyList(),
): RaceMap? {
    val laps = getRaceLaps(allLaps, story.laps)
    val firstLap = getFirstLap(laps) ?: return null
    val byLap = laps.groupBy { it.number }.toSortedMap()

    val clock = Clock(byLap.getValue(firstLap).minOf { millis(it.start!!) }, getWaits(messages))
    val starts = byLap.tailMap(firstLap).map { (number, laps) -> number.toDouble() to laps.minOf { clock.at(it.start!!) } }
    val finish = byLap[story.laps].orEmpty().mapNotNull { lap -> lap.duration?.let { clock.at(lap.start!!, it) } }.minOrNull()
        ?: messages.find { it.flag == "CHEQUERED" }?.let { clock.at(it.date) }
    val leader = (starts + listOfNotNull(finish?.let { story.laps + 1.0 to it })).growing { it.second }
    val timeAt = Line(leader.map { it.first }.toDoubleArray(), leader.map { it.second }.toDoubleArray())
    val lapAt = Line(leader.map { it.second }.toDoubleArray(), leader.map { it.first }.toDoubleArray())

    val fastest = fastestLap(allLaps)
    val lapsByDriver = laps.groupBy { it.driverNumber }
    val drivers = story.drivers.associate { story ->
        val number = results.first { it.Driver == story.driver }.number.toIntOrNull() ?: 0
        val driverLaps = lapsByDriver[number].orEmpty().sortedBy { it.number }
        number to MapDriver(
            code = story.driver.code,
            name = story.driver.familyName,
            teamColor = teams.find { it.driverNumber == number }?.argb,
            laps = story.laps,
            stints = story.stints,
            stops = if (pits.isEmpty()) driverLaps.filter { it.isPitOut == true && it.number > 1 }
                .map { clock.at(it.start!!, -5.0)..clock.at(it.start, 20.0) }
            else pits.filter { it.driverNumber == number && it.date != null }
                .map { clock.at(it.date!!, -(it.laneSeconds ?: USUAL_PIT_LANE_SECONDS))..clock.at(it.date) },
            progress = getProgress(driverLaps, fastest, clock),
        )
    }
    return RaceMap(
        firstLap = firstLap,
        laps = story.laps,
        drivers = drivers.values.toList(),
        circuit = fastest?.let { getCircuit(it, location) },
        overtakes = overtakes.filter { isOnTrack(it, laps, pits, clock, lapAt) }.mapNotNull {
            val time = clock.at(it.date)
            Overtake(
                lap = lapAt.at(time),
                driver = drivers[it.driverNumber] ?: return@mapNotNull null,
                passed = drivers[it.passedNumber]?.takeUnless { car -> car.isOut(time) } ?: return@mapNotNull null,
                position = it.position,
            )
        }.sortedBy { it.lap },
        timeAt = timeAt,
        orders = getOrders(positions, drivers, clock),
        flags = story.flags,
        gaps = getGaps(drivers, lapsByDriver, pits, story.flags, clock, firstLap..story.laps, timeAt.at(story.laps + 1.0)),
    )
}

private fun getGaps(
    drivers: Map<Int, MapDriver>,
    laps: Map<Int, List<OpenF1Lap>>,
    pits: List<OpenF1Pit>,
    flags: Map<RaceFlag, List<IntRange>>,
    clock: Clock,
    shown: IntRange,
    finish: Double,
): RaceGaps {
    val ends = drivers.keys.associateWith { number -> getLapEnds(laps[number].orEmpty(), shown, clock::at) }
    val leader = shown.associateWith { lap -> ends.values.mapNotNull { it[lap] }.minOrNull() }
    // With a red flag some cars end the lap before the wait and others after it
    val stopped = flags[RaceFlag.RED].orEmpty().flatMap { it.first..it.last + 1 }.toSet()
    val gaps = drivers.entries.associate { (number, driver) ->
        driver to DriverGaps(
            seconds = ends.getValue(number).filterKeys { it !in stopped }.mapValues { (lap, end) -> end - leader.getValue(lap)!! },
            stops = pits.filter { it.driverNumber == number }.map { it.lap }.sorted(),
            isOut = driver.isOut(finish),
        )
    }
    val lanes = pits.mapNotNull { it.laneSeconds }.sorted()
    val longStop = lanes.getOrElse(lanes.size / 2) { USUAL_PIT_LANE_SECONDS } + LONG_STOP_SECONDS
    val longStops = pits.filter { (it.laneSeconds ?: 0.0) > longStop }.map { drivers[it.driverNumber] to it.lap }

    fun getBattle(first: MapDriver, second: MapDriver, firstLap: Int): PitBattle? {
        val own = gaps.getValue(first)
        val other = gaps.getValue(second)
        val secondLap = other.stops.find { it >= firstLap } ?: return null
        val laps = firstLap..secondLap + 1
        if (secondLap - firstLap !in 1..MOST_LAPS_BETWEEN_STOPS || own.stops.any { it in firstLap + 1..secondLap + 1 }) return null
        if (flags[RaceFlag.RED].orEmpty().any { it.first <= laps.last && it.last >= laps.first }) return null
        val before = (own.seconds[firstLap - 1] ?: return null) - (other.seconds[firstLap - 1] ?: return null)
        val after = (own.seconds[laps.last] ?: return null) - (other.seconds[laps.last] ?: return null)
        if (abs(before) >= BATTLE_SECONDS || before * after >= 0) return null
        val isUndercut = after < 0
        return PitBattle(
            winner = if (isUndercut) first else second,
            loser = if (isUndercut) second else first,
            firstLap = firstLap,
            secondLap = secondLap,
            isUndercut = isUndercut,
            isLongStop = (if (isUndercut) second to secondLap else first to firstLap) in longStops,
            isSafetyCar = (flags[RaceFlag.SAFETY_CAR].orEmpty() + flags[RaceFlag.VIRTUAL_SAFETY_CAR].orEmpty())
                .any { it.first <= secondLap && it.last >= firstLap },
        )
    }
    val battles = gaps.flatMap { (first, own) ->
        own.stops.flatMap { lap -> gaps.keys.filter { it != first }.mapNotNull { getBattle(first, it, lap) } }
    }
    return RaceGaps(gaps, battles.sortedBy { it.firstLap })
}

/** Seconds since [start], without counting the [waits]. */
private class Clock(private val start: Long, val waits: List<LongRange>) {
    fun at(date: String, plus: Double = 0.0) = at(millis(date) + (plus * 1000).toLong())

    fun at(moment: Long): Double {
        val waited = waits.sumOf { (minOf(moment, it.last) - maxOf(start, it.first)).coerceAtLeast(0) }
        return (moment - start - waited) / 1000.0
    }
}

/** From each red flag until the cars can leave again. */
private fun getWaits(messages: List<OpenF1Message>): List<LongRange> {
    var start: Long? = null
    return messages.sortedBy { millis(it.date) }.mapNotNull { message ->
        val since = start
        when {
            message.flag == "RED" && since == null -> { start = millis(message.date); null }
            since != null && message.message in setOf("SESSION STARTED", "SESSION RESUMED") -> { start = null; since..millis(message.date) }
            else -> null
        }
    }
}

/** How many laps the driver has done at each time. A sector is the same part of the lap for everyone. */
private fun getProgress(laps: List<OpenF1Lap>, fastest: OpenF1Lap?, clock: Clock): Line? {
    val points = laps.flatMapIndexed { index, lap ->
        val done = lap.number - 1.0
        val next = laps.getOrNull(index + 1)?.takeIf { it.number == lap.number + 1 }
        val end = next?.let { clock.at(it.start!!) } ?: lap.duration?.let { clock.at(lap.start!!, it) }
        val sectors = if (fastest == null || lap.sector1 == null) emptyList() else listOfNotNull(
            clock.at(lap.start!!, lap.sector1) to done + fastest.sector1!! / fastest.duration!!,
            lap.sector2?.let { clock.at(lap.start, lap.sector1 + it) to done + (fastest.sector1 + fastest.sector2!!) / fastest.duration },
        )
        listOf(clock.at(lap.start!!) to done) + sectors.filter { end == null || it.first < end } + listOfNotNull(end?.let { it to done + 1 })
    }.growing { it.first }
    return if (points.isEmpty()) null else Line(points.map { it.first }.toDoubleArray(), points.map { it.second }.toDoubleArray())
}

/** Leaves out the points that are not after the previous one. */
private fun <T> List<T>.growing(value: (T) -> Double): List<T> = fold(mutableListOf()) { kept, point ->
    if (kept.isEmpty() || value(point) > value(kept.last())) kept += point
    kept
}

private fun getCircuit(lap: OpenF1Lap, location: List<OpenF1Location>): Circuit? {
    val start = millis(lap.start!!)
    val points = location.filter { it.x != 0.0 || it.y != 0.0 } // without signal
        .map { (millis(it.date) - start) / 1000.0 / lap.duration!! to it }
        .filter { it.first in 0.0..1.0 }
        .sortedBy { it.first }
    if (points.size < 2) return null
    val left = points.minOf { it.second.x }
    val top = points.maxOf { it.second.y } // it goes up, and the screen goes down
    return Circuit(
        points.map { it.first }.toDoubleArray(),
        points.map { it.second.x - left }.toDoubleArray(),
        points.map { top - it.second.y }.toDoubleArray(),
    )
}

private fun getOrders(positions: List<OpenF1Position>, drivers: Map<Int, MapDriver>, clock: Clock): List<Pair<Double, List<MapDriver>>> {
    val current = mutableMapOf<Int, Int>()
    return positions.groupBy { millis(it.date) }.toSortedMap().values.map { changes ->
        changes.forEach { current[it.driverNumber] = it.position }
        clock.at(changes.first().date) to drivers.entries.sortedBy { current[it.key] ?: Int.MAX_VALUE }.map { it.value }
    }
}

/** Not in the pits, just out of them or in a wait, nor in the laps where everyone changes position at once. */
private fun isOnTrack(overtake: OpenF1Overtake, laps: List<OpenF1Lap>, pits: List<OpenF1Pit>, clock: Clock, lapAt: Line): Boolean {
    val moment = millis(overtake.date)
    val both = setOf(overtake.driverNumber, overtake.passedNumber)
    fun near(date: String, before: Double, after: Double) = moment - millis(date) in (-before * 1000).toLong()..(after * 1000).toLong()

    val time = clock.at(overtake.date)
    val lap = lapAt.at(time).toInt()
    // From the red flag to the end of the first lap that begins after it
    val restarts = clock.waits.any { moment >= it.first - 5_000 && lap <= lapAt.at(clock.at(it.last) - 10).toInt() + 1 }
    return time in 0.0..lapAt.end && lap > 1 && !restarts &&
        pits.none { it.driverNumber in both && it.date != null && near(it.date, (it.laneSeconds ?: USUAL_PIT_LANE_SECONDS) + 5, 20.0) } &&
        laps.none { it.driverNumber in both && it.isPitOut == true && it.number > 1 && near(it.start!!, 30.0, 45.0) }
}
