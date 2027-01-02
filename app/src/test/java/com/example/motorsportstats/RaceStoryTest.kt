package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Stint
import com.example.motorsportstats.data.f1.race.Tyre
import com.example.motorsportstats.data.f1.race.TyreChange
import com.example.motorsportstats.data.openf1.OpenF1Lap
import com.example.motorsportstats.data.openf1.OpenF1Message
import com.example.motorsportstats.data.openf1.OpenF1Pit
import com.example.motorsportstats.data.openf1.OpenF1Stint
import com.example.motorsportstats.data.openf1.OpenF1Weather
import com.example.motorsportstats.functions.getRaceStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A race of 10 laps where each one takes a minute, from 14:01 to 14:11. */
class RaceStoryTest {
    private fun at(minute: Int, second: Int = 0) = "2024-07-07T14:%02d:%02d.500000+00:00".format(minute, second)
    private fun result(number: Int, laps: Int, position: String = "$number") = Result(
        "$number", "$number", position, "0", Driver(driverId = "d$number", code = "D$number"), Constructor(), "1", "$laps", "", null, null
    )
    private fun message(minute: Int, lap: Int?, text: String, category: String = "SafetyCar", flag: String? = null) =
        OpenF1Message(at(minute), lap, category, flag, text)
    private fun weather(minute: Int, rain: Int, track: Double = 30.0) = OpenF1Weather(at(minute, 30), track, track - 10, rain.toDouble())

    private fun pit(driver: Int, lap: Int, lane: Double, stop: Double? = null) = OpenF1Pit(null, driver, lap, lane, stop)

    private val start = message(1, 1, "SESSION STARTED", "SessionStatus")
    private val finish = message(11, 10, "CHEQUERED FLAG", "Flag", "CHEQUERED")
    private val redFlag = message(5, 5, "RED FLAG", "Flag", "RED")
    private val stints = listOf(OpenF1Stint(1, 1, 1, 10, "HARD"))
    private val results = listOf(result(1, 10))

    private fun flags(vararg messages: OpenF1Message) =
        getRaceStory(results, stints, messages = listOf(start, *messages, finish))!!.flags

    @Test fun `each driver has the tyres and the stops, in finishing order`() {
        val story = getRaceStory(
            results = listOf(result(4, 10, "1"), result(1, 9, "2"), result(7, 3, "R"), result(9, 0, "W")),
            stints = listOf(
                OpenF1Stint(1, 2, 5, 10, "INTERMEDIATE"), OpenF1Stint(1, 1, 1, 4, "MEDIUM"),
                OpenF1Stint(4, 1, 1, 10, null), OpenF1Stint(7, 1, 1, 4, "SOFT"), OpenF1Stint(9, 1, 1, 1, "SOFT"),
            ),
            pits = listOf(pit(1, 4, 28.3, 2.4), pit(7, 4, 20.0)),
        )!!
        assertEquals(10, story.laps)
        assertEquals(listOf("D4", "D1", "D7"), story.drivers.map { it.driver.code }) // 9 did not start
        assertEquals(listOf(Stint(Tyre.UNKNOWN, 1..10)), story.drivers[0].stints)
        assertEquals(listOf(Stint(Tyre.MEDIUM, 1..4), Stint(Tyre.INTERMEDIATE, 5..9)), story.drivers[1].stints)
        assertEquals(listOf(TyreChange(4, Tyre.MEDIUM, Tyre.INTERMEDIATE, 2.4, 28.3)), story.drivers[1].stops)
        assertEquals(listOf(Stint(Tyre.SOFT, 1..3)), story.drivers[2].stints)
        assertEquals(listOf(false, false, true), story.drivers.map { it.isRetired })
    }

    @Test fun `stops one lap later than the tyres, or without data`() {
        val changes = listOf(OpenF1Stint(1, 1, 1, 0, "SOFT"), OpenF1Stint(1, 2, 1, 6, "HARD"), OpenF1Stint(1, 3, 7, 10, "SOFT"))
        val monaco = getRaceStory(results, changes, listOf(pit(1, 1, 25.0), pit(1, 7, 22.0)))!!.drivers.single()
        assertEquals(listOf(1 to 25.0, 7 to 22.0), monaco.stops.map { it.lap to it.pitLaneSeconds })
        assertEquals(listOf(Stint(Tyre.SOFT, 1..1), Stint(Tyre.HARD, 2..7), Stint(Tyre.SOFT, 8..10)), monaco.stints)
        val australia = getRaceStory(results, changes)!!.drivers.single()
        assertEquals(listOf(1 to null, 6 to null), australia.stops.map { it.lap to it.pitLaneSeconds })
    }

    @Test fun `if no stop matches the tyres, their laps are the ones of the stops`() {
        val changes = listOf(OpenF1Stint(1, 1, 1, 9, "MEDIUM"), OpenF1Stint(1, 2, 10, 10, "HARD")) // Miami 2025
        val miami = getRaceStory(results, changes, listOf(pit(1, 5, 22.1)))!!.drivers.single()
        assertEquals(listOf(Stint(Tyre.MEDIUM, 1..5), Stint(Tyre.HARD, 6..10)), miami.stints)
        assertEquals(listOf(TyreChange(5, Tyre.MEDIUM, Tyre.HARD, null, 22.1)), miami.stops)
        // Spa 2025: tyres changed in a red flag without a stop, and a later stop without a change
        val spa = getRaceStory(
            results, listOf(OpenF1Stint(1, 1, 1, 1, "WET"), OpenF1Stint(1, 2, 2, 5, "INTERMEDIATE"), OpenF1Stint(1, 3, 6, 10, "HARD")),
            listOf(pit(1, 5, 22.1), pit(1, 8, 15.0)),
        )!!.drivers.single()
        assertEquals(listOf(1 to null, 5 to 22.1), spa.stops.map { it.lap to it.pitLaneSeconds })
        // With one more stop, like a penalty, only the one of the change counts
        val penalty = getRaceStory(results, changes, listOf(pit(1, 5, 15.0), pit(1, 9, 22.1)))!!.drivers.single()
        assertEquals(listOf(TyreChange(9, Tyre.MEDIUM, Tyre.HARD, null, 22.1)), penalty.stops)
    }

    @Test fun `the wait of a red flag is not the time of a stop`() {
        val changes = listOf(OpenF1Stint(1, 1, 1, 4, "SOFT"), OpenF1Stint(1, 2, 5, 8, "HARD"), OpenF1Stint(1, 3, 9, 10, "SOFT"))
        val stops = getRaceStory(
            results, changes, listOf(pit(1, 4, 2461.6), pit(1, 8, 300.0)),
            listOf(start, redFlag, message(8, 6, "SESSION STARTED", "SessionStatus"), finish),
        )!!.drivers.single().stops
        assertEquals(TyreChange(4, Tyre.SOFT, Tyre.HARD, underRedFlag = true), stops[0])
        assertEquals(TyreChange(8, Tyre.HARD, Tyre.SOFT, null, 300.0), stops[1]) // a long repair
    }

    @Test fun `a change next to a red flag and without a stop was made in the wait`() { // Spa 2025
        val changes = listOf(OpenF1Stint(1, 1, 1, 5, "SOFT"), OpenF1Stint(1, 2, 6, 8, "HARD"), OpenF1Stint(1, 3, 9, 10, "SOFT"))
        val restart = message(8, 6, "SESSION STARTED", "SessionStatus")
        fun stops(vararg pits: OpenF1Pit) =
            getRaceStory(results, changes, pits.toList(), listOf(start, redFlag, restart, finish))!!.drivers.single().stops
        assertEquals(listOf(true, false), stops().map { it.underRedFlag })
        // A normal stop just before the red flag keeps its times
        assertEquals(TyreChange(5, Tyre.SOFT, Tyre.HARD, 2.4, 22.1), stops(pit(1, 5, 22.1, 2.4)).first())
    }

    @Test fun `safety cars start and end, and the last one can reach the end`() {
        assertEquals(
            mapOf(RaceFlag.VIRTUAL_SAFETY_CAR to listOf(2..2), RaceFlag.SAFETY_CAR to listOf(4..6, 9..10)),
            flags(
                message(2, 2, "VIRTUAL SAFETY CAR DEPLOYED"), message(3, 2, "VIRTUAL SAFETY CAR ENDING"),
                message(4, 4, "SAFETY CAR DEPLOYED"), message(6, 6, "SAFETY CAR IN THIS LAP"),
                message(9, 9, "SAFETY CAR DEPLOYED"),
            )
        )
        assertEquals(emptyMap<Any, Any>(), flags(message(2, null, "SAFETY CAR DEPLOYED")))
    }

    @Test fun `in 2026 the virtual safety car has a short name`() =
        assertEquals(mapOf(RaceFlag.VIRTUAL_SAFETY_CAR to listOf(2..3)), flags(message(2, 2, "VSC DEPLOYED"), message(3, 3, "VSC ENDING")))

    @Test fun `a red flag ends the safety car and lasts until the restart`() {
        val restart = message(8, 6, "SESSION STARTED", "SessionStatus")
        assertEquals(
            mapOf(RaceFlag.SAFETY_CAR to listOf(4..4), RaceFlag.RED to listOf(5..5)),
            flags(message(4, 4, "SAFETY CAR DEPLOYED"), redFlag, restart)
        )
        assertEquals(mapOf(RaceFlag.RED to listOf(5..5)), flags(message(5, 5, "VIRTUAL SAFETY CAR DEPLOYED"), redFlag, restart))
        assertEquals(mapOf(RaceFlag.RED to listOf(5..10)), flags(redFlag)) // never resumed
        val afterwards = getRaceStory(results, stints, messages = listOf(start, finish, redFlag.copy(date = at(12))))!!
        assertEquals(emptyMap<Any, Any>(), afterwards.flags)
    }

    @Test fun `rain and temperatures are only the ones of the race`() {
        val laps = (1..10).map { OpenF1Lap(it, at(it)) }
        val samples = listOf(weather(0, 1, 60.0), weather(3, 1, 28.0), weather(4, 1), weather(5, 0, 35.0), weather(8, 1), weather(11, 1, 5.0))
        val story = getRaceStory(results, stints, messages = listOf(start, finish), weather = samples, winnerLaps = laps)!!
        assertEquals(listOf(3..4, 8..8), story.rain)
        assertEquals(28.0..35.0, story.weather!!.track)
        assertEquals(18.0..25.0, story.weather!!.air)
        // Like Miami 2025, that lacks laps 2 to 25
        val gaps = getRaceStory(results, stints, messages = listOf(start, finish), weather = samples, winnerLaps = laps.filter { it.number in listOf(1, 7) })!!
        assertEquals(story.rain, gaps.rain)
    }

    @Test fun `without the extra data the tyres are still there, and without tyres there is nothing`() {
        val story = getRaceStory(results, stints, weather = listOf(weather(3, 1)))!!
        assertEquals(listOf(Stint(Tyre.HARD, 1..10)), story.drivers.single().stints)
        assertNull(story.weather)
        assertEquals(emptyList<IntRange>(), story.rain)
        assertNull(getRaceStory(results, emptyList()))
        assertNull(getRaceStory(emptyList(), stints))
    }
}
