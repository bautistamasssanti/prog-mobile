package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.Circuit
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Tyre
import com.example.motorsportstats.data.openf1.OpenF1Driver
import com.example.motorsportstats.data.openf1.OpenF1Lap
import com.example.motorsportstats.data.openf1.OpenF1Location
import com.example.motorsportstats.data.openf1.OpenF1Message
import com.example.motorsportstats.data.openf1.OpenF1Overtake
import com.example.motorsportstats.data.openf1.OpenF1Pit
import com.example.motorsportstats.data.openf1.OpenF1Position
import com.example.motorsportstats.data.openf1.OpenF1Stint
import com.example.motorsportstats.functions.fastestLap
import com.example.motorsportstats.functions.getRaceMap
import com.example.motorsportstats.functions.getRaceStory
import com.example.motorsportstats.raceMap.spread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.OffsetDateTime

/** Drivers 1, 2 and 3 start together. Each lap takes them 100, 110 and 120 seconds. */
class RaceMapTest {
    private val total = 5
    private fun at(second: Double) = OffsetDateTime.parse("2024-07-07T14:00:00.500000+00:00").plusNanos((second * 1e9).toLong()).toString()
    private fun result(number: Int, position: String = "$number", laps: Int = total) = Result(
        "$number", "$number", position, "0", Driver(code = "D$number", driverId = "d$number"), Constructor(), "1", "$laps", "", null, null
    )
    private fun lap(driver: Int, number: Int, start: Double, duration: Double?, sectors: List<Double?> = listOf(null, null, null), out: Boolean = false) =
        OpenF1Lap(number, at(start), driver, duration, sectors[0], sectors[1], sectors[2], out)
    private fun laps(driver: Int, duration: Double, numbers: IntRange = 1..total) =
        numbers.map { lap(driver, it, (it - 1) * duration, duration) }

    private val allLaps = laps(1, 100.0) + laps(2, 110.0) + laps(3, 120.0)
    private val startMessage = message(0.0, 1, "SESSION STARTED")
    private fun message(second: Double, lap: Int, text: String, flag: String? = null, category: String = "SessionStatus") =
        OpenF1Message(at(second), lap, category, flag, text)

    private fun map(
        laps: List<OpenF1Lap> = allLaps,
        results: List<Result> = listOf(result(1), result(2), result(3)),
        stints: List<OpenF1Stint> = listOf(OpenF1Stint(1, 1, 1, 2, "SOFT"), OpenF1Stint(1, 2, 3, 5, "HARD")),
        positions: List<OpenF1Position> = emptyList(),
        overtakes: List<OpenF1Overtake> = emptyList(),
        pits: List<OpenF1Pit> = emptyList(),
        messages: List<OpenF1Message> = listOf(startMessage),
        drivers: List<OpenF1Driver> = emptyList(),
        location: List<OpenF1Location> = emptyList(),
    ): RaceMap? = getRaceMap(
        getRaceStory(results, stints, pits, messages)!!, results, laps, positions, overtakes, pits, messages, drivers, location
    )

    private fun RaceMap.car(number: Int, lap: Double) = carsAt(lap).find { it.driver.code == "D$number" }
    private fun RaceMap.fraction(number: Int, lap: Double) = car(number, lap)!!.fraction
    private fun RaceMap.order(lap: Double) = frameAt(lap).rows.joinToString("") { it.driver.code.drop(1) }
    private fun RaceMap.row(number: Int, lap: Double) = frameAt(lap).rows.first { it.driver.code == "D$number" }

    @Test fun `the leader takes the same for every lap, whatever its real time`() {
        val slow = listOf(lap(1, 1, 0.0, 100.0), lap(1, 2, 100.0, 300.0), lap(1, 3, 400.0, 100.0), lap(1, 4, 500.0, 100.0), lap(1, 5, 600.0, 100.0))
        val map = map(slow + laps(2, 200.0, 1..3), listOf(result(1), result(2)))!!
        assertEquals(1 to 5, map.firstLap to map.laps)
        assertEquals(0.5, map.fraction(1, 1.5), 1e-6)
        assertEquals(0.5, map.fraction(1, 2.5), 1e-6) // in the slow lap
        assertEquals(0.25, map.fraction(2, 2.5), 1e-6) // second 250: a quarter of its second lap
        assertEquals(0.0, map.fraction(1, 6.0), 1e-6) // the flag
    }

    @Test fun `the wait of a red flag takes no time`() {
        val laps = listOf(lap(1, 1, 0.0, 100.0), lap(1, 2, 100.0, 1600.0)) + (3..5).map { lap(1, it, 1700.0 + (it - 3) * 100, 100.0) }
        val flags = listOf(startMessage, message(150.0, 2, "RED FLAG", "RED", "Flag"), message(1650.0, 2, "SESSION RESUMED"))
        val map = map(laps, listOf(result(1)), messages = flags)!!
        assertEquals(0.25, map.fraction(1, 2.25), 1e-6)
        assertEquals(0.75, map.fraction(1, 2.75), 1e-6)
        assertEquals(RaceFlag.RED, map.frameAt(2.5).flag)
        assertNull(map.frameAt(3.5).flag)
    }

    @Test fun `it starts in the first lap with most of the cars`() { // Miami 2025
        val map = map(laps(1, 100.0, 3..5) + laps(2, 110.0, 3..5) + laps(3, 120.0, 2..5))!!
        assertEquals(3, map.firstLap)
        assertEquals(0.5, map.fraction(1, 3.5), 1e-6)
        assertNull(map(laps = emptyList()))
    }

    private fun RaceMap.gaps(number: Int) = gaps.byDriver.entries.first { it.key.code == "D$number" }.value

    @Test fun `the gap is how much later each one ends the lap`() {
        val map = map()!!
        assertEquals(mapOf(1 to 0.0, 2 to 0.0, 3 to 0.0, 4 to 0.0, 5 to 0.0), map.gaps(1).seconds)
        assertEquals(20.0, map.gaps(2).seconds.getValue(2), 1e-6)
        assertEquals(100.0, map.gaps(3).seconds.getValue(5), 1e-6)
        assertEquals(listOf(false, false, false), listOf(1, 2, 3).map { map.gaps(it).isOut })
    }

    @Test fun `a lap without data has no gap, and who stops running is out`() {
        val map = map(laps(1, 100.0) + laps(2, 110.0).filter { it.number != 3 && it.number != 4 } + laps(3, 120.0, 1..2), listOf(result(1), result(2), result(3, "R", 2)))!!
        assertEquals(setOf(1, 2, 4, 5), map.gaps(2).seconds.keys) // the start of the fifth ends the fourth
        assertEquals(setOf(1, 2), map.gaps(3).seconds.keys)
        assertEquals(true, map.gaps(3).isOut)
    }

    @Test fun `the wait of a red flag is not a gap, and its laps have none`() { // some end them before the wait and others after it
        val laps = listOf(lap(1, 1, 0.0, 100.0), lap(1, 2, 100.0, 1600.0), lap(1, 3, 1700.0, 100.0), lap(1, 4, 1800.0, 100.0)) +
            listOf(lap(2, 1, 0.0, 103.0), lap(2, 2, 103.0, null), lap(2, 3, 1702.0, 101.0), lap(2, 4, 1803.0, 101.0))
        val flags = listOf(startMessage, message(150.0, 2, "RED FLAG", "RED", "Flag"), message(1650.0, 2, "SESSION RESUMED"))
        val gaps = map(laps, listOf(result(1, laps = 4), result(2, laps = 4)), messages = flags)!!.gaps(2).seconds
        assertEquals(mapOf(1 to 3.0, 4 to 4.0), gaps)
    }

    @Test fun `the labels that touch move apart without leaving the chart`() {
        assertEquals(listOf(0f, 10f, 20f, 50f), spread(listOf(0f, 2f, 5f, 50f), height = 10f, bottom = 90f))
        assertEquals(listOf(70f, 80f, 90f), spread(listOf(85f, 88f, 95f), height = 10f, bottom = 90f))
        assertEquals(emptyList<Float>(), spread(emptyList(), 10f, 90f))
    }

    private fun lapsOf(driver: Int, vararg durations: Double) = durations.mapIndexed { index, duration ->
        lap(driver, index + 1, durations.take(index).sum(), duration)
    }
    private fun pit(driver: Int, lap: Int, lane: Double? = 20.0) = OpenF1Pit(at(lap * 100.0), driver, lap, lane, null)

    // The second one is 2 seconds behind and stops first
    private val undercut = lapsOf(1, 100.0, 100.0, 100.0, 120.0, 100.0) + lapsOf(2, 102.0, 100.0, 120.0, 95.0, 100.0)
    private val undercutPits = listOf(pit(2, 2), pit(1, 3))
    private fun battles(laps: List<OpenF1Lap> = undercut, pits: List<OpenF1Pit> = undercutPits, messages: List<OpenF1Message> = emptyList()) =
        map(laps, listOf(result(1), result(2)), pits = pits, messages = listOf(startMessage) + messages)!!.gaps.battles

    @Test fun `stopping first can win the place`() {
        val battle = battles().single()
        assertEquals(listOf("D2", "D1"), listOf(battle.winner.code, battle.loser.code))
        assertEquals(listOf(2, 3), listOf(battle.firstLap, battle.secondLap))
        assertEquals(listOf(true, false, false), listOf(battle.isUndercut, battle.isLongStop, battle.isSafetyCar))
        assertEquals(listOf(2), map(undercut, listOf(result(1), result(2)), pits = undercutPits)!!.gaps(2).stops)
    }

    @Test fun `stopping later can win it too`() {
        val laps = lapsOf(1, 100.0, 100.0, 125.0, 100.0, 100.0) + lapsOf(2, 102.0, 98.0, 98.0, 120.0, 100.0)
        val battle = battles(laps, listOf(pit(1, 2), pit(2, 3))).single()
        assertEquals(listOf("D2", "D1"), listOf(battle.winner.code, battle.loser.code))
        assertEquals(false, battle.isUndercut)
    }

    @Test fun `no battle if they were far, nobody passed or they did not stop near`() {
        val far = lapsOf(1, 100.0, 100.0, 100.0, 120.0, 100.0) + lapsOf(2, 105.0, 100.0, 118.0, 95.0, 100.0)
        val same = lapsOf(1, 100.0, 100.0, 100.0, 120.0, 100.0) + lapsOf(2, 102.0, 100.0, 120.0, 99.0, 100.0)
        assertEquals(emptyList<Any>(), battles(far))
        assertEquals(emptyList<Any>(), battles(same))
        assertEquals(emptyList<Any>(), battles(pits = listOf(pit(2, 2), pit(1, 2))))
        assertEquals(emptyList<Any>(), battles(pits = listOf(pit(2, 2))))
        assertEquals(emptyList<Any>(), battles(pits = listOf(pit(2, 2), pit(2, 3), pit(1, 3)))) // stops again before the other
    }

    @Test fun `a red flag between the stops is not a battle, and a safety car is told`() {
        val red = listOf(message(250.0, 3, "RED FLAG", "RED", "Flag"), message(260.0, 3, "SESSION RESUMED"))
        assertEquals(emptyList<Any>(), battles(messages = red))
        val virtual = listOf(message(250.0, 3, "VIRTUAL SAFETY CAR DEPLOYED", category = "SafetyCar"), message(290.0, 3, "VIRTUAL SAFETY CAR ENDING", category = "SafetyCar"))
        assertEquals(true, battles(messages = virtual).single().isSafetyCar)
    }

    @Test fun `a long stop is told only if it is of who lost the place`() { // Alonso in Austria 2024
        assertEquals(true, battles(pits = undercutPits.take(1) + pit(1, 3, 34.0) + pit(1, 5)).single().isLongStop)
        assertEquals(false, battles(pits = listOf(pit(2, 2, 34.0), pit(1, 3), pit(1, 5))).single().isLongStop)
    }

    @Test fun `each sector is placed on the same sector of the fastest lap`() {
        val fast = lap(1, 1, 0.0, 90.0, listOf(20.0, 30.0, 40.0))
        val other = lap(2, 1, 0.0, 120.0, listOf(40.0, 40.0, 40.0))
        val map = map(listOf(fast, other) + (2..5).map { lap(1, it, 90.0 + (it - 2) * 100, 100.0) }, listOf(result(1), result(2)))!!
        assertEquals(20.0 / 90, map.fraction(2, 1 + 40.0 / 90), 1e-6)
        assertEquals(35.0 / 90, map.fraction(2, 1 + 60.0 / 90), 1e-6)
    }

    @Test fun `the outline is the fastest lap with its sectors, without coming from the pits`() {
        val sectors = listOf(30.0, 30.0, 30.0)
        val laps = listOf(lap(1, 2, 0.0, 80.0, sectors, out = true), lap(1, 3, 0.0, 85.0), lap(2, 4, 1000.0, 90.0, sectors), lap(1, 5, 0.0, 95.0, sectors))
        assertEquals(4, fastestLap(laps)!!.number)

        val location = listOf(OpenF1Location(at(999.0), 9e9, 9e9), OpenF1Location(at(1000.0), 100.0, 50.0), OpenF1Location(at(1030.0), 0.0, 0.0),
            OpenF1Location(at(1045.0), 300.0, 150.0), OpenF1Location(at(1091.0), 9e9, 9e9))
        val circuit = map(allLaps.filterNot { it.driverNumber == 2 && it.number == 4 } + laps[2], location = location)!!.circuit!!
        assertEquals(200.0 to 100.0, circuit.width to circuit.height)
        assertEquals(0.0 to 100.0, circuit.at(0.0)) // the API goes up, the screen goes down
        assertEquals(100.0 to 50.0, circuit.at(0.25))
        assertNull(map()!!.circuit)
    }

    @Test fun `the circuit turns only if that makes it bigger`() {
        val wide = Circuit(doubleArrayOf(0.0, 0.5), doubleArrayOf(0.0, 200.0), doubleArrayOf(0.0, 100.0))
        wide.fitIn(400.0, 400.0).let { assertEquals(listOf(400.0, 300.0), it.at(0.5).toList()) } // centered
        wide.fitIn(100.0, 200.0).let {
            assertEquals(100.0 to 0.0, it.at(0.0))
            assertEquals(0.0 to 200.0, it.at(0.5))
        }
    }

    @Test fun `the table follows the official positions, or the track without them`() {
        val positions = listOf(OpenF1Position(at(-3000.0), 3, 1), OpenF1Position(at(-3000.0), 1, 2), OpenF1Position(at(-3000.0), 2, 3),
            OpenF1Position(at(150.0), 1, 1), OpenF1Position(at(150.0), 3, 2))
        val map = map(positions = positions)!!
        assertEquals(listOf("312", "132"), listOf(map.order(1.0), map.order(2.6)))
        assertEquals(listOf(1, 2, 3), map.frameAt(2.6).rows.map { it.position })
        assertEquals("123", map()!!.order(2.6))
    }

    @Test fun `each driver has the tyres of its own lap, name and color`() {
        val colors = listOf(OpenF1Driver(9, 1, "D1", "One", "Team", "27F4D2"), OpenF1Driver(9, 2, "D2", "Two", "Team", null))
        val map = map(drivers = colors)!!
        assertEquals(listOf(Tyre.SOFT, Tyre.HARD), listOf(map.row(1, 2.9).tyre, map.row(1, 3.1).tyre))
        assertEquals(Tyre.UNKNOWN, map.row(2, 3.1).tyre)
        assertEquals(listOf(0xFF27F4D2, null, null), map.drivers.map { it.teamColor })
    }

    @Test fun `a car is in the pits until the time of its stop`() {
        val map = map(pits = listOf(OpenF1Pit(at(230.0), 1, 2, 25.0, null)))!!
        assertEquals(listOf(false, true, true, false), listOf(3.04, 3.06, 3.29, 3.31).map { map.row(1, it).inPits })
        assertEquals(true, map.car(1, 3.1)!!.inPits)
    }

    @Test fun `without stops, the lap out of the pits tells them`() { // Australia 2023
        val map = map(allLaps.map { if (it.driverNumber == 1 && it.number in listOf(1, 3)) it.copy(isPitOut = true) else it })!!
        assertEquals(listOf(false, false, true, true, false), listOf(1.1, 2.94, 2.96, 3.19, 3.21).map { map.row(1, it).inPits })
    }

    @Test fun `who retires leaves the map and stays in the table`() {
        val map = map(laps(1, 100.0) + laps(2, 110.0, 1..2) + lap(2, 3, 220.0, null, listOf(30.0, null, null)),
            listOf(result(1), result(2, "R", 2)))!!
        assertEquals(false, map.row(2, 3.1).isOut)
        assertEquals(true, map.row(2, 3.6).isOut)
        assertNull(map.car(2, 3.6))
        // Classified, like Norris in Austria 2024, or disqualified: during the race, like Hulkenberg in Sao Paulo 2024, or after it
        assertEquals(true, map(laps(1, 100.0) + laps(2, 110.0, 1..2), listOf(result(1), result(2, laps = 2)))!!.row(2, 3.6).isOut)
        assertEquals(true, map(laps(1, 100.0) + laps(2, 110.0, 1..2), listOf(result(1), result(2, "D", 2)))!!.row(2, 3.6).isOut)
        assertEquals(false, map(results = listOf(result(1), result(2, "D")))!!.row(2, 6.0).isOut)
        // Without its last laps, or without any
        assertEquals(false, map(laps(1, 100.0) + laps(2, 110.0, 1..2), listOf(result(1), result(2)))!!.row(2, 5.0).isOut)
        assertEquals(true, map(laps(1, 100.0), listOf(result(1), result(2, "R", 0)))!!.row(2, 1.0).isOut)
    }

    private fun overtake(second: Double, driver: Int = 2, passed: Int = 1) = OpenF1Overtake(at(second), driver, passed, 1)

    @Test fun `an overtake on track is told, for a while`() {
        val map = map(overtakes = listOf(overtake(250.0)))!!
        assertEquals("D2" to "D1", map.overtakes.single().let { it.driver.code to it.passed.code })
        assertEquals(1, map.overtakes.single().position)
        assertEquals(listOf(0, 1, 1, 0), listOf(3.49, 3.5, 3.69, 3.71).map { map.overtakesAt(it, during = 0.2).size })
        assertEquals(0, map.overtakesAt(3.6, during = 0.2, since = 3.55).size) // after a jump
    }

    @Test fun `no overtake in the pits, just before or just after`() {
        val stop = listOf(OpenF1Pit(at(230.0), 1, 2, 25.0, null))
        val seconds = listOf(190.0, 210.0, 245.0, 255.0)
        assertEquals(listOf(190.0, 255.0), seconds.filter { map(overtakes = listOf(overtake(it)), pits = stop)!!.overtakes.isNotEmpty() })
        assertEquals(1, map(overtakes = listOf(overtake(210.0, 3, 2)), pits = stop)!!.overtakes.size) // others
        val out = allLaps.map { if (it.driverNumber == 1 && it.number == 3) it.copy(isPitOut = true) else it }
        assertEquals(listOf(160.0, 250.0), listOf(160.0, 175.0, 240.0, 250.0).filter { map(out, overtakes = listOf(overtake(it)))!!.overtakes.isNotEmpty() })
    }

    @Test fun `a first lap that begins long after the start is not one`() { // Leclerc in Australia 2023
        val map = map(laps(1, 100.0) + lap(2, 1, 9000.0, null), listOf(result(1), result(2, "R", 0)))!!
        assertEquals(true, map.row(2, 1.5).isOut)
        assertNull(map.car(2, 1.5))
    }

    @Test fun `a car is lapped when the leader is a whole lap ahead`() {
        val map = map(laps(1, 100.0) + laps(2, 130.0, 1..4), listOf(result(1), result(2, laps = 4)))!!
        assertEquals(listOf(false, true), listOf(5.0, 5.5).map { map.car(2, it)!!.isLapped })
        assertEquals(false, map.car(1, 5.5)!!.isLapped)
    }

    @Test fun `going past who is already out is not an overtake`() { // Norris in Austria 2024
        val laps = laps(1, 100.0) + laps(2, 110.0, 1..2)
        val results = listOf(result(1), result(2, "R", 2))
        assertEquals(listOf(210.0), listOf(210.0, 250.0).filter { map(laps, results, overtakes = listOf(overtake(it, 1, 2)))!!.overtakes.isNotEmpty() })
    }

    @Test fun `no overtake until the first whole lap after a red flag ends`() { // Sao Paulo 2024
        val laps = laps(1, 100.0) + laps(2, 110.0)
        val flags = listOf(startMessage, message(110.0, 2, "RED FLAG", "RED", "Flag"), message(150.0, 2, "SESSION RESUMED"))
        assertEquals(listOf(350.0), listOf(170.0, 250.0, 350.0).filter { map(laps, listOf(result(1), result(2)), overtakes = listOf(overtake(it)), messages = flags)!!.overtakes.isNotEmpty() })
    }

    @Test fun `no overtake in the first lap, in a red flag, or in the lap after it`() {
        assertEquals(0, map(overtakes = listOf(overtake(50.0)))!!.overtakes.size)
        val laps = listOf(lap(1, 1, 0.0, 100.0), lap(1, 2, 100.0, 1000.0)) + (3..5).map { lap(1, it, 1100.0 + (it - 3) * 100, 100.0) } + laps(2, 110.0, 1..1)
        val flags = listOf(startMessage, message(150.0, 2, "RED FLAG", "RED", "Flag"), message(1100.0, 2, "SESSION STARTED"))
        val seconds = listOf(120.0, 600.0, 1150.0, 1250.0)
        assertEquals(listOf(120.0, 1250.0), seconds.filter {
            map(laps, listOf(result(1), result(2)), overtakes = listOf(overtake(it)), messages = flags)!!.overtakes.isNotEmpty()
        })
    }
}
