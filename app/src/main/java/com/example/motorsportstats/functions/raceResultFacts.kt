package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.race.Result

private val noReason = setOf("", "Finished", "Lapped", "Retired", "Disqualified", "Withdrew")

fun startedFromPitLane(result: Result) = result.grid == "0"

/** Negative if places were lost, null if the driver was not classified or did not start from the grid. */
fun placesGained(result: Result): Int? {
    val start = result.grid.toIntOrNull()?.takeIf { it > 0 } ?: return null
    val end = result.positionText.toIntOrNull() ?: return null
    return start - end
}

/** Why the driver did not finish. Recent seasons only say "Retired", which DNF already tells. */
fun retirementReason(result: Result): String? =
    result.status.takeUnless { it in noReason || it.startsWith("+") }
