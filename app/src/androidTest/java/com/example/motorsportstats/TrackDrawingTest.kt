package com.example.motorsportstats

import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.Response
import okhttp3.Protocol
import okhttp3.OkHttpClient
import java.io.File
import androidx.compose.ui.graphics.vector.PathParser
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

    /** If one of them did not, the weekly update would never work. */
    @Test fun the_files_pass_their_own_checks() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fun asset(name: String) = context.assets.open(name).reader().use { it.readText() }
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("")
                .body(asset(chain.request().url.pathSegments.last()).toResponseBody()).build()
        }.build()
        val folder = File(context.cacheDir, "circuits_test").apply { deleteRecursively() }
        Tracks(folder, createApiService(client, "https://localhost/"), { PathParser().parsePathString(it) }, ::asset).update()
        assertEquals(setOf("tracks.json", "laps.json"), folder.list()!!.toSet())
        folder.deleteRecursively()
        Unit
    }
}
