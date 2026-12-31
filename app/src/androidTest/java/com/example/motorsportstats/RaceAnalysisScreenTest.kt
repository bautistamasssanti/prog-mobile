package com.example.motorsportstats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.raceAnalysis.RaceAnalysisContent
import com.example.motorsportstats.raceAnalysis.previewAnalysis
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RaceAnalysisScreenTest {
    @get:Rule val rule = createComposeRule()

    private fun show(analysis: RaceAnalysis = previewAnalysis, fontScale: Float = 1f, size: Modifier = Modifier.width(390.dp)) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            Box(size) { RaceAnalysisContent("Austrian Grand Prix 2024", analysis) }
        }
    }

    private fun openTab(name: String) = rule.onNode(hasText(name) and isSelectable()).performClick().assertIsSelected()
    private fun selector(name: String) = rule.onNodeWithContentDescription("$name, change the driver to compare")

    @Test fun two_drivers_are_compared_and_can_be_changed_or_swapped() {
        show()
        rule.onNodeWithText("Verstappen, average -1.0", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Verstappen was faster in 39 of 39 laps").assertExists()
        rule.onNode(hasText("PIA") and hasClickAction()).performScrollTo().performClick()
        rule.onNodeWithText("Piastri, average", substring = true).assertExists()

        selector("Verstappen").performScrollTo().performClick()
        rule.onNode(hasText("Piastri") and isSelectable()).performClick()
        assertTrue(selector("Piastri").getBoundsInRoot().left < selector("Verstappen").getBoundsInRoot().left)

        openTab("Qualifying") // it keeps them
        assertTrue(selector("Piastri").getBoundsInRoot().left < selector("Verstappen").getBoundsInRoot().left)
        rule.onNodeWithText("Verstappen was 0.472 s faster").assertExists()
    }

    @Test fun who_ran_too_few_laps_is_last_and_without_a_bar() {
        show()
        rule.onNode(hasText("LEC") and hasClickAction()).performScrollTo().assertTextContains("Not enough laps")
        rule.onNode(hasText("VER") and hasClickAction()).assertTextContains("Fastest")
    }

    @Test fun the_race_tells_who_led_and_the_places_of_the_first_lap() {
        show()
        openTab("Race")
        rule.onNodeWithContentDescription("Norris, 39 laps").assertIsDisplayed()
        rule.onNodeWithContentDescription("Piastri, 1 lap").assertIsDisplayed()
        rule.onNodeWithText("5 → 2", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Pit lane → 4", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("6 → Out", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test fun without_the_first_laps_there_are_no_places() {
        show(RaceAnalysis(57, 26, previewAnalysis.drivers, listOf(previewAnalysis.drivers[3] to 26..57), emptyList(), emptyList()))
        openTab("Race")
        rule.onNodeWithText("Laps 1–25 are not available").assertIsDisplayed()
        rule.onNodeWithText("First lap").assertDoesNotExist()
        openTab("Qualifying")
        rule.onNodeWithText("The laps of the qualifying are not available").assertIsDisplayed()
    }

    @Test fun the_sectors_say_who_was_faster_and_the_best_ones() {
        show()
        openTab("Qualifying")
        rule.onNodeWithContentDescription("Verstappen was 0.056 s faster", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Verstappen was 0.404 s faster").assertExists()
        rule.onNodeWithText("Q1").assertExists() // apart from the ones of Q3
        rule.onNodeWithContentDescription("16.200, Best of the session", useUnmergedTree = true).assertExists()

        selector("Norris").performClick()
        rule.onNode(hasText("Leclerc") and isSelectable()).performClick()
        rule.onNodeWithContentDescription("Leclerc was 0.054 s faster", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("Q3 against Q1", substring = true).assertExists()
        selector("Leclerc").performClick()
        rule.onNode(hasText("Russell") and isSelectable()).performClick()
        rule.onNodeWithText("Russell: no time in qualifying").assertExists()
    }

    @Test fun on_its_side_the_title_leaves_its_place() {
        show(size = Modifier.size(400.dp, 260.dp))
        rule.onNodeWithText("Austrian Grand Prix 2024").assertIsDisplayed()
        rule.onNode(hasText("LEC") and hasClickAction()).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Austrian Grand Prix 2024").assertIsNotDisplayed()
    }

    @Test fun with_large_text_the_numbers_still_fit() {
        show(fontScale = 1.5f)
        openTab("Qualifying")
        val pole = rule.onNodeWithText("Pole", useUnmergedTree = true).performScrollTo().getBoundsInRoot()
        val sector = rule.onNodeWithContentDescription("19.269, Best of the session", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("$sector $pole", sector.right <= pole.left && pole.right <= 390.dp)
        rule.onNodeWithText("Verstappen was 0.404 s faster").performScrollTo().assertIsDisplayed()
    }
}
