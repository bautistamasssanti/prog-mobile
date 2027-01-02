package com.example.motorsportstats.components.commons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.ui.theme.DriverPhotoHeight
import com.example.motorsportstats.ui.theme.DriverPhotoWidth
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.seaShell

/** The initials stay if there is no photo. The size and the shape come in [modifier]. */
@Composable
fun DriverPhoto(driver: Driver, url: String, modifier: Modifier = Modifier) {
    val initials = driver.givenName.take(1) + driver.familyName.take(1)
    Box(
        modifier = modifier
            .background(seaShell)
            .clearAndSetSemantics { testTag = initials }, // not read: the text next to it already names the driver
        contentAlignment = Alignment.Center,
    ) {
        Text(text = initials, style = MaterialTheme.typography.displaySmall, color = charcoal)
        AsyncImage(
            model = url.ifEmpty { null },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter, // faces are at the top
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Preview
@Composable
fun DriverPhotoPreview() {
    DriverPhoto(Driver(givenName = "Juan", familyName = "Fangio"), url = "", modifier = Modifier.size(DriverPhotoWidth, DriverPhotoHeight))
}
