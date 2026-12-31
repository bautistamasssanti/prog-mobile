package com.example.motorsportstats

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.example.motorsportstats.data.f1.race.RaceStory
import com.example.motorsportstats.raceWeekend.RaceStoryCard
import com.example.motorsportstats.raceWeekend.previewStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RaceStoryCardTest {
    @get:Rule val rule = createComposeRule()

    private fun show(story: RaceStory?) = rule.setContent {
        Column(Modifier.verticalScroll(rememberScrollState())) { RaceStoryCard(story) }
    }

    @Test fun it_opens_the_race_map_and_the_analysis() {
        var opened = ""
        rule.setContent { RaceStoryCard(previewStory, onOpenMap = { opened += "map " }, onOpenAnalysis = { opened += "analysis" }) }
        rule.onNodeWithText("Race map").performClick()
        rule.onNodeWithText("Race analysis").performClick()
        rule.runOnIdle { assertEquals("map analysis", opened) }
    }

    @Test fun a_driver_is_read_whole_and_opens_one_at_a_time() {
        show(previewStory)
        val verstappen = rule.onNodeWithContentDescription("Verstappen: Medium, 26 laps. Intermediate, 12 laps. Hard, 14 laps")
        verstappen.assertHasClickAction().performScrollTo().performClick()
        rule.onNodeWithText("28.3 s in pit lane", substring = true).assertExists()
        rule.onNodeWithText("Medium → Intermediate", substring = true).assertExists()
        rule.onNodeWithText("2.4 s stop", substring = true).assertExists()
        rule.onNodeWithText("29.0 s in pit lane", substring = true).assertExists() // without the time of the stop
        rule.onAllNodesWithText("s stop", substring = true).assertCountEquals(1)

        rule.onNodeWithContentDescription("Russell: Medium, 31 laps. Soft, 2 laps. DNF").performScrollTo().performClick()
        rule.onNodeWithText("28.3 s in pit lane", substring = true).assertDoesNotExist()
        rule.onNodeWithText("Red flag", substring = true).assertExists()
        rule.onNodeWithText("Retired after 33 laps").assertExists().performScrollTo()

        rule.onNodeWithContentDescription("Russell", substring = true).performClick()
        rule.onNodeWithText("Red flag", substring = true).assertDoesNotExist()
        rule.onNodeWithContentDescription("Gasly", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("No stops").assertExists()
    }

    @Test fun the_strips_and_the_weather_are_there_only_with_data() {
        show(previewStory)
        rule.onNodeWithContentDescription("Rain, laps 18–38, 44–45").assertExists()
        rule.onNodeWithContentDescription("SC, laps 1–3, 28–30").assertExists()
        rule.onNodeWithContentDescription("VSC, laps 10").assertExists()
        rule.onNodeWithContentDescription("Red, laps 31").assertExists()
        rule.onNodeWithText("23 of 52 laps", substring = true).assertExists()
        rule.onNodeWithText("21–33 °C", substring = true).assertExists()
        rule.onNodeWithText("14 °C", substring = true).assertExists()
    }

    @Test fun with_large_text_the_time_of_a_stop_goes_below() {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) {
                Column(Modifier.verticalScroll(rememberScrollState())) { RaceStoryCard(previewStory) }
            }
        }
        rule.onNodeWithContentDescription("Verstappen", substring = true).performScrollTo().performClick()
        fun bounds(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
        val change = bounds("Medium → Intermediate")
        assertTrue(change.height < 40.dp) // one line
        assertTrue(bounds("28.3 s in pit lane").top >= change.bottom)
    }

    @Test fun a_dry_race_without_flags_has_only_the_tyres() {
        show(previewStory.copy(flags = emptyMap(), rain = emptyList(), weather = null))
        for (strip in listOf("Rain, ", "SC, ", "Red, ")) {
            rule.onNodeWithContentDescription(strip, substring = true).assertDoesNotExist()
        }
        rule.onNodeWithText("Track").assertDoesNotExist()
    }
}
