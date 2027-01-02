package com.example.motorsportstats

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.motorsportstats.data.f1.race.RaceFact
import com.example.motorsportstats.data.f1.race.RaceReport
import com.example.motorsportstats.raceReport.RaceReportContent
import com.example.motorsportstats.raceReport.factText
import com.example.motorsportstats.raceReport.previewReport
import com.example.motorsportstats.raceReport.summaryText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RaceReportScreenTest {
    @get:Rule val rule = createComposeRule()
    private var opened = ""

    private fun show(report: RaceReport) = rule.setContent { RaceReportContent(report, photoUrl = "", onNavigate = { opened = it }) }

    private fun read(text: @Composable () -> Unit) = rule.setContent { text() }

    @Test fun the_whole_report() {
        show(previewReport)
        rule.onNodeWithText("Verstappen wins it on lap 57 of 58").assertIsDisplayed()
        rule.onNodeWithText("Verstappen started 4th and beat Piastri by 1.672 s. Bearman climbed from 14th to 10th. Hadjar started 1st and finished 8th.").assertIsDisplayed()
        rule.onNodeWithText("Antonelli, 101 points ahead of Verstappen. It was 111 before the race.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Nobody in the first places moved").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Read more on Wikipedia").performScrollTo().assertIsDisplayed()
    }

    @Test fun a_moment_opens_the_map_at_its_lap() {
        show(previewReport)
        rule.onNodeWithText("Verstappen passes Piastri").performScrollTo().performClick()
        assertEquals("RaceMap/2026/23?lap=57", opened)
    }

    @Test fun what_is_not_known_is_not_shown() {
        show(previewReport.copy(moments = emptyList(), climber = null, loser = null, drivers = null, teams = null, storyPage = ""))
        for (title in listOf("Key moments", "Up and down", "In the championship", "Read more on Wikipedia")) rule.onAllNodesWithText(title).assertCountEquals(0)
        rule.onNodeWithText("See race results").performScrollTo().performClick()
        assertEquals("RaceWeekend/2026/23", opened)
    }

    @Test fun a_part_that_did_not_arrive_can_be_asked_again() {
        var retries = 0
        rule.setContent { RaceReportContent(previewReport.copy(teams = null, isComplete = false), photoUrl = "", onNavigate = {}, onRetry = { retries++ }) }
        rule.onNodeWithText("Some data did not arrive, so this report tells less.").assertIsDisplayed()
        rule.onNodeWithText("Retry").performClick()
        assertEquals(1, retries)
    }

    @Test fun each_fact_in_words() {
        val words = mutableListOf<String>()
        read {
            words += listOf(
                RaceFact.Champion("Norris"), RaceFact.FirstWin("Piastri"), RaceFact.FirstWinSince("Hamilton", 2021), RaceFact.Comeback("Verstappen", 17),
                RaceFact.TeamChampion("McLaren"), RaceFact.Swing("Norris", "Piastri", 14.5, isCloser = true), RaceFact.Swing("Norris", "Piastri", 1.0, isCloser = false),
                RaceFact.OneTwo("Ferrari"), RaceFact.Win("Leclerc", "Monza"),
            ).map { factText(it) }
        }
        rule.waitForIdle()
        assertEquals(
            listOf(
                "Norris is world champion", "Piastri wins for the first time", "Hamilton wins for the first time since 2021", "Verstappen wins from 17th on the grid",
                "McLaren win the teams' championship", "Piastri closes to 14.5 points of Norris", "Norris moves 1 point clear of Piastri",
                "Ferrari finish first and second", "Leclerc wins in Monza",
            ),
            words.take(9),
        )
    }

    @Test fun a_win_without_gap_or_from_the_pit_lane() {
        val words = mutableListOf<String>()
        val short = previewReport.copy(climber = null, loser = null, gap = null)
        read { words += listOf(summaryText(short), summaryText(short.copy(winnerGrid = null, others = listOf(RaceFact.NewLeader("Norris"))))) }
        rule.waitForIdle()
        assertEquals(listOf("Verstappen started 4th and finished ahead of Piastri.", "Verstappen started from the pit lane. Norris takes the championship lead."), words.take(2))
    }
}
