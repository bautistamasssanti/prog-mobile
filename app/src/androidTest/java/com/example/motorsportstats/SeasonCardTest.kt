package com.example.motorsportstats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.season.SeasonCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class SeasonCardTest {
    @get:Rule val rule = createComposeRule()
    private val opened = mutableListOf<String>()

    private fun driver(name: String, points: String, wins: String) =
        DriverStanding("1", "1", points, wins, Driver(driverId = name.lowercase(), givenName = "Mr", familyName = name), emptyList())

    private fun show(first: LocalDate, vararg drivers: DriverStanding, teams: Boolean = true, seasons: List<Int> = emptyList()) = rule.setContent {
        SeasonCard(
            onNavigate = { opened += it },
            season = 2025,
            seasons = seasons,
            raceWeekends = List(3) {
                val date = first.plusWeeks(it.toLong()).toString()
                RaceWeekend(season = "2025", round = "${it + 1}", raceName = "Race", date = date, Sprint = if (it == 0) Session(date, "") else null)
            },
            driverStandings = drivers.toList(),
            constructorStandings = if (teams) listOf(
                ConstructorStanding("1", "1", "9", "1", Constructor(constructorId = "mclaren", name = "McLaren"))
            ) else emptyList(),
            loadPhoto = { "" },
        )
    }

    @Test fun finished_season_opens_champions_and_top_winner() {
        show(LocalDate.of(2025, 3, 16), driver("Norris", "423", "7"), driver("Verstappen", "421", "8"))
        rule.onNodeWithText("3 races · 1 sprint").assertExists()
        rule.onNodeWithText("2 different winners").assertExists()
        rule.onNodeWithText("Drivers champion: Mr Norris").performClick()
        rule.onNodeWithText("Constructors champion: McLaren").performClick()
        rule.onNodeWithText("Most wins: Mr Verstappen, 8").performClick()
        assertEquals(listOf("Driver/norris", "Constructor/mclaren", "Driver/verstappen"), opened)
    }

    @Test fun the_analysis_opens_once_there_is_a_race() {
        show(LocalDate.of(2025, 3, 16), driver("Norris", "423", "7"))
        rule.onNodeWithText("Season analysis").performClick()
        assertEquals(listOf("SeasonAnalysis/2025"), opened)
    }

    @Test fun before_the_first_race_there_is_no_analysis() {
        show(LocalDate.now().plusDays(3), driver("Norris", "0", "0"))
        rule.onNodeWithText("Season analysis").assertDoesNotExist()
    }

    @Test fun winners_open_in_a_sheet_and_lead_to_the_driver() {
        show(LocalDate.of(2025, 3, 16), driver("Norris", "423", "7"), driver("Verstappen", "421", "8"), driver("Stroll", "33", "0"))
        rule.onNodeWithText("2 different winners").performClick()
        rule.onNodeWithText("2025 winners").assertExists()
        rule.onNodeWithText("Mr Verstappen").assertIsDisplayed()
        rule.onNodeWithText("8 wins").assertIsDisplayed()
        rule.onNodeWithText("Mr Stroll").assertDoesNotExist()
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Mr Norris"))
        rule.onNodeWithText("Mr Norris").performClick()
        assertEquals(listOf("Driver/norris"), opened)
        rule.onNodeWithText("2025 winners").assertDoesNotExist()
    }

    @Test fun tied_winners_open_the_same_sheet() {
        show(LocalDate.of(2025, 3, 16), driver("A", "26", "1"), driver("B", "25", "1"))
        rule.onNodeWithText("Most wins: 2 drivers, 1 each").performClick()
        rule.onNodeWithText("2025 winners").assertExists()
    }

    @Test fun goes_to_the_previous_and_the_next_season() {
        show(LocalDate.of(2025, 3, 16), seasons = listOf(2024, 2025, 2026))
        rule.onNodeWithText("2024 season").performClick()
        rule.onNodeWithText("2026 season").performClick()
        assertEquals(listOf("Season/2024", "Season/2026"), opened)
    }

    @Test fun the_last_season_has_no_next_one() {
        show(LocalDate.of(2025, 3, 16), seasons = listOf(2024, 2025))
        rule.onNodeWithText("Previous").assertExists()
        rule.onNodeWithText("Next").assertDoesNotExist()
    }

    @Test fun season_in_progress_has_leaders_and_tied_winners() {
        show(LocalDate.now().minusWeeks(1).minusDays(1), driver("A", "26", "1"), driver("B", "25", "1"), teams = false)
        rule.onNodeWithText("Round 2 of 3 · 1 sprint").assertExists()
        rule.onNodeWithText("Drivers leader: Mr A").assertExists()
        rule.onNodeWithText("Most wins: 2 drivers, 1 each").assertExists()
        rule.onNodeWithText("Constructors", substring = true).assertDoesNotExist()
    }
}
