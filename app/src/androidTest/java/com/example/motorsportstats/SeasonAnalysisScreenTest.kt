package com.example.motorsportstats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.data.f1.season.SeasonTeams
import com.example.motorsportstats.seasonAnalysis.AnalyzedSeason
import com.example.motorsportstats.seasonAnalysis.SeasonAnalysisContent
import com.example.motorsportstats.seasonAnalysis.previewTeams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SeasonAnalysisScreenTest {
    @get:Rule val rule = createComposeRule()
    private var retries = 0

    private fun show(
        teams: SeasonTeams = previewTeams,
        isQualifyingMissing: Boolean = false,
        isLoading: Boolean = false,
        fontScale: Float = 1f,
        size: Modifier = Modifier.width(390.dp),
    ) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            Box(size) { SeasonAnalysisContent(2024, AnalyzedSeason(teams, isQualifyingMissing), isLoading) { retries++ } }
        }
    }

    private fun selector(name: String) = rule.onNodeWithContentDescription("$name, change the team to compare")

    @Test fun the_teams_can_be_changed_and_swapped_in_every_card() {
        show()
        rule.onNodeWithText("2024 season: teams").assertIsDisplayed()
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
        rule.onNodeWithText("Highlights").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("2024 season: teams").assertIsNotDisplayed()
    }

    @Test fun with_large_text_the_highlights_are_complete() {
        show(fontScale = 1.5f)
        rule.onNodeWithText("Starts from first place", substring = true).performScrollTo().assertIsDisplayed()
    }
}
