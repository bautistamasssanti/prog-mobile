package com.example.motorsportstats

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

    private fun show(first: LocalDate, vararg drivers: DriverStanding, teams: Boolean = true) = rule.setContent {
        SeasonCard(
            onNavigate = { opened += it },
            season = 2025,
            raceWeekends = List(3) {
                val date = first.plusWeeks(it.toLong()).toString()
                RaceWeekend(season = "2025", round = "${it + 1}", raceName = "Race", date = date, Sprint = if (it == 0) Session(date, "") else null)
            },
            driverStandings = drivers.toList(),
            constructorStandings = if (teams) listOf(
                ConstructorStanding("1", "1", "9", "1", Constructor(constructorId = "mclaren", name = "McLaren"))
            ) else emptyList(),
        )
    }

    @Test fun finished_season_opens_champions_and_top_winner() {
        show(LocalDate.of(2025, 3, 16), driver("Norris", "423", "7"), driver("Verstappen", "421", "8"))
        rule.onNodeWithText("3 races · 1 sprint").assertExists()
        rule.onNodeWithText("2 different winners").assertExists()
        rule.onNodeWithText("Drivers champion: Mr Norris, by 2 points").performClick()
        rule.onNodeWithText("Constructors champion: McLaren").performClick()
        rule.onNodeWithText("Most wins: Mr Verstappen, 8").performClick()
        assertEquals(listOf("Driver/norris", "Constructor/mclaren", "Driver/verstappen"), opened)
    }

    @Test fun season_in_progress_has_leaders_and_tied_winners() {
        show(LocalDate.now().minusWeeks(1).minusDays(1), driver("A", "26", "1"), driver("B", "25", "1"), teams = false)
        rule.onNodeWithText("Round 2 of 3 · 1 sprint").assertExists()
        rule.onNodeWithText("Drivers leader: Mr A, by 1 point").assertExists()
        rule.onNodeWithText("Most wins: 2 drivers, 1 each").assertExists()
        rule.onNodeWithText("Constructors", substring = true).assertDoesNotExist()
    }
}
