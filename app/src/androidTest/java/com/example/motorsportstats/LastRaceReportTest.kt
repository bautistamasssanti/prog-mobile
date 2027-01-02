package com.example.motorsportstats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.race.RaceReport
import com.example.motorsportstats.home.LastRaceReport
import com.example.motorsportstats.raceReport.previewReport
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LastRaceReportTest {
    @get:Rule val rule = createComposeRule()
    private var opened = ""

    private fun show(report: RaceReport?) = rule.setContent {
        LastRaceReport({ opened = it }, Race(season = "2026", round = "23", raceName = "Abu Dhabi Grand Prix"), report, "")
    }

    @Test fun the_headline_opens_the_report() {
        show(previewReport)
        rule.onNodeWithText("Latest: Abu Dhabi Grand Prix").assertIsDisplayed()
        rule.onNodeWithText("Verstappen wins it on lap 57 of 58").assertIsDisplayed()
        rule.onNodeWithText("Read the report").performClick()
        assertEquals("RaceReport/2026/23", opened)
    }

    @Test fun while_it_is_written_the_race_and_its_link_are_there() {
        rule.mainClock.autoAdvance = false // the loader never stops
        show(null)
        rule.onNodeWithText("Latest: Abu Dhabi Grand Prix").assertIsDisplayed()
        rule.onNodeWithText("Read the report").assertIsDisplayed()
    }
}
