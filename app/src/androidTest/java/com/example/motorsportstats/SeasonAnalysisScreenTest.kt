package com.example.motorsportstats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.data.f1.season.SeasonTeams
import com.example.motorsportstats.seasonAnalysis.AnalyzedSeason
import com.example.motorsportstats.seasonAnalysis.SeasonAnalysisContent
import com.example.motorsportstats.seasonAnalysis.previewDrivers
import com.example.motorsportstats.seasonAnalysis.previewTeams
import com.example.motorsportstats.seasonAnalysis.previewTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SeasonAnalysisScreenTest {
    @get:Rule val rule = createComposeRule()
    private var retries = 0
    private val races = previewTeams.rounds.associateWith { "Race $it Grand Prix" }

    private fun show(
        teams: SeasonTeams = previewTeams,
        isQualifyingMissing: Boolean = false,
        isLoading: Boolean = false,
        fontScale: Float = 1f,
        size: Modifier = Modifier.width(390.dp),
    ) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            Box(size) { SeasonAnalysisContent(2024, AnalyzedSeason(teams, previewDrivers, previewTitle, isQualifyingMissing, races), isLoading) { retries++ } }
        }
    }

    private fun selector(name: String, kind: String = "team") = rule.onNodeWithContentDescription("$name, change the $kind to compare")

    @Test fun the_list_is_as_wide_as_its_button() {
        show()
        val button = selector("McLaren").getBoundsInRoot()
        selector("McLaren").performClick()
        val option = rule.onNode(hasText("Red Bull") and isSelectable()).getBoundsInRoot()
        assertEquals((button.right - button.left).value, (option.right - option.left).value, 1f)
    }

    @Test fun the_teams_can_be_changed_and_swapped_in_every_card() {
        show()
        rule.onNodeWithText("2024 season").assertIsDisplayed()
        rule.onNodeWithContentDescription("McLaren, first half 67, second half 112").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("McLaren, first half 0.40%, second half 0.00%").performScrollTo().assertIsDisplayed()

        selector("McLaren").performClick()
        rule.onNode(hasText("Red Bull") and isSelectable()).performClick()
        assertTrue(selector("Red Bull").getBoundsInRoot().left < selector("McLaren").getBoundsInRoot().left)

        selector("McLaren").performClick()
        rule.onNode(hasText("Ferrari") and isSelectable()).performClick()
        rule.onNodeWithText("Leclerc 55%").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Norris 56%").assertDoesNotExist()
    }

    private fun chart(title: String) = rule.onNodeWithContentDescription("$title. McLaren", substring = true)
    private fun text(text: String) = rule.onNodeWithText(text, substring = true)
    private val hints get() = rule.onAllNodesWithText("Touch the chart to see each race")

    @Test fun the_finger_chooses_a_race_in_both_charts() {
        show()
        hints.assertCountEquals(2)
        chart("Championship").performScrollTo().performTouchInput { down(percentOffset(0.95f, 0.5f)) }
        text("6. Race 6 Grand Prix\nMcLaren ahead by 12 pts").assertIsDisplayed()
        chart("Championship").performTouchInput { moveTo(percentOffset(0.4f, 0.5f)); moveTo(percentOffset(0.05f, 0.5f)) }
        text("1. Race 1 Grand Prix\nRed Bull ahead by 16 pts").assertIsDisplayed()
        chart("Championship").performTouchInput { up() }
        text("1. Race 1 Grand Prix\nRed Bull ahead by 16 pts").assertIsDisplayed()
        text("1. Race 1 Grand Prix\nRed Bull faster by 0.40%").performScrollTo().assertIsDisplayed()

        chart("Qualifying pace").performScrollTo().performTouchInput { click(percentOffset(0.05f, 0.5f)) }
        hints.assertCountEquals(2)
    }

    @Test fun each_tab_keeps_who_it_compares_and_the_race_is_the_same() {
        show()
        selector("Red Bull").performClick()
        rule.onNode(hasText("Ferrari") and isSelectable()).performClick()
        chart("Championship").performScrollTo().performTouchInput { click(percentOffset(0.05f, 0.5f)) }

        rule.onNodeWithText("Drivers").performClick()
        rule.onNodeWithText("Race days").assertDoesNotExist()
        text("1. Race 1 Grand Prix\nVerstappen ahead by 7 pts").assertIsDisplayed()
        rule.onNodeWithText("Official total of Verstappen: 105").performScrollTo().assertIsDisplayed()
        text("1. Race 1 Grand Prix\nVerstappen faster by 0.10%").performScrollTo().assertIsDisplayed()
        selector("Verstappen", "driver").performClick()
        rule.onNode(hasText("Leclerc") and isSelectable()).performClick()

        rule.onNodeWithText("Teams").performClick()
        selector("Ferrari").assertIsDisplayed()
        rule.onNodeWithText("Drivers").performClick()
        selector("Leclerc", "driver").assertIsDisplayed()
    }

    @Test fun scrolling_over_a_chart_does_not_choose() {
        show(size = Modifier.size(390.dp, 600.dp))
        chart("Championship").performScrollTo().performTouchInput { swipeUp() }
        hints.assertCountEquals(2)
    }

    @Test fun a_race_without_the_time_of_a_team() {
        val teams = previewTeams.teams.mapIndexed { index, team -> if (index == 0) team.copy(qualifyingGaps = team.qualifyingGaps - 1) else team }
        show(SeasonTeams(previewTeams.rounds, teams, hasQualifying = true))
        chart("Qualifying pace").performScrollTo().performTouchInput { click(percentOffset(0.05f, 0.5f)) }
        text("McLaren without a time").assertIsDisplayed()
    }

    @Test fun the_highlights_go_first() {
        show()
        assertTrue(rule.onNodeWithText("Highlights").getBoundsInRoot().top < rule.onNodeWithText("Championship").getBoundsInRoot().top)
    }

    @Test fun it_tells_when_the_official_total_is_another() {
        show()
        rule.onNodeWithText("Official total of Red Bull: 152").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Official total of McLaren", substring = true).assertDoesNotExist()
    }

    @Test fun small_parts_and_teams_without_points() {
        show()
        rule.onNodeWithText("Lawson <1%").performScrollTo().assertIsDisplayed()
        selector("McLaren").performClick()
        rule.onNode(hasText("Sauber") and isSelectable()).performClick()
        rule.onNodeWithText("No points").performScrollTo().assertIsDisplayed()
    }

    @Test fun without_qualifying_times_there_is_no_card() {
        show(SeasonTeams(previewTeams.rounds, previewTeams.teams, hasQualifying = false))
        rule.onNodeWithText("Championship").assertIsDisplayed()
        rule.onNodeWithText("Qualifying pace").assertDoesNotExist()
        rule.onNodeWithText("Highlights").performScrollTo().assertIsDisplayed()
    }

    @Test fun if_only_the_qualifyings_fail_the_rest_is_there_and_they_can_be_retried() {
        show(isQualifyingMissing = true)
        rule.onNodeWithText("Retry").performScrollTo().performClick()
        assertEquals(1, retries)
        rule.onNodeWithText("Race days").performScrollTo().assertIsDisplayed()
    }

    @Test fun it_cannot_be_retried_while_it_loads() {
        show(isQualifyingMissing = true, isLoading = true)
        rule.onNodeWithText("Retry").assertIsNotEnabled()
    }

    @Test fun a_team_alone_is_not_compared() {
        show(SeasonTeams(previewTeams.rounds, previewTeams.teams.take(1), hasQualifying = true))
        rule.onNodeWithText("vs").assertDoesNotExist()
        rule.onNodeWithText("Norris 56%").performScrollTo().assertIsDisplayed()
    }

    @Test fun on_its_side_the_title_leaves_its_place() {
        show(size = Modifier.size(400.dp, 260.dp))
        rule.onNodeWithText("Race days").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("2024 season").assertIsNotDisplayed()
    }

    @Test fun with_large_text_the_highlights_are_complete() {
        show(fontScale = 1.5f)
        rule.onNodeWithText("Starts from first place", substring = true).performScrollTo().assertIsDisplayed()
    }
}
