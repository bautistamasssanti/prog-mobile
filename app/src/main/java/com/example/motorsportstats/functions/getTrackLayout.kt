package com.example.motorsportstats.functions

/** One of the shapes a circuit had. The [years] are pairs of first and last, and [race] is for the only one used in a single race. */
data class TrackLayout(
    val years: List<List<Int>>,
    val isCurrent: Boolean,
    val path: String,
    val race: String? = null,
    val turns: Int? = null, // null until its first race
    val isClockwise: Boolean = true,
)

/** What is drawn. Without [years] nobody knows if it is the one of that season. */
data class Track(val path: String, val years: String?)

/** The layout of that race, or the newest one if the season is not in the file yet. */
fun getTrack(layouts: List<TrackLayout>, season: Int, round: Int, since: String): Track? {
    val used = layouts.usedIn(season, round)
    return if (used != null) Track(used.path, used.yearsText(since)) else layouts.newest()?.let { Track(it.path, years = null) }
}

fun List<TrackLayout>.usedIn(season: Int, round: Int): TrackLayout? =
    find { it.race == "$season-$round" } ?: find { layout -> layout.race == null && layout.years.any { (first, last) -> season in first..last } }

fun List<TrackLayout>.newest(): TrackLayout? = filter { it.race == null }.maxByOrNull { it.years.last().last() }

fun TrackLayout.yearsText(since: String) = years.joinToString { range ->
    val (first, last) = range
    if (isCurrent && range == years.last()) "$since $first" else if (first == last) "$first" else "$first–$last"
}
