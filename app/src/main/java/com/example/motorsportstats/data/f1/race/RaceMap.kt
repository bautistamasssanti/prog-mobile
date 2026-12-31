package com.example.motorsportstats.data.f1.race

import com.example.motorsportstats.data.f1.Driver

const val SECONDS_PER_LAP = 10

/**
 * A race ready to be played. The moment is always told in laps of the leader: 31.5 is the half of lap 31, and
 * [laps] + 1 is the finish. Inside, times are seconds since the first lap, without the waits of the red flags.
 */
class RaceMap(
    val firstLap: Int, // later than 1 if the first ones have no data
    val laps: Int,
    val drivers: List<MapDriver>,
    val circuit: Circuit?,
    val overtakes: List<Overtake>, // only the ones on track
    private val timeAt: Line,
    private val orders: List<Pair<Double, List<MapDriver>>>, // since which time each order is good
    val flags: Map<RaceFlag, List<IntRange>>,
    val gaps: RaceGaps = RaceGaps(emptyMap(), emptyList()),
) {
    fun frameAt(lap: Double): RaceFrame {
        val time = timeAt.at(lap)
        val last = orders.binarySearch { it.first.compareTo(time) }.let { if (it >= 0) it else -it - 2 }
        val order = orders.getOrNull(last)?.second ?: drivers.sortedByDescending { it.progress?.at(time) ?: -1.0 }
        return RaceFrame(
            flag = RaceFlag.entries.find { flag -> flags[flag].orEmpty().any { lap.toInt() in it } },
            rows = order.mapIndexed { index, driver ->
                PositionRow(index + 1, driver, driver.tyreAt(time), driver.isInPits(time), driver.isOut(time))
            },
        )
    }

    fun carsAt(lap: Double): List<Car> {
        val time = timeAt.at(lap)
        val running = drivers.mapNotNull { driver -> driver.progress?.takeIf { time <= it.end }?.let { driver to it.at(time) } }
        val lead = running.maxOfOrNull { it.second } ?: 0.0
        return running.map { (driver, progress) -> Car(driver, progress % 1, driver.isInPits(time), isLapped = lead - progress >= 1) }
    }

    /** The ones that happened [during] the last laps, but not before the moment the user jumped to. */
    fun overtakesAt(lap: Double, during: Double, since: Double = 0.0): List<Overtake> =
        overtakes.filter { it.lap <= lap && it.lap > lap - during && it.lap >= since }
}

/** How far each driver was from the leader, in finishing order, and the places won in the pits. */
class RaceGaps(val byDriver: Map<MapDriver, DriverGaps>, val battles: List<PitBattle>)

/** [seconds] behind the leader at the end of each lap. The laps without data are not there. */
class DriverGaps(val seconds: Map<Int, Double>, val stops: List<Int>, val isOut: Boolean)

/** Two cars that were close, stopped in different laps and changed places. */
data class PitBattle(
    val winner: MapDriver,
    val loser: MapDriver,
    val firstLap: Int,
    val secondLap: Int,
    val isUndercut: Boolean, // the winner stopped first
    val isLongStop: Boolean, // of the loser
    val isSafetyCar: Boolean,
)

/** What the table shows. It only changes when something in the table does. */
data class RaceFrame(val flag: RaceFlag?, val rows: List<PositionRow>)

data class PositionRow(
    val position: Int,
    val driver: MapDriver,
    val tyre: Tyre,
    val inPits: Boolean,
    val isOut: Boolean,
)

/** [fraction] is the part of the lap already done, in time. */
data class Car(val driver: MapDriver, val fraction: Double, val inPits: Boolean, val isLapped: Boolean = false)

data class Overtake(val lap: Double, val driver: MapDriver, val passed: MapDriver, val position: Int)

class MapDriver(
    val code: String,
    val name: String,
    val teamColor: Long?, // ARGB
    private val laps: Int,
    private val stints: List<Stint>,
    private val stops: List<ClosedFloatingPointRange<Double>>,
    internal val progress: Line?, // laps done at each time
) {
    internal fun isInPits(time: Double) = stops.any { time in it }

    // Who finishes does it after the leader, so nobody else stops before. With fewer laps than the result, it is just missing data
    internal fun isOut(time: Double) = if (progress == null) laps == 0 else time > progress.end && progress.at(time) >= laps

    internal fun tyreAt(time: Double): Tyre {
        val lap = (progress?.at(time) ?: 0.0).toInt() + 1
        return (stints.find { lap in it.laps } ?: stints.lastOrNull())?.tyre ?: Tyre.UNKNOWN
    }
}

/** The points of a lap, at the part of the lap when the car goes through them. The top left corner is 0, 0. */
class Circuit(private val fractions: DoubleArray, private val xs: DoubleArray, private val ys: DoubleArray) {
    val width = xs.max()
    val height = ys.max()
    val points get() = xs.zip(ys)
    private val x = Line(fractions, xs)
    private val y = Line(fractions, ys)

    fun at(fraction: Double) = x.at(fraction) to y.at(fraction)

    /** Centered and as big as it can be, on its side if that is bigger. */
    fun fitIn(maxWidth: Double, maxHeight: Double): Circuit {
        val scale = minOf(maxWidth / width, maxHeight / height)
        val turnedScale = minOf(maxWidth / height, maxHeight / width)
        return if (turnedScale > scale) {
            val left = (maxWidth - height * turnedScale) / 2
            val top = (maxHeight - width * turnedScale) / 2
            Circuit(fractions, ys.map { left + (height - it) * turnedScale }.toDoubleArray(), xs.map { top + it * turnedScale }.toDoubleArray())
        } else {
            val left = (maxWidth - width * scale) / 2
            val top = (maxHeight - height * scale) / 2
            Circuit(fractions, xs.map { left + it * scale }.toDoubleArray(), ys.map { top + it * scale }.toDoubleArray())
        }
    }
}

/** Joins the known points with straight lines. [xs] never goes down. Out of them, the closest one. */
class Line(private val xs: DoubleArray, private val ys: DoubleArray) {
    val end get() = xs.last()

    fun at(x: Double): Double {
        val found = xs.binarySearch(x)
        if (found >= 0) return ys[found]
        val next = -found - 1
        if (next == 0) return ys.first()
        if (next == xs.size) return ys.last()
        val part = (x - xs[next - 1]) / (xs[next] - xs[next - 1])
        return ys[next - 1] + (ys[next] - ys[next - 1]) * part
    }
}
