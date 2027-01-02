package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.race.KeyMoment
import com.example.motorsportstats.data.f1.race.RaceFact
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.data.f1.race.RaceReport
import com.example.motorsportstats.data.f1.race.ReportNumber
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import java.time.LocalDate

private const val LATE = 0.9
private const val YEARS_WITHOUT_WINNING = 2L
private const val FAR_BEHIND = 7
private const val OTHER_FACTS = 2
private const val NUMBERS = 3
private const val PODIUM = 3

/** Everything but the [results] can be missing, and then the report only tells less. */
fun getRaceReport(
    weekend: RaceWeekend,
    results: List<Result>,
    map: RaceMap? = null,
    rain: List<IntRange> = emptyList(),
    previousWins: List<LocalDate>? = null,
    drivers: ChampionshipChange? = null,
    teams: ChampionshipChange? = null,
): RaceReport? {
    val first = results.firstOrNull() ?: return null
    val second = results.getOrNull(1)
    val names = results.map { it.Driver }.shortNames()
    val winner = names.getValue(first.Driver.driverId)
    val grid = first.grid.toIntOrNull()?.takeIf { it > 0 }
    val gap = second?.Time?.time?.takeIf { it.startsWith("+") }?.drop(1)
    val leaders = map?.leaders().orEmpty()
    val changes = map?.let { getLeaderChanges(it, leaders, poleman = results.find { car -> car.grid == "1" }?.Driver?.familyName) }.orEmpty()
    val lapsLed = leaders.values.count { it == first.Driver.familyName }

    val facts = listOfNotNull(
        drivers?.takeIf { it.isDecided }?.let { RaceFact.Champion(it.leader.name) },
        changes.lastOrNull()?.takeIf { it.name == first.Driver.familyName && it.passed != null && it.lap > map!!.laps * LATE }
            ?.let { RaceFact.LatePass(winner, it.lap, map!!.laps) },
        previousWins?.let { getFirstWin(winner, it, LocalDate.parse(weekend.date)) },
        grid?.takeIf { it >= FAR_BEHIND }?.let { RaceFact.Comeback(winner, it) },
        drivers?.takeIf { it.hasNewLeader && !it.isDecided }?.let { RaceFact.NewLeader(it.leader.name) },
        teams?.takeIf { it.isDecided }?.let { RaceFact.TeamChampion(it.leader.name) },
        gap?.takeIf { (it.toDoubleOrNull() ?: 1.0) < 1 }?.let { RaceFact.CloseFinish(winner, it) },
        drivers?.takeIf { it.isSwing }?.let { RaceFact.Swing(it.leader.name, it.second!!.name, it.lead, isCloser = it.lead < it.leadBefore!!) },
        teams?.takeIf { it.hasNewLeader && !it.isDecided }?.let { RaceFact.NewTeamLeader(it.leader.name) },
        RaceFact.StartToFinish(winner).takeIf { map != null && leaders[1] == first.Driver.familyName && lapsLed >= map.laps - 1 },
        RaceFact.OneTwo(first.Constructor.name).takeIf { first.Constructor.constructorId == second?.Constructor?.constructorId },
    )
    val moves = results.filter { it.positionText.toIntOrNull() != null && (placesGained(it) ?: 0) != 0 }
    return RaceReport(
        raceName = weekend.raceName,
        season = weekend.season.toInt(),
        round = weekend.round.toInt(),
        winner = winner,
        winnerGrid = grid,
        second = second?.let { names.getValue(it.Driver.driverId) },
        gap = gap,
        headline = facts.firstOrNull() ?: RaceFact.Win(winner, weekend.Circuit.Location.locality),
        others = facts.drop(1).take(OTHER_FACTS),
        numbers = listOfNotNull(
            leaders.values.distinct().size.takeIf { it > 1 }?.let { ReportNumber.LEADERS to "$it" },
            lapsLed.takeIf { leaders.isNotEmpty() }?.let { ReportNumber.LAPS_LED to "$it" },
            gap?.let { ReportNumber.SECONDS_TO_SECOND to it },
            grid?.let { ReportNumber.WINNER_GRID to "$it" },
            ReportNumber.FINISHERS to "${results.count { it.positionText.toIntOrNull() != null }}",
        ).take(NUMBERS),
        moments = (changes + map?.let { getIncidents(it, results, rain) }.orEmpty()).sortedBy { it.lap },
        climber = moves.maxByOrNull { placesGained(it)!! }?.takeIf { placesGained(it)!! > 0 }?.let { it.move(names) },
        loser = moves.minByOrNull { placesGained(it)!! }?.takeIf { placesGained(it)!! < 0 }?.let { it.move(names) },
        drivers = drivers,
        teams = teams,
        photoPage = first.Driver.url,
        storyPage = weekend.url,
    )
}

private fun Result.move(names: Map<String, String>) = PlaceChange(names.getValue(Driver.driverId), grid.toInt(), position.toInt())

private fun getFirstWin(winner: String, previousWins: List<LocalDate>, date: LocalDate): RaceFact? {
    val last = previousWins.filter { it < date }.maxOrNull() ?: return RaceFact.FirstWin(winner)
    return if (last <= date.minusYears(YEARS_WITHOUT_WINNING)) RaceFact.FirstWinSince(winner, last.year) else null
}

/** Who was in front at the end of each lap. */
private fun RaceMap.leaders(): Map<Int, String> =
    (firstLap..laps).mapNotNull { lap -> frameAt(lap + 0.999).rows.firstOrNull()?.let { lap to it.driver.name } }.toMap()

/** From one lap to the next, and in the first one against the [poleman]. */
private fun getLeaderChanges(map: RaceMap, leaders: Map<Int, String>, poleman: String?): List<KeyMoment.NewLeader> {
    val atStart = mapOf(0 to poleman).takeIf { poleman != null && map.firstLap == 1 }.orEmpty()
    return (atStart + leaders).entries.zipWithNext().filter { (before, after) -> before.value != after.value }.map { (_, after) ->
        val pass = map.overtakes.find { it.lap.toInt() == after.key && it.position == 1 && it.driver.name == after.value }
        KeyMoment.NewLeader(after.key, after.value!!, pass?.passed?.name)
    }
}

private fun getIncidents(map: RaceMap, results: List<Result>, rain: List<IntRange>): List<KeyMoment> =
    map.flags.flatMap { (flag, laps) -> laps.map { KeyMoment.Flag(it.first, flag, it.last) } } +
        rain.map { KeyMoment.Rain(it.first, it.last) } +
        results.filter { it.positionText == "R" }.mapNotNull { result ->
            val lap = result.laps.toIntOrNull()?.takeIf { it >= map.firstLap } ?: return@mapNotNull null
            map.frameAt(lap.toDouble()).rows.take(PODIUM).find { it.driver.code == result.Driver.code }
                ?.let { KeyMoment.Retirement(lap, it.driver.name, it.position) }
        }
