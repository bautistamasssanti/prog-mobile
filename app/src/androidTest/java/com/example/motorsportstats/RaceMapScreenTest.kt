package com.example.motorsportstats

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.example.motorsportstats.data.f1.race.Line
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.raceMap.Playback
import com.example.motorsportstats.raceMap.RaceMapContent
import com.example.motorsportstats.raceMap.previewLappedRaceMap
import com.example.motorsportstats.raceMap.previewRaceMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RaceMapScreenTest {
    @get:Rule val rule = createComposeRule()
    private val playback = Playback(1, 5).apply { isPlaying = false }

    private fun show(map: RaceMap = previewRaceMap, fontScale: Float = 1f, modifier: Modifier = Modifier) = rule.setContent {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            Box(modifier) { RaceMapContent("British Grand Prix 2024", map, playback) }
        }
    }

    private fun goTo(lap: Double) = rule.runOnIdle {
        playback.jumpTo(1)
        playback.speed = 1.0
        playback.advance((lap - 1) * 10)
    }

    /** The chart next to the table also names them. */
    private fun row(name: String) = rule.onNode(hasContentDescription(name, substring = true) and hasClickAction())
    private fun openTable() = rule.onRoot().performTouchInput { swipeLeft() }
    private fun top(start: String) = rule.onNodeWithContentDescription(start, substring = true).getBoundsInRoot().top

    @Test fun the_map_tells_an_overtake_for_two_seconds() {
        show()
        goTo(3.4)
        rule.onNodeWithText("Hamilton passes Verstappen").assertDoesNotExist()
        goTo(3.6)
        rule.onNodeWithText("Hamilton passes Verstappen").assertIsDisplayed()
        rule.onNodeWithContentDescription("Lap 3. 1 Russell, 2 Hamilton, 3 Verstappen").assertExists()
        goTo(3.8)
        rule.onNodeWithText("Hamilton passes Verstappen").assertDoesNotExist()
        goTo(3.6)
        rule.runOnIdle { playback.speed = 4.0 }
        rule.onNodeWithText("Hamilton passes Verstappen").assertDoesNotExist()
    }

    @Test fun the_table_moves_the_rows_and_tells_the_pits_and_who_is_out() {
        show()
        openTable()
        goTo(3.4)
        assertTrue(top("Verstappen, Medium") < top("Hamilton, Soft"))
        goTo(3.6)
        assertTrue(top("Hamilton, Soft") < top("Verstappen, Medium"))
        rule.onNodeWithContentDescription("4, Norris, Intermediate").assertIsDisplayed()
        goTo(5.1)
        rule.onNodeWithContentDescription("3, Verstappen, Medium, PIT").assertIsDisplayed()
        rule.onNodeWithContentDescription("4, Norris, Intermediate, OUT").assertIsDisplayed()
        rule.onNodeWithText("Penalties and disqualifications after the race", substring = true).assertIsDisplayed()
    }

    @Test fun the_controls_move_the_same_clock() {
        show()
        rule.onNode(hasStateDescription("Lap 1 of 5")).performSemanticsAction(SemanticsActions.SetProgress) { it(4.2f) }
        rule.runOnIdle { assertEquals(4.0, playback.lap, 0.0) }
        rule.onNodeWithText("Lap 4 of 5").assertIsDisplayed()
        rule.onNodeWithText("Safety car").assertIsDisplayed()

        rule.onNodeWithContentDescription("1× speed").performClick()
        rule.onNode(hasText("1×") and isSelectable()).assertIsSelected()
        rule.onNodeWithText("0.25×").performClick()
        rule.runOnIdle { assertEquals(0.25, playback.speed, 0.0) }
        rule.onNodeWithText("8×").assertDoesNotExist()
        rule.onNodeWithContentDescription("0.25× speed").assertIsDisplayed()
        rule.onNodeWithContentDescription("Play").performClick()
        rule.onNodeWithContentDescription("Pause").performClick()
        rule.runOnIdle { assertEquals(false, playback.isPlaying) }
    }

    @Test fun on_its_side_the_controls_leave_the_height_to_the_map() {
        show(modifier = Modifier.size(400.dp, 260.dp))
        val map = rule.onNodeWithContentDescription("Lap 1. 1 Russell", substring = true).getBoundsInRoot()
        assertTrue("${map.height}", map.height > 100.dp)
        assertTrue(rule.onNodeWithContentDescription("Play").getBoundsInRoot().left > map.right)
    }

    @Test fun the_map_explains_the_darker_cars_only_when_there_are_some() {
        show(previewLappedRaceMap)
        goTo(4.0)
        rule.onNodeWithText("Darker: lapped cars").assertDoesNotExist()
        goTo(4.8)
        rule.onNodeWithText("Darker: lapped cars").assertIsDisplayed()
    }

    @Test fun the_leaders_are_evenly_spaced_and_the_lap_is_in_line_with_the_speed() {
        show()
        rule.runOnIdle { playback.jumpTo(4) }
        val (first, second, third) = listOf("RUS", "HAM", "VER").map { rule.onNodeWithText(it, useUnmergedTree = true).getBoundsInRoot().let { name -> (name.left + name.right) / 2 } }
        assertEquals((second - first).value, (third - second).value, 1f)
        fun middle(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot().let { (it.top + it.bottom) / 2 }
        assertEquals(middle("Lap 4 of 5").value, middle("1×").value, 1f)
        assertEquals(middle("Safety car").value, middle("1×").value, 1f)
    }

    /** In the first moment of the third lap Russell is on the line, and nobody else is near. */
    private fun tapRussell(aside: Dp = 0.dp) = rule.onNodeWithContentDescription("Lap 3. 1 Russell", substring = true).performTouchInput {
        val margin = 20.dp.toPx()
        val (x, y) = previewRaceMap.circuit!!.fitIn((width - margin * 2).toDouble(), (height - margin * 2).toDouble()).at(0.0)
        click(Offset(x.toFloat() + margin + aside.toPx(), y.toFloat() + margin))
    }

    @Test fun a_driver_is_highlighted_from_the_map_or_the_table_one_at_a_time() {
        show()
        rule.runOnIdle { playback.jumpTo(3) }
        tapRussell(aside = 10.dp) // it does not have to be exact
        openTable()
        rule.onNodeWithContentDescription("1, Russell", substring = true).assertIsSelected()

        row("Norris").performClick().assertIsSelected()
        rule.onNodeWithContentDescription("1, Russell", substring = true).assertIsNotSelected().performClick()
        rule.onRoot().performTouchInput { swipeRight() }
        tapRussell()
        openTable()
        rule.onNodeWithContentDescription("1, Russell", substring = true).assertIsNotSelected()
        row("Norris").assertIsNotSelected()
    }

    @Test fun without_outline_there_is_only_the_table() {
        show(RaceMap(26, 57, emptyList(), null, emptyList(), previewLine, emptyList(), emptyMap()))
        rule.onNodeWithText("Laps 1–25 are not available").assertIsDisplayed()
        rule.onNodeWithText("Penalties and disqualifications after the race", substring = true).assertIsDisplayed()
    }

    @Test fun the_gaps_go_to_the_lap_that_is_touched() {
        show()
        openTable()
        row("Verstappen").performClick()
        rule.onRoot().performTouchInput { swipeLeft() }
        rule.onNodeWithText("Dashed: second car of a team", substring = true).assertExists()
        rule.onNodeWithText("HAM passed VER").assertExists()
        rule.onNodeWithText("Undercut, laps 3 and 4 · Long stop · Safety car", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("○ Pit stops of Verstappen").assertExists()
        rule.onNodeWithContentDescription("Russell 0.0 s, Hamilton 15.0 s, Verstappen 20.0 s, Norris OUT", substring = true)
            .performTouchInput { click(Offset(width / 2f, height / 2f)) }
        rule.runOnIdle { assertEquals(3.0, playback.lap, 0.0) }
        rule.onNodeWithText("Lap 3 of 5").assertIsDisplayed()
    }

    @Test fun with_large_text_the_table_still_reaches_the_last_one() {
        show(fontScale = 2f)
        openTable()
        rule.onNodeWithContentDescription("4, Norris", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("1× speed").assertIsDisplayed()
    }

    private val previewLine = Line(doubleArrayOf(26.0, 58.0), doubleArrayOf(0.0, 3200.0))
}
