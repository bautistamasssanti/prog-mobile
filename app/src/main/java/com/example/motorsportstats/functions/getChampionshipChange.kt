package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.season.FastestLapPoint
import com.example.motorsportstats.data.f1.season.pointsSystemOf
import com.example.motorsportstats.data.f1.season.sprintScale
import kotlin.math.abs

private const val TOP = 10

/** A driver or a team in an official table. */
data class Ranked(val id: String, val name: String, val place: Int, val points: Double)

data class PlaceChange(val name: String, val from: Int, val to: Int)

/** What a race did to a championship. */
data class ChampionshipChange(
    val leader: Ranked,
    val second: Ranked?,
    val leadBefore: Double?, // of the same two. Null if it was another pair, or there was no race before
    val hasNewLeader: Boolean,
    val isDecided: Boolean, // in this race, not before
    val isSwing: Boolean, // the lead moved as much as a second place is worth
    val moves: List<PlaceChange>,
) {
    val lead get() = leader.points - (second?.points ?: 0.0)
}

/**
 * From the official tables [before] and [after] a race, with the races and sprints that are left after it.
 * [toTitle] are the races from this one to the one that decided it, or less than 0 after it. If it is not known yet, the points
 * that are left tell it. That would not be right until 1990, when some results were dropped, but all of those are known.
 */
fun getChampionshipChange(
    before: List<Ranked>, after: List<Ranked>, year: Int, isTeams: Boolean, races: Int, sprints: Int, hadSprint: Boolean,
    toTitle: Int? = null,
): ChampionshipChange? {
    val (first, second) = after.sortedBy { it.place }.let { (it.firstOrNull() ?: return null) to it.getOrNull(1) }
    val old = before.associateBy { it.id }
    val oldOrder = before.sortedBy { it.place }
    val oldLead = oldOrder.firstOrNull()?.let { it.points - (oldOrder.getOrNull(1)?.points ?: 0.0) }
    val isSamePair = second != null && oldOrder.take(2).map { it.id } == listOf(first.id, second.id)
    val lead = first.points - (second?.points ?: 0.0)

    // ponytail: with exactly the points that are left, the wins could already decide it. It is told one race later
    val wasOpen = if (toTitle != null) toTitle >= 0
    else oldLead == null || oldLead <= pointsLeft(year, isTeams, races + 1, sprints + if (hadSprint) 1 else 0)
    val isClosed = if (toTitle != null) toTitle <= 0 else races == 0 || lead > pointsLeft(year, isTeams, races, sprints)
    return ChampionshipChange(
        leader = first,
        second = second,
        leadBefore = oldLead?.takeIf { isSamePair },
        hasNewLeader = oldOrder.isNotEmpty() && oldOrder.first().id != first.id,
        isDecided = wasOpen && isClosed,
        isSwing = isSamePair && wasOpen && abs(lead - oldLead!!) >= pointsSystemOf(year, isTeams).scale[1],
        moves = after.sortedBy { it.place }.mapNotNull { now ->
            old[now.id]?.takeIf { it.place != now.place && (isTeams || minOf(it.place, now.place) <= TOP) }?.let { PlaceChange(now.name, it.place, now.place) }
        },
    )
}

/** The most that one can still score. */
private fun pointsLeft(year: Int, isTeams: Boolean, races: Int, sprints: Int): Int {
    val system = pointsSystemOf(year, isTeams)
    val cars = if (isTeams && !system.onlyBestCar) 2 else 1
    val race = system.scale.take(cars).sum()
    val fastestLap = if (system.fastestLap == FastestLapPoint.NO) 0 else 1
    val double = if (system.isLastDouble && races > 0) race else 0
    return races * (race + fastestLap) + double + sprints * sprintScale(year).take(cars).sum()
}
