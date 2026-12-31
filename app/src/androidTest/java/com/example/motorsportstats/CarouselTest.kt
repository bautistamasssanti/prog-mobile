package com.example.motorsportstats

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.components.carousel.Carousel
import com.example.motorsportstats.components.sessionResults.RaceResults
import com.example.motorsportstats.components.sessionResults.previewResult
import com.example.motorsportstats.ui.theme.SCardHeight
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CarouselTest {
    @get:Rule val rule = createComposeRule()
    private var widthDp by mutableIntStateOf(400)

    /** The test phone is upright, so its width is made to be 850 dp and the cards take [widthDp] of them. */
    private fun show(fontScale: Float = 1f, vararg items: @Composable () -> Unit) = rule.setContent {
        val density = LocalContext.current.resources.displayMetrics.widthPixels / 850f
        CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
            Carousel(items = items.toList(), modifier = Modifier.width(widthDp.dp), pageSize = SCardHeight)
        }
    }

    private fun swipe() = rule.onNode(hasScrollAction()).performTouchInput { swipeLeft() }

    @Test fun upright_there_is_one_card_and_on_its_side_two() {
        show(1f, { Text("Race") }, { Text("Qualifying") }, { Text("Practice") })
        rule.onNodeWithText("Race").assertIsDisplayed()
        rule.onNodeWithText("Qualifying").assertIsNotDisplayed()

        widthDp = 850
        rule.onNodeWithText("Race").assertIsDisplayed()
        rule.onNodeWithText("Qualifying").assertIsDisplayed()
        swipe()
        rule.onNodeWithText("Practice").assertIsDisplayed()
    }

    @Test fun turning_the_phone_on_the_last_card_does_not_leave_an_empty_page() {
        show(1f, { Text("Race") }, { Text("Qualifying") }, { Text("Practice") })
        repeat(2) { swipe(); rule.waitForIdle() }
        rule.onNodeWithText("Practice").assertIsDisplayed()
        widthDp = 850
        rule.onNodeWithText("Practice").assertIsDisplayed()
    }

    @Test fun with_two_cards_and_large_text_the_times_go_below_the_name() {
        widthDp = 850
        show(1.5f, { RaceResults("Feature race", listOf(previewResult)) {} }, { Text("Qualifying") })
        fun bounds(text: String) = rule.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
        assertTrue(bounds("Fastest lap:").top >= bounds("McLaren").bottom)
    }
}
