package com.example.motorsportstats

import com.example.motorsportstats.components.sessionResults.previewResult
import com.example.motorsportstats.components.standings.f1.mockedDrivers
import com.example.motorsportstats.ui.theme.red400
import java.io.File
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.components.commons.DriverPhoto
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.driver.DriverCard
import com.example.motorsportstats.home.LastRaceReport
import com.example.motorsportstats.raceReport.RaceReportContent
import com.example.motorsportstats.raceReport.previewReport
import com.example.motorsportstats.season.WinnerCard
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.user.FavoriteDriverData
import com.example.motorsportstats.user.favoriteDriver
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DriverPhotoTest {
    @get:Rule val rule = createComposeRule()
    private val fangio = Driver(givenName = "Juan", familyName = "Fangio")

    private fun hasInitials(initials: String, screen: @Composable () -> Unit) {
        rule.setContent { screen() }
        rule.onNodeWithTag(initials, useUnmergedTree = true).assertIsDisplayed()
    }

    private fun seesTheLetters(url: String): Boolean {
        rule.setContent { DriverPhoto(fangio, url, Modifier.size(120.dp, 160.dp)) }
        Thread.sleep(1000) // the picture loads out of the test's clock
        val image = rule.onNodeWithTag("JF").captureToImage().asAndroidBitmap()
        return (0 until image.width).any { x -> (0 until image.height).any { y -> image.getPixel(x, y) == charcoal.toArgb() } }
    }

    @Test fun without_a_photo_there_are_initials() = assertEquals(true, seesTheLetters(""))
    @Test fun with_a_photo_that_fails_there_are_initials() = assertEquals(true, seesTheLetters("file:///missing.jpg"))
    @Test fun a_photo_covers_the_initials() {
        val photo = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "photo.png")
        photo.outputStream().use { Bitmap.createBitmap(intArrayOf(red400.toArgb()), 1, 1, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertEquals(false, seesTheLetters("file://${photo.path}"))
    }

    @Test fun the_page_of_the_driver() = hasInitials("JF") { DriverCard(fangio, handleFavorite = {}, onNavigate = {}) }
    @Test fun the_winners_of_the_season() = hasInitials("JF") { WinnerCard(mockedDrivers.first().copy(Driver = fangio), loadPhoto = { "" }, onClick = {}) }
    @Test fun the_report() = hasInitials("MV") { RaceReportContent(previewReport, photoUrl = "", onNavigate = {}) }
    @Test fun home() = hasInitials("JF") { LastRaceReport({}, Race(season = "1957", round = "6", Results = listOf(previewResult.copy(Driver = fangio))), previewReport, "") }
    @Test fun the_favorite() = hasInitials("CL") {
        FavoriteDriverData(favoriteDriver, races = emptyList(), isLoading = false, isError = false, onNavigate = {}, retryCall = {})
    }
}
