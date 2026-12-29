package com.example.motorsportstats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.season.RaceCards
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class RaceCardsTest {
    @get:Rule val rule = createComposeRule()
    private val opened = mutableListOf<String>()

    /** 20 races, one per week, starting on the given date. */
    private fun show(first: LocalDate) = rule.setContent {
        RaceCards(
            raceWeekends = List(20) {
                RaceWeekend(season = "2025", round = "${it + 1}", raceName = "Race ${it + 1}", date = "${first.plusWeeks(it.toLong())}")
            },
            loadMap = { "" },
            onNavigate = { opened += it },
        )
    }

    @Test fun every_race_opens_its_own_screen() {
        show(LocalDate.of(2025, 3, 16))
        rule.onNodeWithText("Race 1").assertIsDisplayed()
        for (round in listOf(12, 20, 1)) {
            rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Race $round"))
            rule.onNodeWithText("Race $round").performClick()
        }
        assertEquals(listOf(12, 20, 1).map { "RaceWeekend/2025/$it" }, opened)
    }

    @Test fun the_current_season_starts_at_the_next_race() {
        show(LocalDate.now().minusWeeks(9).minusDays(1))
        rule.onNodeWithText("Race 11").assertIsDisplayed()
        rule.onNodeWithText("Race 9").assertDoesNotExist()
        rule.onNodeWithText("Race 12").assertExists()
    }
}
