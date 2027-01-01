package com.example.motorsportstats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.motorsportstats.components.standings.f1.Standings
import com.example.motorsportstats.components.standings.f1.mockedDrivers
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StandingsTest {
    @get:Rule val rule = createComposeRule()
    private val opened = mutableListOf<String>()

    private fun team(id: String, position: String) = ConstructorStanding(position, position, "50", "0", Constructor(constructorId = id, name = id.uppercase()))

    private fun show(vararg teams: ConstructorStanding): StateRestorationTester {
        val tester = StateRestorationTester(rule)
        tester.setContent { Standings({ opened += it }, mockedDrivers, teams.toList(), round = "5") }
        return tester
    }

    @Test fun a_driver_opens_its_screen() {
        show(team("a", "1"))
        val driver = mockedDrivers.first()
        rule.onNodeWithText("Standings after round 5").assertIsDisplayed()
        rule.onNode(hasText("${driver.Driver.givenName} ${driver.Driver.familyName}") and hasText(driver.Constructors[0].name) and hasText(driver.points)).performClick()
        assertEquals(listOf("Driver/${driver.Driver.driverId}"), opened)
    }

    @Test fun the_choice_is_kept_when_the_phone_turns() {
        val tester = show(team("a", "1"), team("b", "E"))
        rule.onNodeWithText("Constructors").performClick()
        tester.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Constructors").assertIsSelected()
        rule.onNode(hasText("DSQ") and hasText("B")).performClick()
        assertEquals(listOf("Constructor/b"), opened)
    }

    @Test fun without_places_only_the_names_are_shown() {
        show(team("a", "-"))
        rule.onNodeWithText("Constructors").performClick()
        rule.onNodeWithText("A").assertIsDisplayed()
        rule.onNodeWithText("50").assertDoesNotExist()
    }
}
