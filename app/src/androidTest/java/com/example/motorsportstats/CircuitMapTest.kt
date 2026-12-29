package com.example.motorsportstats

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.decode.DataSource
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.SuccessResult
import com.example.motorsportstats.raceWeekend.CircuitMap
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(DelicateCoilApi::class)
class CircuitMapTest {
    @get:Rule val rule = createComposeRule()
    private val requested = mutableListOf<String>()

    @After fun restore() = SingletonImageLoader.reset()

    private fun show(works: (String) -> Boolean) {
        val interceptor = Interceptor { chain ->
            val url = chain.request.data as String
            requested += url
            if (works(url)) {
                val image = Bitmap.createBitmap(330, 200, Bitmap.Config.ARGB_8888).asImage()
                SuccessResult(image, chain.request, DataSource.NETWORK)
            } else {
                ErrorResult(null, chain.request, Exception("no image"))
            }
        }
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(InstrumentationRegistry.getInstrumentation().targetContext)
                .components { add(interceptor) }
                .build()
        )
        rule.setContent { CircuitMap(imageUrl = "https://x/330px-Monza.png", circuitName = "Monza") }
        rule.waitForIdle()
    }

    @Test fun uses_the_sharp_image() {
        show { true }
        rule.onNodeWithContentDescription("Circuit map: Monza").assertIsDisplayed()
        assertEquals(listOf("https://x/960px-Monza.png"), requested)
    }

    @Test fun falls_back_to_the_original_image() {
        show { "330px" in it }
        rule.waitUntil { requested.size == 2 }
        rule.onNodeWithContentDescription("Circuit map: Monza").assertIsDisplayed()
        assertEquals("https://x/330px-Monza.png", requested.last())
    }

    @Test fun leaves_no_empty_panel_if_both_fail() {
        show { false }
        rule.waitUntil { requested.size == 2 }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Circuit map: Monza").assertDoesNotExist()
    }
}
