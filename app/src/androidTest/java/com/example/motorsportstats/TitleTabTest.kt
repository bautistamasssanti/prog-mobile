package com.example.motorsportstats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import com.example.motorsportstats.functions.TitleData
import com.example.motorsportstats.seasonAnalysis.AnalyzedSeason
import com.example.motorsportstats.seasonAnalysis.SeasonAnalysisContent
import com.example.motorsportstats.seasonAnalysis.previewDrivers
import com.example.motorsportstats.seasonAnalysis.previewTeams
import com.example.motorsportstats.seasonAnalysis.previewTitle
import org.junit.Rule
import org.junit.Test

class TitleTabTest {
    @get:Rule val rule = createComposeRule()
    private val races = (1..6).associateWith { "Race $it" }

    private fun show(title: TitleData = previewTitle, fontScale: Float = 1f) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                Box(Modifier.width(390.dp)) { SeasonAnalysisContent(title.year, AnalyzedSeason(previewTeams, previewDrivers, title, false, races)) {} }
            }
        }
        rule.onNodeWithText("Title").performClick()
        // It is calculated apart, and when it arrives it moves what is below
        val champions = hasText("champion with all", substring = true) or hasText("Champion by points system", substring = true)
        // Not waitUntil: it moves the animations from this thread while Android draws in its own, and sometimes they collide
        val limit = System.currentTimeMillis() + 5_000
        while (rule.onAllNodes(champions).fetchSemanticsNodes().isEmpty()) {
            check(System.currentTimeMillis() < limit) { "The champions never arrived" }
            Thread.sleep(20)
        }
    }

    private fun copy(rounds: List<Int> = previewTitle.rounds, until: Int = 6, drivers: List<String>? = null) = TitleData(
        previewTitle.year, rounds, previewTitle.results.filterKeys { it <= until }, emptyMap(), null,
        drivers?.map { name -> previewDrivers.drivers.first { it.name == name } } ?: previewTitle.drivers, previewTitle.teams,
    )

    private fun isThere(text: String) = rule.onNodeWithText(text, substring = true).performScrollTo().assertIsDisplayed()
    private fun isSaid(text: String) = rule.onNodeWithContentDescription(text, substring = true).performScrollTo().assertIsDisplayed()

    private fun choose(from: String, system: String) {
        rule.onNodeWithContentDescription("Points system: $from. Change it").performScrollTo().performClick()
        rule.onNode(hasText(system) and isSelectable()).performScrollTo().performClick()
    }

    @Test fun the_fight_as_it_was() {
        show()
        isThere("Norris led from round 4 to the end")
        isThere("2 led the championship, and the lead changed once")
        isSaid("Verstappen, 3 races: 1 to 3")
        isSaid("Norris, 3 races: 4 to 6")
        isSaid("2. Verstappen, 105 points")
        isThere("Norris is champion with all 28 points systems")
    }

    @Test fun the_table_says_the_team() {
        show()
        isSaid("2. Verstappen, 105 points, Red Bull")
    }

    @Test fun another_system_and_back() {
        show()
        choose("As it was", "1982, 1984–1990")
        isThere("9-6-4-3-2-1, best 11 of 16")
        isSaid("1. Norris, 33 points") // the best four of six
        isThere("They would have raced differently")
        choose("1982, 1984–1990", "As it was")
        isSaid("1. Norris, 126 points")
    }

    @Test fun every_race_joins_the_systems_and_keeps_the_chosen_one() {
        show()
        choose("As it was", "1982, 1984–1990")
        rule.onNode(isToggleable() and hasText("Count every race", substring = true)).performScrollTo().performClick().assertIsOn()
        isThere("1961–1990")
        isSaid("1. Norris, 43 points")
    }

    @Test fun a_system_without_teams_goes_back_to_the_real_one() {
        show()
        choose("As it was", "1953")
        rule.onAllNodesWithText("Teams").onLast().performScrollTo().performClick()
        isThere("As it was")
        isSaid("1. McLaren, 206 points")
    }

    @Test fun the_finger_tells_the_lead() {
        show()
        rule.onNodeWithContentDescription("Lead over the second. Norris leads Verstappen by 16 pts").performScrollTo()
            .performTouchInput { click(percentOffset(0.05f, 0.5f)) }
        isThere("1. Race 1\nVerstappen leads Norris by 7 pts")
    }

    @Test fun the_finger_moves_the_table_and_the_button_brings_the_end_back() {
        show()
        isThere("End of the season")
        rule.onNodeWithContentDescription("Lead over the second. Norris leads Verstappen by 16 pts").performScrollTo()
            .performTouchInput { click(percentOffset(0.05f, 0.5f)) }
        isThere("After round 1")
        isSaid("1. Verstappen, 25 points")
        rule.onNodeWithText("See the latest").performScrollTo().performClick()
        isThere("End of the season")
        isSaid("1. Norris, 126 points")
    }

    @Test fun without_a_driver_the_others_move_up() {
        show()
        rule.onNodeWithText("Everyone races").performScrollTo().performClick()
        rule.onNode(isToggleable() and hasText("Norris")).performClick().assertIsOn()
        rule.onNode(isToggleable() and hasText("Norris")).performClick().assertIsOff()
        rule.onNodeWithText("Without Norris").performClick() // the champion has a shortcut
        rule.onNode(isToggleable() and hasText("Norris")).assertIsOn()
        rule.onNode(isToggleable() and hasText("McLaren")).assertIsOff()
        Espresso.pressBack()
        isThere("The ones behind move up")
        rule.onNodeWithContentDescription("1. Verstappen", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Norris", substring = true).assertDoesNotExist()
        isThere("It is a recount")
    }

    @Test fun without_anybody_there_is_no_championship() {
        show()
        rule.onNodeWithText("Everyone races").performScrollTo().performClick()
        for (team in listOf("McLaren", "Red Bull", "Ferrari")) rule.onNode(isToggleable() and hasText(team)).performScrollTo().performClick()
        rule.onNode(isToggleable() and hasText("Norris")).assertIsOn().assertIsNotEnabled()
        Espresso.pressBack()
        isThere("There is nobody left to race.")
    }

    @Test fun from_start_to_finish_and_in_the_middle_of_the_year() {
        show(copy(until = 2))
        isThere("Verstappen leads since the start")
        rule.onNodeWithText("led the championship", substring = true).assertDoesNotExist()
    }

    @Test fun the_lead_taken_in_the_last_race() {
        show(copy(rounds = (1..4).toList(), until = 4))
        isThere("Norris took the lead in the last race")
    }

    @Test fun another_official_champion() {
        show(copy(drivers = listOf("Verstappen", "Norris", "Leclerc", "Piastri", "Pérez", "Lawson")))
        isThere("Official champion: Verstappen")
    }

    @Test fun with_large_text() {
        show(fontScale = 1.5f)
        isSaid("2. Verstappen, 105 points")
        isThere("Count every race")
    }
}
