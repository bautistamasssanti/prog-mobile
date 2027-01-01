package com.example.motorsportstats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.seasonAnalysis.AnalyzedSeason
import com.example.motorsportstats.seasonAnalysis.DriverHighlightsCard
import com.example.motorsportstats.seasonAnalysis.HeadToHeadCard
import com.example.motorsportstats.seasonAnalysis.PlacesGainedCard
import com.example.motorsportstats.seasonAnalysis.ResultsCard
import com.example.motorsportstats.seasonAnalysis.SeasonAnalysisContent
import com.example.motorsportstats.seasonAnalysis.SeasonStarts
import com.example.motorsportstats.seasonAnalysis.TeammatesCard
import com.example.motorsportstats.seasonAnalysis.previewDrivers
import com.example.motorsportstats.seasonAnalysis.previewStarts
import com.example.motorsportstats.seasonAnalysis.previewTeams
import com.example.motorsportstats.seasonAnalysis.previewTitle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DriverCardsTest {
    @get:Rule val rule = createComposeRule()
    private val drivers = previewDrivers.drivers
    private fun driver(name: String) = drivers.first { it.name == name }

    private fun show(card: @Composable () -> Unit) = rule.setContent {
        Column(Modifier.width(390.dp).verticalScroll(rememberScrollState())) { card() }
    }

    private fun isThere(text: String) = rule.onNodeWithText(text).performScrollTo().assertIsDisplayed()

    @Test fun the_highlights_have_the_teams() {
        show { DriverHighlightsCard(listOf(driver("Norris"), driver("Leclerc"))) }
        isThere("McLaren")
        isThere("Ferrari")
        isThere("Races in points")
        isThere("Retirements")
    }

    @Test fun a_duel_has_the_races_the_qualifyings_and_the_pace() {
        show { HeadToHeadCard(driver("Norris"), driver("Verstappen"), hasQualifying = true) }
        rule.onAllNodesWithText("Norris 4").assertCountEquals(2) // four races and four qualifyings
        rule.onAllNodesWithText("Verstappen 2").assertCountEquals(2)
        isThere("Norris was usually 0.10% faster")
    }

    @Test fun without_races_in_common_or_qualifyings() {
        show {
            HeadToHeadCard(driver("Pérez"), driver("Lawson"), hasQualifying = true)
            HeadToHeadCard(driver("Norris"), driver("Verstappen"), hasQualifying = false)
        }
        isThere("They never finished the same race")
        isThere("They never ran the same qualifying")
        rule.onAllNodesWithText("Qualifyings").assertCountEquals(1)
    }

    @Test fun each_teammate_apart_and_who_had_none() {
        show { TeammatesCard(drivers, listOf(driver("Verstappen"), driver("Leclerc")), hasQualifying = true) }
        isThere("Verstappen vs Pérez")
        isThere("Verstappen vs Lawson")
        isThere("Leclerc had no teammate")
    }

    private var retries = 0
    private fun showPlaces(starts: SeasonStarts) = show { PlacesGainedCard(listOf(driver("Norris"), driver("Verstappen")), starts) { retries++ } }

    @Test fun the_starts_and_the_way_to_the_finish() {
        showPlaces(previewStarts)
        rule.onNodeWithContentDescription("Norris, -0.20").assertIsDisplayed()
        rule.onNodeWithContentDescription("Verstappen, +0.80").assertIsDisplayed()
        isThere("Won: 3")
        isThere("Lost: 0")
        rule.onAllNodesWithText("In 5 starts").assertCountEquals(2)
        rule.onNodeWithContentDescription("Norris, -0.33").performScrollTo().assertIsDisplayed()
    }

    @Test fun a_driver_without_starts_has_a_dash() {
        showPlaces(SeasonStarts.Ready(emptyMap()))
        rule.onNodeWithContentDescription("Norris, –").assertIsDisplayed()
    }

    @Test fun if_only_the_starts_fail_they_can_be_retried() {
        showPlaces(SeasonStarts.Failed)
        isThere("The starts could not be loaded")
        rule.onNodeWithText("Retry").performClick()
        assertEquals(1, retries)
        isThere("From the grid to the finish")
    }

    @Test fun before_2023_there_is_only_the_way_to_the_finish() {
        showPlaces(SeasonStarts.None)
        rule.onNodeWithText("At the start").assertDoesNotExist()
        isThere("From the grid to the finish")
    }

    @Test fun the_starts_load_after_the_rest() {
        showPlaces(SeasonStarts.Loading)
        isThere("Loading the starts…")
        isThere("From the grid to the finish")
    }

    @Test fun the_results_of_both_and_of_who_was_never_classified() {
        show {
            ResultsCard(listOf(driver("Norris"), driver("Pérez")))
            ResultsCard(listOf(driver("Lawson").copy(finishes = emptyMap())))
        }
        // Norris: 2, 3, 1, 1, 2 and 1. Pérez: 5 and 4, and two retirements
        rule.onNodeWithContentDescription("Norris: Best 1, usually 1.5, out 0 times").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pérez: Best 4, usually 4.5, out 2 times").assertIsDisplayed()
        rule.onAllNodesWithContentDescription("Lawson: Never classified, out 2 times").assertCountEquals(2) // the line and the chart
    }

    @Test fun a_teammate_on_screen_is_not_repeated_but_the_others_are() {
        show { TeammatesCard(drivers, listOf(driver("Verstappen"), driver("Lawson")), hasQualifying = true) }
        isThere("Verstappen vs Pérez")
        rule.onNodeWithText("Verstappen vs Lawson").assertDoesNotExist()
        rule.onNodeWithText("Lawson vs Verstappen").assertDoesNotExist()
    }

    @Test fun two_teammates_have_only_the_head_to_head() {
        rule.setContent { Box(Modifier.width(390.dp)) { SeasonAnalysisContent(2024, AnalyzedSeason(previewTeams, previewDrivers, previewTitle, false)) {} } }
        rule.onNodeWithText("Drivers").performClick()
        isThere("Against the teammate")
        rule.onNodeWithContentDescription("Verstappen, change the driver to compare").performClick()
        rule.onNode(hasText("Piastri") and isSelectable()).performClick()
        isThere("Head to head")
        rule.onNodeWithText("Against the teammate").assertDoesNotExist()
    }
}
