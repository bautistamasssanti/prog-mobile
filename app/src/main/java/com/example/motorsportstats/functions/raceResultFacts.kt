package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.race.Result

private val noReason = setOf("", "Finished", "Lapped", "Retired", "Disqualified", "Withdrew")

/** Who did not start has grid 0 too, but no laps. */
fun startedFromPitLane(result: Result) = result.grid == "0" && result.laps != "0"

/** Negative if places were lost, null if the driver did not race or did not start from the grid. */
fun placesGained(result: Result): Int? {
    val start = result.grid.toIntOrNull()?.takeIf { it > 0 } ?: return null
    val raced = result.positionText == "R" || result.positionText.toIntOrNull() != null
    // The retired ones have a position too, by the laps they completed
    return if (raced) result.position.toIntOrNull()?.let { start - it } else null
}

/** Why the driver did not finish. Recent seasons only say "Retired", which DNF already tells. */
fun retirementReason(result: Result): String? =
    result.status.takeUnless { it in noReason || it.startsWith("+") }
