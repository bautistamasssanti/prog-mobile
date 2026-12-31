package com.example.motorsportstats.data.f1.race

import kotlin.math.floor

private const val THIN_BAR = 0.25
private const val WIDE_BAR = 0.5
private const val MOST_BARS = 14

/** The numbers of a race, ready to be shown and compared. */
class RaceAnalysis(
    val laps: Int,
    val firstLap: Int, // later than 1 if the first ones have no data
    val drivers: List<AnalyzedDriver>, // the best pace first. The ones with too few laps, at the end
    val leaders: List<Pair<AnalyzedDriver, IntRange>>,
    val starts: List<RaceStart>, // empty if the first lap is not known
    val qualifying: List<QualifyingLap>, // in classification order, without who has no time
)

/** [lapGaps] are the seconds to the middle of the field in each lap that counts, and [pace] is their average. */
class AnalyzedDriver(
    val code: String,
    val name: String,
    val teamColor: Long?, // ARGB
    val lapGaps: Map<Int, Double>,
    val pace: Double?, // null with too few laps
)

/** The [grid] is null from the pit lane, and the [place] is null for who did not end the first lap. */
class RaceStart(val driver: AnalyzedDriver, val grid: Int?, val place: Int?) {
    val change get() = if (grid == null || place == null) 0 else grid - place
}

/** [part] is the last one the driver ran, like Q3. */
class QualifyingLap(val code: String, val part: String, val seconds: Double, val sectors: List<Double>)

/** How many laps of each one are in each bar. The first bar begins in [start], and all are as wide as [size]. */
class PaceComparison(
    val start: Double,
    val size: Double,
    val first: List<Int>,
    val second: List<Int>,
    val fasterLaps: Int, // of the first one
    val commonLaps: Int,
)

fun compare(first: AnalyzedDriver, second: AnalyzedDriver): PaceComparison {
    val all = first.lapGaps.values + second.lapGaps.values
    fun bar(gap: Double, size: Double) = floor(gap / size).toInt()
    fun bars(size: Double) = if (all.isEmpty()) IntRange.EMPTY else bar(all.min(), size)..bar(all.max(), size)
    val size = if (bars(THIN_BAR).count() > MOST_BARS) WIDE_BAR else THIN_BAR
    val common = first.lapGaps.keys intersect second.lapGaps.keys
    return PaceComparison(
        start = bars(size).first * size,
        size = size,
        first = bars(size).map { bar -> first.lapGaps.values.count { bar(it, size) == bar } },
        second = bars(size).map { bar -> second.lapGaps.values.count { bar(it, size) == bar } },
        fasterLaps = common.count { first.lapGaps.getValue(it) < second.lapGaps.getValue(it) },
        commonLaps = common.size,
    )
}
