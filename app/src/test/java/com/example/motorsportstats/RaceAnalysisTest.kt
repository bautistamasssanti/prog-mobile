package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.AnalyzedDriver
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.compare
import com.example.motorsportstats.data.openf1.OpenF1Driver
import com.example.motorsportstats.data.openf1.OpenF1Lap
import com.example.motorsportstats.data.openf1.OpenF1Message
import com.example.motorsportstats.data.openf1.OpenF1Pit
import com.example.motorsportstats.data.openf1.OpenF1Stint
import com.example.motorsportstats.functions.getRaceAnalysis
import com.example.motorsportstats.functions.getRaceStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.OffsetDateTime

/** Nine drivers. The fifth is the middle of the field, and each one is 0.1 seconds per lap slower than the previous. */
class RaceAnalysisTest {
    private val total = 20
    private fun at(second: Double) = OffsetDateTime.parse("2024-07-07T14:00:00.500000+00:00").plusNanos((second * 1e9).toLong()).toString()
    private fun result(number: Int, grid: Int = number, laps: Int = total) = Result(
        "$number", "$number", if (laps < total) "R" else "$number", "0", Driver(code = "D$number", driverId = "d$number"), Constructor(), "$grid", "$laps", "", null, null
    )
    private fun message(lap: Int, text: String, flag: String? = null, category: String = "SafetyCar") =
        OpenF1Message(at(lap * 90.0), lap, category, flag, text)

    /** [extra] is what a driver loses in a lap, or null if it did not run it. */
    private fun laps(out: Set<Pair<Int, Int>> = emptySet(), extra: (driver: Int, lap: Int) -> Double? = { _, _ -> 0.0 }) = (1..9).flatMap { driver ->
        var start = 0.0
        (1..total).mapNotNull { lap ->
            val duration = 90 + (driver - 5) * 0.1 + (extra(driver, lap) ?: return@mapNotNull null)
            OpenF1Lap(lap, at(start), driver, duration, isPitOut = driver to lap in out).also { start += duration }
        }
    }

    private fun analysis(
        laps: List<OpenF1Lap> = laps(),
        results: List<Result> = (1..9).map { result(it) },
        pits: List<OpenF1Pit> = emptyList(),
        messages: List<OpenF1Message> = emptyList(),
        qualifying: List<QualifyingResult> = emptyList(),
        qualifyingLaps: List<OpenF1Lap> = emptyList(),
    ): RaceAnalysis? = getRaceAnalysis(
        getRaceStory(results, listOf(OpenF1Stint(1, 1, 1, total, "HARD")), pits, messages)!!, results, laps, pits,
        listOf(OpenF1Driver(1, 1, "D1", "One", "Team", "27F4D2")), qualifying, qualifyingLaps
    )

    private fun RaceAnalysis.driver(number: Int): AnalyzedDriver = drivers.first { it.code == "D$number" }

    @Test fun `the pace is against the middle of the field in the same lap`() {
        val analysis = analysis(laps { _, lap -> 3 - lap * 0.1 })!! // with less fuel everyone is faster
        assertEquals((1..9).map { "D$it" }, analysis.drivers.map { it.code })
        assertEquals(-0.4, analysis.driver(1).pace!!, 1e-6)
        assertEquals(0.4, analysis.driver(9).pace!!, 1e-6)
        assertEquals(0xFF27F4D2, analysis.driver(1).teamColor)
        assertNull(analysis(laps = emptyList()))
    }

    @Test fun `the first lap, the pits and the safety car do not count`() {
        val laps = laps(out = setOf(2 to 8)) // without the stop, only the lap out tells it
        val safetyCar = listOf(message(11, "SAFETY CAR DEPLOYED"), message(13, "SAFETY CAR IN THIS LAP"))
        val analysis = analysis(laps, pits = listOf(OpenF1Pit(at(450.0), 1, 5, 20.0, null)), messages = safetyCar)!!
        assertEquals((2..20) - (11..14).toSet() - setOf(5, 6), analysis.driver(1).lapGaps.keys.sorted())
        assertEquals((2..20) - (11..14).toSet() - 8, analysis.driver(2).lapGaps.keys.sorted())
    }

    @Test fun `a slow lap without a flag does not count, but the rain does`() {
        val slow = analysis(laps { _, lap -> if (lap == 10) 15.0 else 0.0 })!!
        assertEquals((2..20) - 10, slow.driver(1).lapGaps.keys.sorted())
        val rain = analysis(laps { _, lap -> if (lap > 10) 11.0 else 0.0 })!!
        assertEquals((2..20).toList(), rain.driver(1).lapGaps.keys.sorted())
    }

    @Test fun `a mistake only takes that lap from that driver`() {
        val analysis = analysis(laps { driver, lap -> if (driver == 3 && lap == 7) 6.0 else 0.0 })!!
        assertEquals((2..20) - 7, analysis.driver(3).lapGaps.keys.sorted())
        assertEquals((2..20).toList(), analysis.driver(4).lapGaps.keys.sorted())
    }

    @Test fun `with few cars there is no middle, and with few laps there is no pace`() {
        val few = analysis(laps { driver, lap -> 0.0.takeIf { driver > 2 || lap <= 15 } })!!
        assertEquals((2..15).toList(), few.driver(5).lapGaps.keys.sorted())
        val retired = analysis(laps { driver, lap -> 0.0.takeIf { driver != 1 || lap <= 6 } }, (1..9).map { result(it, laps = if (it == 1) 6 else total) })!!
        assertNull(retired.driver(1).pace)
        assertEquals("D1", retired.drivers.last().code)
        assertEquals(5, retired.driver(1).lapGaps.size)
    }

    private fun driver(vararg gaps: Double) = AnalyzedDriver("", "", null, gaps.withIndex().associate { it.index + 2 to it.value }, null)

    @Test fun `two drivers are compared in the laps of both`() {
        val comparison = compare(driver(-0.3, -0.3, 0.1, 0.4), driver(-0.2, -0.4, 0.2))
        assertEquals(listOf(2, 3), listOf(comparison.fasterLaps, comparison.commonLaps))
        assertEquals(listOf(-0.5, 0.25), listOf(comparison.start, comparison.size))
        assertEquals(listOf(2, 0, 1, 1), comparison.first) // from -0.5, -0.25, 0 and 0.25
        assertEquals(listOf(1, 1, 1, 0), comparison.second)
    }

    @Test fun `the bars are wider if they would be too many`() {
        val comparison = compare(driver(-2.0), driver(2.0))
        assertEquals(0.5, comparison.size, 0.0)
        assertEquals(9, comparison.first.size)
        assertEquals(1, comparison.second.last())
        assertEquals(0, compare(driver(), driver()).first.size)
    }

    @Test fun `who led each lap`() {
        val analysis = analysis(laps { driver, lap -> if (driver == 1 && lap == 11) 5.0 else 0.0 })!!
        assertEquals(listOf("D1" to 1..10, "D2" to 11..20), analysis.leaders.map { it.first.code to it.second })
    }

    @Test fun `places of the first lap`() {
        val results = listOf(result(1, grid = 3), result(2), result(3, grid = 1)) + (4..7).map { result(it) } + result(8, grid = 0) + result(9, laps = 0)
        val starts = analysis(laps { driver, _ -> 0.0.takeIf { driver != 9 } }, results)!!.starts
        assertEquals(listOf("D1" to 2, "D3" to -2), starts.filter { it.change != 0 }.map { it.driver.code to it.change })
        assertEquals(listOf(null, 8), starts.first { it.driver.code == "D8" }.let { listOf(it.grid, it.place) }) // from the pit lane
        assertEquals(listOf(9, null), starts.first { it.driver.code == "D9" }.let { listOf(it.grid, it.place) }) // did not end it
    }

    @Test fun `no places without the first lap or if it had a red flag`() {
        val late = analysis(laps { _, lap -> 0.0.takeIf { lap > 5 } })!!
        assertEquals(6, late.firstLap)
        assertEquals(0, late.starts.size)
        assertEquals(6..20, late.leaders.single().second)
        val red = listOf(message(1, "RED FLAG", "RED", "Flag"), message(1, "SESSION RESUMED", category = "SessionStatus"))
        assertEquals(0, analysis(messages = red)!!.starts.size)
    }

    private fun qualifyingLap(driver: Int, vararg sectors: Double) = OpenF1Lap(1, null, driver, sectors.sum(), sectors[0], sectors[1], sectors[2])

    @Test fun `the qualifying lap is the official one, not a deleted one that was faster`() {
        val qualifying = analysis(
            qualifying = listOf(
                QualifyingResult("1", "1", Driver(code = "D1"), Constructor(), "1:05.000", "1:04.500", "1:04.314"),
                QualifyingResult("2", "2", Driver(code = "D2"), Constructor(), "1:05.100", "1:04.800", ""),
                QualifyingResult("3", "3", Driver(code = "D3"), Constructor(), "", null, null),
                QualifyingResult("4", "4", Driver(code = "D4"), Constructor(), "59.900", null, null),
            ),
            qualifyingLaps = listOf(
                qualifyingLap(1, 16.0, 28.0, 19.0), qualifyingLap(1, 16.254, 28.791, 19.269), qualifyingLap(2, 16.2, 29.1, 19.5),
                qualifyingLap(3, 17.0, 29.0, 20.0), qualifyingLap(4, 15.0, 25.0, 19.9),
            ),
        )!!.qualifying
        assertEquals(listOf("D1", "D2", "D4"), qualifying.map { it.code })
        assertEquals(listOf("Q3", "Q2", "Q1"), qualifying.map { it.part })
        assertEquals(listOf(16.254, 28.791, 19.269), qualifying[0].sectors)
        assertEquals(64.314, qualifying[0].seconds, 1e-9)
    }
}
