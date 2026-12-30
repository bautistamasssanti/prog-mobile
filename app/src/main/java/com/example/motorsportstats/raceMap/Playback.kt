package com.example.motorsportstats.raceMap

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.motorsportstats.data.f1.race.SECONDS_PER_LAP

val speeds = listOf(1, 2, 4, 8)
private const val OVERTAKE_SECONDS = 2.0

/** The clock of the race: the map, the table and the controls read the same [lap]. */
class Playback(private val firstLap: Int, private val laps: Int) {
    var lap by mutableDoubleStateOf(firstLap.toDouble())
        private set
    var isPlaying by mutableStateOf(true)
    var speed by mutableIntStateOf(speeds.first())

    /** Where the user jumped to. What happened before is not told. */
    var jump by mutableDoubleStateOf(firstLap.toDouble())
        private set

    /** After a jump everything goes straight to its place. */
    val isAnimated get() = lap - jump > 0.03
    val overtakeLaps get() = OVERTAKE_SECONDS * speed / SECONDS_PER_LAP
    private val finish = laps + 1.0

    fun advance(seconds: Double) {
        lap = (lap + seconds * speed / SECONDS_PER_LAP).coerceAtMost(finish)
        if (lap == finish) isPlaying = false
    }

    fun jumpTo(target: Int) {
        lap = target.coerceIn(firstLap, laps).toDouble()
        jump = lap
    }

    fun toggle() {
        if (!isPlaying && lap == finish) jumpTo(firstLap)
        isPlaying = !isPlaying
    }
}
