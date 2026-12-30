package com.example.motorsportstats

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.motorsportstats.components.sessionResults.QualifyingSessionResults
import com.example.motorsportstats.components.sessionResults.RaceResults
import com.example.motorsportstats.components.sessionResults.previewResult
import com.example.motorsportstats.components.sessionResults.qualifyingResultPreview
import com.example.motorsportstats.data.f1.Driver
import org.junit.Assert.assertEquals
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

    @Test fun a_race_tells_the_places_and_the_reason_of_a_retirement() {
        fun result(name: String, grid: String, position: String) = previewResult.copy(
            Driver = Driver(driverId = name, familyName = name), grid = grid, positionText = position
        )
        rule.setContent {
            RaceResults(
                titleText = "Feature race",
                results = listOf(
                    result("Up", "4", "1"), result("Down", "1", "2"), result("Same", "3", "3"), result("Pits", "0", "4"),
                    result("Out", "2", "R").copy(status = "Engine", Time = null, FastestLap = null),
                    result("Unknown", "5", "R").copy(status = "Retired", Time = null, FastestLap = null),
                ),
                onNavigate = {},
            )
        }
        rule.onNodeWithContentDescription("McLaren, 3 places gained").assertIsDisplayed()
        rule.onNodeWithContentDescription("McLaren, 1 place lost").assertIsDisplayed()
        rule.onNodeWithContentDescription("McLaren, Pit lane").assertIsDisplayed()
        rule.onNodeWithText("Engine").assertExists()
        rule.onNodeWithText("Retired").assertDoesNotExist()
    }
}
