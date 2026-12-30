package com.example.motorsportstats

import com.example.motorsportstats.components.sessionResults.previewResult
import com.example.motorsportstats.functions.placesGained
import com.example.motorsportstats.functions.retirementReason
import com.example.motorsportstats.functions.startedFromPitLane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RaceResultFactsTest {
    private fun result(grid: String, position: String, status: String = "Finished") =
        previewResult.copy(grid = grid, positionText = position, status = status)

    @Test fun `places are counted only for who was classified`() {
        assertEquals(3, placesGained(result("4", "1")))
        assertEquals(-2, placesGained(result("1", "3")))
        assertEquals(0, placesGained(result("5", "5")))
        assertNull(placesGained(result("4", "R")))
        assertNull(placesGained(result("0", "12")))
        assertNull(placesGained(result("", "12")))
    }

    @Test fun `grid 0 is the pit lane`() {
        assertEquals(listOf(true, false, false), listOf("0", "20", "").map { startedFromPitLane(result(it, "12")) })
    }

    @Test fun `only a real reason is shown`() {
        assertEquals("Engine", retirementReason(result("4", "R", "Engine")))
        assertEquals("Gearbox", retirementReason(result("4", "9", "Gearbox"))) // classified without finishing
        for (status in listOf("Finished", "Lapped", "+1 Lap", "+4 Laps", "Retired", "Disqualified", "Withdrew", ""))
            assertNull(status, retirementReason(result("4", "R", status)))
    }
}
