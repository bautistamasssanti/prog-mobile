package com.example.motorsportstats

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.example.motorsportstats.components.sessionResults.QualifyingSessionResults
import com.example.motorsportstats.components.sessionResults.RaceResults
import com.example.motorsportstats.components.sessionResults.previewResult
import com.example.motorsportstats.components.sessionResults.qualifyingResultPreview
import com.example.motorsportstats.data.f1.Driver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SessionResultsTest {
    @get:Rule val rule = createComposeRule()
    private val opened = mutableListOf<String>()

    @Test fun a_practice_shows_one_time_and_opens_only_drivers_with_a_page() {
        rule.setContent {
            QualifyingSessionResults(
                titleText = "Free practice 1",
                results = listOf(
                    qualifyingResultPreview.copy(Q1 = "1:27.128", Q2 = null, Q3 = null),
                    qualifyingResultPreview.copy(position = "2", Driver = Driver(familyName = "Hirakawa"), Q1 = "1:27.480", Q2 = null),
                ),
                onNavigate = { opened += it },
            )
        }
        rule.onNodeWithText("Free practice 1 results").assertIsDisplayed()
        rule.onNodeWithText("1:27.128", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Q2:").assertDoesNotExist()
        rule.onNodeWithText("Bottas").assertHasClickAction().performClick()
        assertEquals(listOf("Driver/bottas"), opened)
        rule.onNodeWithText("Hirakawa").assertIsDisplayed()
        rule.onNode(hasText("Hirakawa") and hasClickAction()).assertDoesNotExist()
    }

    @Test fun with_large_text_the_times_go_below_the_name() {
        var fontScale by mutableFloatStateOf(1f)
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                RaceResults(titleText = "Feature race", results = listOf(previewResult), onNavigate = {})
            }
        }
        fun bounds(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

        assertTrue(bounds("Fastest lap:").left > bounds("Piastri").right)
        for (scale in listOf(1.3f, 1.5f, 2f)) {
            fontScale = scale
            rule.waitForIdle()
            assertTrue("$scale", bounds("Fastest lap:").top >= bounds("McLaren").bottom)
            assertTrue("$scale", bounds("25").let { it.width > it.height * 0.7f }) // one line
        }
    }

    @Test fun a_race_tells_the_places_and_the_reason_of_a_retirement() {
        fun result(name: String, grid: String, position: String) = previewResult.copy(
            Driver = Driver(driverId = name, familyName = name), grid = grid, position = position, positionText = position
        )
        rule.setContent {
            RaceResults(
                titleText = "Feature race",
                results = listOf(
                    result("Up", "4", "1"), result("Down", "1", "2"), result("Same", "3", "3"), result("Pits", "0", "4"),
                    result("Out", "2", "R").copy(position = "5", status = "Engine", Time = null, FastestLap = null),
                    result("Unknown", "5", "R").copy(position = "9", status = "Retired", Time = null, FastestLap = null),
                ),
                onNavigate = {},
            )
        }
        rule.onNodeWithContentDescription("3 places gained").assertIsDisplayed()
        rule.onNodeWithContentDescription("1 place lost").assertIsDisplayed()
        rule.onNodeWithContentDescription("Pit lane").assertIsDisplayed()
        rule.onAllNodesWithContentDescription("Same position as at the start").assertCountEquals(1)
        rule.onNodeWithText("— 0").assertExists()
        rule.onNodeWithContentDescription("3 places lost").assertExists() // the retired ones too
        rule.onNodeWithContentDescription("4 places lost").assertExists()
        val places = rule.onNodeWithContentDescription("3 places gained", useUnmergedTree = true).getBoundsInRoot()
        val team = rule.onAllNodesWithText("McLaren", useUnmergedTree = true)[0].getBoundsInRoot()
        assertTrue(places.top >= team.bottom && places.left == team.left)
        rule.onNodeWithText("Engine").assertExists()
        rule.onNodeWithText("Retired").assertDoesNotExist()
    }
}
