package com.example.motorsportstats

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.data.f1.race.KeyMoment
import com.example.motorsportstats.data.f1.race.Line
import com.example.motorsportstats.data.f1.race.MapDriver
import com.example.motorsportstats.data.f1.race.Overtake
import com.example.motorsportstats.data.f1.race.RaceFact
import com.example.motorsportstats.data.f1.race.RaceFlag
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.data.f1.race.RaceReport
import com.example.motorsportstats.data.f1.race.ReportNumber
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Time
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.functions.ChampionshipChange
import com.example.motorsportstats.functions.PlaceChange
import com.example.motorsportstats.functions.Ranked
import com.example.motorsportstats.functions.getRaceReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RaceReportTest {
    private val weekend = RaceWeekend(season = "2024", round = "5", raceName = "Test Grand Prix", date = "2024-05-26", Circuit = Circuit(Location = Location(locality = "Lusail")))

    private fun car(name: String, place: String, grid: Int, team: String = name, gap: String? = null, laps: Int = 20, given: String = name) = Result(
        number = "1", position = place.toIntOrNull()?.toString() ?: "20", positionText = place, points = "0",
        Driver = Driver(driverId = "$given$name", code = name.take(3).uppercase(), givenName = given, familyName = name),
        Constructor = Constructor(constructorId = team, name = team), grid = "$grid", laps = "$laps", status = "", Time = gap?.let { Time(null, it) }, FastestLap = null,
    )

    private val usual = listOf(car("Ann", "1", 2, gap = "1:30:00.000"), car("Bob", "2", 1, gap = "+5.5"), car("Cid", "3", 3, gap = "+9.1"))
    private val wonLastMonth = listOf(LocalDate.parse("2024-04-20"))

    private val people = listOf("Ann", "Bob", "Cid").associateWith { MapDriver(it.uppercase(), it, null, 20, emptyList(), emptyList(), null) }

    /** 20 laps of 100 seconds, with the order since each lap. */
    private fun map(vararg orders: Pair<Int, String>, overtakes: List<Overtake> = emptyList(), flags: Map<RaceFlag, List<IntRange>> = emptyMap()) = RaceMap(
        1, 20, people.values.toList(), null, overtakes, Line(doubleArrayOf(1.0, 21.0), doubleArrayOf(0.0, 2000.0)),
        orders.map { (lap, names) -> (lap - 1) * 100.0 + 50 to names.split(" ").map(people::getValue) }.let { listOf(0.0 to it.first().second) + it }, flags,
    )

    private fun pass(lap: Double, who: String, whom: String) = Overtake(lap, people.getValue(who), people.getValue(whom), 1)

    private fun change(leader: String, second: String = "Zed", lead: Int = 10, before: Int? = null, new: Boolean = false, decided: Boolean = false, swing: Boolean = false) =
        ChampionshipChange(Ranked(leader, leader, 1, 100.0 + lead), Ranked(second, second, 2, 100.0), before?.toDouble(), new, decided, swing, emptyList())

    private fun report(
        results: List<Result> = usual, map: RaceMap? = null, wins: List<LocalDate>? = wonLastMonth, drivers: ChampionshipChange? = null, teams: ChampionshipChange? = null,
        rain: List<IntRange> = emptyList(),
    ): RaceReport = getRaceReport(weekend, results, map, rain, wins, drivers, teams)!!

    @Test fun `each rule has its headline`() {
        fun headline(report: RaceReport) = report.headline
        assertEquals(RaceFact.Champion("Zoe"), headline(report(drivers = change("Zoe", decided = true))))
        assertEquals(RaceFact.LatePass("Ann", 19, 20), headline(report(map = map(1 to "Bob Ann Cid", 19 to "Ann Bob Cid", overtakes = listOf(pass(19.5, "Ann", "Bob"))))))
        assertEquals(RaceFact.FirstWin("Ann"), headline(report(wins = emptyList())))
        assertEquals(RaceFact.FirstWinSince("Ann", 2021), headline(report(wins = listOf(LocalDate.parse("2021-12-05")))))
        assertEquals(RaceFact.Comeback("Ann", 17), headline(report(listOf(car("Ann", "1", 17), usual[1]))))
        assertEquals(RaceFact.NewLeader("Zoe"), headline(report(drivers = change("Zoe", new = true))))
        assertEquals(RaceFact.TeamChampion("Red"), headline(report(teams = change("Red", decided = true))))
        assertEquals(RaceFact.CloseFinish("Ann", "0.196"), headline(report(listOf(usual[0], car("Bob", "2", 1, gap = "+0.196")))))
        assertEquals(RaceFact.Swing("Zoe", "Zed", 20.0, isCloser = true), headline(report(drivers = change("Zoe", lead = 20, before = 45, swing = true))))
        assertEquals(RaceFact.NewTeamLeader("Red"), headline(report(teams = change("Red", new = true))))
        assertEquals(RaceFact.StartToFinish("Ann"), headline(report(map = map(1 to "Ann Bob Cid"))))
        assertEquals(RaceFact.OneTwo("Red"), headline(report(listOf(car("Ann", "1", 2, "Red"), car("Bob", "2", 1, "Red")))))
        assertEquals(RaceFact.Win("Ann", "Lusail"), headline(report()))
    }

    @Test fun `the others go to the paragraph, two at most`() {
        val report = report(listOf(car("Ann", "1", 9, "Red"), car("Bob", "2", 1, "Red", gap = "+0.5")), drivers = change("Ann", new = true), teams = change("Red", decided = true))
        assertEquals(RaceFact.Comeback("Ann", 9), report.headline)
        assertEquals(listOf(RaceFact.NewLeader("Ann"), RaceFact.TeamChampion("Red")), report.others)
    }

    @Test fun `from start to finish needs the first lap, but not the one of the stop`() {
        assertEquals(RaceFact.Win("Ann", "Lusail"), report(map = map(1 to "Bob Ann Cid", 2 to "Ann Bob Cid")).headline)
        assertEquals(RaceFact.StartToFinish("Ann"), report(map = map(1 to "Ann Bob Cid", 10 to "Bob Ann Cid", 11 to "Ann Bob Cid")).headline)
    }

    @Test fun `the champion is not said to take the lead too`() {
        val report = report(drivers = change("Ann", new = true, decided = true), teams = change("Red", new = true, decided = true))
        assertEquals(RaceFact.Champion("Ann") to listOf(RaceFact.TeamChampion("Red")), report.headline to report.others)
    }

    @Test fun `a late lead that was not taken on track is not a pass`() {
        val report = report(map = map(1 to "Bob Ann Cid", 19 to "Ann Bob Cid"))
        assertEquals(RaceFact.Win("Ann", "Lusail"), report.headline)
        assertEquals(listOf(KeyMoment.NewLeader(19, "Ann", null)), report.moments)
    }

    @Test fun `the moments are in order`() {
        val map = map(
            1 to "Cid Bob Ann", 6 to "Bob Cid Ann", 15 to "Ann Bob Cid", overtakes = listOf(pass(6.5, "Bob", "Cid"), pass(3.0, "Ann", "Bob")),
            flags = mapOf(RaceFlag.SAFETY_CAR to listOf(8..10), RaceFlag.RED to listOf(2..2)),
        )
        val results = listOf(usual[0], usual[1], car("Cid", "R", 3, laps = 7), car("Dan", "R", 4, laps = 0))
        assertEquals(
            listOf(
                KeyMoment.NewLeader(1, "Cid", null), KeyMoment.Flag(2, RaceFlag.RED, 2), KeyMoment.NewLeader(6, "Bob", "Cid"), KeyMoment.Retirement(7, "Cid", 2),
                KeyMoment.Flag(8, RaceFlag.SAFETY_CAR, 10), KeyMoment.Rain(12, 14), KeyMoment.NewLeader(15, "Ann", null),
            ),
            report(results, map, rain = listOf(12..14)).moments,
        )
    }

    @Test fun `who takes the lead at the start is a moment too`() =
        assertEquals(listOf(KeyMoment.NewLeader(1, "Ann", null)), report(map = map(1 to "Ann Bob Cid")).moments)

    @Test fun `the numbers depend on what is known`() {
        val map = map(1 to "Bob Ann Cid", 15 to "Ann Bob Cid")
        assertEquals(listOf(ReportNumber.LEADERS to "2", ReportNumber.LAPS_LED to "6", ReportNumber.SECONDS_TO_SECOND to "5.5"), report(map = map).numbers)
        assertEquals(listOf(ReportNumber.SECONDS_TO_SECOND to "5.5", ReportNumber.WINNER_GRID to "2", ReportNumber.FINISHERS to "3"), report().numbers)
        assertEquals(listOf(ReportNumber.FINISHERS to "2"), report(listOf(car("Ann", "1", 0), car("Bob", "2", 1, gap = null))).numbers)
    }

    @Test fun `who won and lost the most places, among the ones that finished`() {
        val report = report(listOf(car("Ann", "1", 2), car("Bob", "2", 9), car("Cid", "3", 1), car("Dan", "R", 4)))
        assertEquals(PlaceChange("Bob", 9, 2) to PlaceChange("Cid", 1, 3), report.climber to report.loser)
        val still = report(listOf(car("Ann", "1", 1), car("Bob", "2", 2)))
        assertNull(still.climber)
        assertNull(still.loser)
    }

    @Test fun `two with the same surname have their initial`() {
        val report = report(listOf(car("Schumacher", "1", 2, given = "Ralf"), car("Schumacher", "2", 1, given = "Michael", team = "Ferrari")))
        assertEquals("R. Schumacher" to "M. Schumacher", report.winner to report.second)
    }

    @Test fun `without results there is no report`() = assertNull(getRaceReport(weekend, emptyList()))
}
