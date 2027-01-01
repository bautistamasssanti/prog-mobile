package com.example.motorsportstats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.motorsportstats.components.sessionResults.previewResult
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.home.LastRaceReport
import org.junit.Rule
import org.junit.Test

class LastRaceReportTest {
    @get:Rule val rule = createComposeRule()
    private val winner = "Red Bull formula 1 driver Max Verstappen was the winner of the Abu Dhabi Grand Prix that took place in Yas Marina Circuit."

    private fun show(cars: Int) {
        val results = listOf(Triple("Max", "Verstappen", "Red Bull"), Triple("Oscar", "Piastri", "McLaren"), Triple("Andrea Kimi", "Antonelli", "Mercedes"))
            .map { (name, surname, team) -> previewResult.copy(Driver = Driver(givenName = name, familyName = surname), Constructor = Constructor(name = team)) }
        rule.setContent {
            LastRaceReport({}, Race(raceName = "Abu Dhabi Grand Prix", Circuit = Circuit(circuitName = "Yas Marina Circuit"), Results = results.take(cars)), "")
        }
    }

    @Test fun the_winner_and_the_podium() {
        show(cars = 3)
        rule.onNodeWithText("$winner\nThe rest of the podium is composed by McLaren driver Oscar Piastri and Mercedes driver Andrea Kimi Antonelli.").assertIsDisplayed()
    }

    @Test fun only_the_winner() {
        show(cars = 2)
        rule.onNodeWithText(winner).assertIsDisplayed()
    }
}
