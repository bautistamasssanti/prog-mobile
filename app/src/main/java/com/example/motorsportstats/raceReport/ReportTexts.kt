package com.example.motorsportstats.raceReport

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.RaceFact
import com.example.motorsportstats.data.f1.race.RaceReport
import com.example.motorsportstats.functions.ordinal
import com.example.motorsportstats.seasonAnalysis.pointsText

/** The surname is repeated instead of using a pronoun, because the data does not say which one. */
@Composable
internal fun factText(fact: RaceFact): String = when (fact) {
    is RaceFact.Champion -> stringResource(R.string.fact_champion, fact.name)
    is RaceFact.LatePass -> stringResource(R.string.fact_late_pass, fact.name, fact.lap, fact.laps)
    is RaceFact.FirstWin -> stringResource(R.string.fact_first_win, fact.name)
    is RaceFact.FirstWinSince -> stringResource(R.string.fact_first_win_since, fact.name, fact.year)
    is RaceFact.Comeback -> stringResource(R.string.fact_comeback, fact.name, ordinal(fact.grid))
    is RaceFact.NewLeader -> stringResource(R.string.fact_new_leader, fact.name)
    is RaceFact.TeamChampion -> stringResource(R.string.fact_team_champion, fact.team)
    is RaceFact.CloseFinish -> stringResource(R.string.fact_close_finish, fact.name, fact.seconds)
    is RaceFact.Swing ->
        if (fact.isCloser) stringResource(R.string.fact_swing_closer, fact.second, pointsAmount(fact.lead), fact.leader)
        else stringResource(R.string.fact_swing_away, fact.leader, pointsAmount(fact.lead), fact.second)
    is RaceFact.NewTeamLeader -> stringResource(R.string.fact_new_team_leader, fact.team)
    is RaceFact.StartToFinish -> stringResource(R.string.fact_start_to_finish, fact.name)
    is RaceFact.OneTwo -> stringResource(R.string.fact_one_two, fact.team)
    is RaceFact.Win -> stringResource(R.string.fact_win, fact.name, fact.place)
}

/** With its word: 1 point, 14.5 points. */
@Composable
internal fun pointsAmount(points: Double): String = pluralStringResource(R.plurals.points_amount, if (points == 1.0) 1 else 2, pointsText(points))

/** How the race was won, and what else made it special. */
@Composable
internal fun summaryText(report: RaceReport): String {
    val winner = report.winner
    val grid = report.winnerGrid?.let(::ordinal)
    val result = when {
        grid == null -> stringResource(R.string.report_result_pit_lane, winner)
        report.second == null -> null
        report.gap == null -> stringResource(R.string.report_result_no_gap, winner, grid, report.second)
        else -> stringResource(R.string.report_result, winner, grid, report.second, report.gap)
    }
    val climb = report.climber?.takeIf { it.name != winner }?.let { stringResource(R.string.report_climb, it.name, ordinal(it.from), ordinal(it.to)) }
    val drop = report.loser?.let { stringResource(R.string.report_drop, it.name, ordinal(it.from), ordinal(it.to)) }
    return (listOf(result) + report.others.map { "${factText(it)}." } + climb + drop).filterNotNull().joinToString(" ")
}
