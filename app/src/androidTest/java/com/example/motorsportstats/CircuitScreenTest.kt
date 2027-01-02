package com.example.motorsportstats

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import com.example.motorsportstats.circuit.CircuitContent
import com.example.motorsportstats.circuit.CircuitPage
import com.example.motorsportstats.circuit.previewCircuit
import com.example.motorsportstats.functions.getCircuitVersions
import com.example.motorsportstats.functions.TrackLayout
import com.example.motorsportstats.data.f1.circuit.CircuitRace
import com.example.motorsportstats.data.f1.circuit.Lap
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CircuitScreenTest {
    @get:Rule val rule = createComposeRule()
    private var opened = ""
    private var retries = 0

    private fun show(page: CircuitPage = previewCircuit) = rule.setContent { CircuitContent(page, { opened = it }, { retries++ }) }
    private fun copy(isLoading: Boolean = false, isComplete: Boolean = true) = previewCircuit.run { CircuitPage(name, url, versions, start, isLoading, isComplete) }

    @Test fun it_opens_in_the_layout_of_the_race() {
        show()
        rule.onNodeWithText("Since 2000").assertIsDisplayed()
        rule.onNodeWithText("5.793 km · 11 turns · Clockwise").assertIsDisplayed()
        rule.onNodeWithText("1:20.901").assertIsDisplayed()
        rule.onNodeWithText("1 of 5 won from first").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("19th").assertIsDisplayed()
    }

    @Test fun all_the_layouts_are_to_the_left_and_each_one_opens() {
        show()
        rule.onNodeWithText("Since 2000").performTouchInput { swipeRight() }
        rule.waitForIdle()
        rule.onNodeWithText("8 races · 2 layouts").assertIsDisplayed()
        rule.onNodeWithText("Fastest race lap of each layout").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Pole speed by year").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Layout 1997–1999").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("5.770 km · 10 turns · Clockwise").assertIsDisplayed()
        rule.onNodeWithText("3 of 8 won from first").assertDoesNotExist()
        rule.onNodeWithText("1 of 3 won from first").performScrollTo().assertIsDisplayed()
    }

    @Test fun the_pole_says_how_it_changed() {
        show()
        rule.onNodeWithText("Red Bull\n16.994 s slower than in 2025").performScrollTo().assertIsDisplayed()
    }

    @Test fun a_race_opens_its_grand_prix() {
        show()
        rule.onNodeWithText("2026 · A. Antonelli").performScrollTo().performClick()
        assertEquals("RaceWeekend/2026/15", opened)
    }

    @Test fun the_teams_have_their_years() {
        show()
        rule.onNodeWithText("Teams").performScrollTo().performClick()
        rule.onNodeWithText("2022, 2023, 2025").performScrollTo().assertIsDisplayed()
    }

    @Test fun without_the_winners_the_laps_are_there() {
        val races = listOf(CircuitRace(2026, 1, 5.0, Lap(80_000, "Ann", "Red"), fastest = Lap(81_000, "Ann", "Red")))
        val versions = getCircuitVersions(listOf(TrackLayout(listOf(listOf(2026, 2026)), true, "M 0 0 L 400 0 L 400 100 Z", turns = 9)), races, emptyList(), "Spain")
        show(CircuitPage("Madring", "", versions, isComplete = false))
        rule.onNodeWithText("1:21.000").assertIsDisplayed()
        for (title in listOf("Winners", "Pole time by year", "From pole to win", "Read more on Wikipedia")) rule.onAllNodesWithText(title).assertCountEquals(0)
        rule.onNodeWithText("Retry").performScrollTo().performClick()
        assertEquals(1, retries)
    }

    @Test fun while_it_loads_there_is_no_retry() {
        rule.mainClock.autoAdvance = false // the loader never stops
        show(copy(isLoading = true, isComplete = false))
        rule.onNodeWithText("Lap records").assertIsDisplayed()
        rule.onAllNodesWithText("Retry").assertCountEquals(0)
    }
}
