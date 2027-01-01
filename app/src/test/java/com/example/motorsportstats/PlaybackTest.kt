package com.example.motorsportstats

import com.example.motorsportstats.raceMap.Playback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackTest {
    @Test fun `a lap takes ten seconds, or less when it is faster`() {
        val playback = Playback(1, 50)
        playback.advance(5.0)
        assertEquals(1.5, playback.lap, 1e-9)
        assertEquals(0.2, playback.overtakeLaps, 1e-9)
        playback.speed = 8.0
        playback.advance(5.0)
        assertEquals(5.5, playback.lap, 1e-9)
        assertEquals(1.6, playback.overtakeLaps, 1e-9)
    }

    @Test fun `it stops at the finish, and then it starts again`() {
        val playback = Playback(26, 57)
        playback.advance(9999.0)
        assertEquals(58.0, playback.lap, 0.0)
        assertFalse(playback.isPlaying)
        playback.toggle()
        assertEquals(26.0, playback.lap, 0.0)
        assertTrue(playback.isPlaying)
    }

    @Test fun `opened at a lap, it waits there`() {
        val playback = Playback(1, 58).apply { openAt(57) }
        assertEquals(57.0, playback.lap, 0.0)
        assertFalse(playback.isPlaying)
    }

    @Test fun `after a jump nothing is animated for a moment`() {
        val playback = Playback(26, 57)
        playback.jumpTo(3)
        assertEquals(26.0, playback.lap, 0.0)
        playback.jumpTo(40)
        assertEquals(40.0, playback.jump, 0.0)
        assertFalse(playback.isAnimated)
        playback.advance(0.5)
        assertTrue(playback.isAnimated)
        playback.jumpTo(40)
        playback.speed = 0.25 // it waits the same time, not the same part of a lap
        playback.advance(0.5)
        assertTrue(playback.isAnimated)
    }
}
