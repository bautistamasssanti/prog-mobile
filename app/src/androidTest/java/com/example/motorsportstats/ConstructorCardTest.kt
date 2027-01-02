package com.example.motorsportstats

import java.io.File
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.motorsportstats.constructor.ConstructorCard
import com.example.motorsportstats.data.f1.Constructor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ConstructorCardTest {
    @get:Rule val rule = createComposeRule()
    private var opened = ""
    private val browser = object : UriHandler {
        override fun openUri(uri: String) { opened = uri }
    }

    private fun show(imageUrl: String) = rule.setContent {
        CompositionLocalProvider(LocalUriHandler provides browser) {
            ConstructorCard(Constructor(name = "Lotus-Climax", nationality = "British"), imageUrl, handleFavorite = {}, onNavigate = {})
        }
    }

    @Test fun the_credit_opens_the_page_of_the_logo() {
        val logo = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "Logo.png")
        logo.outputStream().use { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        show("file://${logo.path}")
        Thread.sleep(1000) // it loads out of the test's clock, and a failure would hide the credit
        rule.onNodeWithText("Logo: Wikipedia").performClick()
        assertEquals("https://en.wikipedia.org/wiki/File:Logo.png", opened)
    }

    @Test fun without_a_logo_there_is_only_the_name() {
        show("")
        rule.onNodeWithText("Lotus-Climax").assertIsDisplayed()
        rule.onNodeWithText("Logo: Wikipedia").assertDoesNotExist()
    }

    @Test fun a_logo_that_fails_leaves_no_credit() {
        show("file:///missing.png")
        rule.waitUntil(5000) { rule.onAllNodesWithText("Logo: Wikipedia").fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Lotus-Climax").assertIsDisplayed()
    }
}
