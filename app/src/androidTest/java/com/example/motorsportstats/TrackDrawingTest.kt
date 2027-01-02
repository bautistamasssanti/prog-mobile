package com.example.motorsportstats

import com.example.motorsportstats.apiManager.createHttpClient
import com.example.motorsportstats.apiManager.createApiService
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.motorsportstats.functions.Track
import com.example.motorsportstats.raceWeekend.TrackDrawing
import com.example.motorsportstats.storage.Tracks
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TrackDrawingTest {
    @get:Rule val rule = createComposeRule()

    private fun show(track: Track) = rule.setContent { Box(Modifier.width(300.dp)) { TrackDrawing(track, "Monza") } }

    @Test fun it_says_the_years() {
        show(Track("M 0 0 L 400 0 L 400 100 Z", "since 2000"))
        rule.onNodeWithContentDescription("Circuit map: Monza, Layout used since 2000").assertIsDisplayed()
    }

    @Test fun without_years_it_says_nothing_about_them() {
        show(Track("M 0 0 L 400 0 L 400 100 Z", null))
        rule.onNodeWithContentDescription("Circuit map: Monza").assertIsDisplayed()
    }

    @Test fun a_tall_one_does_not_push_the_rest_down() {
        show(Track("M 0 0 L 50 0 L 50 500 Z", null))
        val bounds = rule.onNodeWithContentDescription("Circuit map: Monza").getBoundsInRoot()
        assertTrue("${bounds.bottom - bounds.top}", bounds.bottom - bounds.top <= 253.dp) // 220 and the padding
    }

    @Test fun the_app_has_the_file() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tracks = Tracks(context, createApiService(createHttpClient(context.cacheDir), "https://localhost/"))
        assertEquals(listOf(4, 0), listOf("hockenheimring", "nowhere").map { tracks.layoutsOf(it).size })
    }
}
