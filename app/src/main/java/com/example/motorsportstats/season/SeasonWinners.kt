package com.example.motorsportstats.season

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.example.motorsportstats.R
import com.example.motorsportstats.components.standings.f1.mockedDrivers
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.ui.theme.DriverPhotoHeight
import com.example.motorsportstats.ui.theme.DriverPhotoWidth
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.MLSpacing
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.WinnerCardWidth
import com.example.motorsportstats.ui.theme.XLPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WinnersSheet(
    season: Int,
    winners: List<DriverStanding>,
    loadPhoto: suspend (Driver) -> String,
    onOpenDriver: (Driver) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Text(
            text = stringResource(R.string.season_winners, season),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = LPadding),
        )
        HorizontalDivider(thickness = XSLineWidth, color = red400, modifier = Modifier.padding(horizontal = LPadding))
        WinnerCards(winners, loadPhoto, onOpenDriver)
    }
}

@Composable
fun WinnerCards(
    winners: List<DriverStanding>,
    loadPhoto: suspend (Driver) -> String,
    onOpenDriver: (Driver) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(start = MPadding, end = MPadding, top = LPadding, bottom = XLPadding),
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
    ) {
        items(winners) { winner ->
            WinnerCard(winner, loadPhoto, onClick = { onOpenDriver(winner.Driver) })
        }
    }
}

@Composable
fun WinnerCard(
    winner: DriverStanding,
    loadPhoto: suspend (Driver) -> String,
    onClick: () -> Unit,
) {
    val driver = winner.Driver
    // Only the cards on screen ask for their photo
    val photoUrl by produceState("", driver.driverId) { value = loadPhoto(driver) }
    val wins = winner.wins.toIntOrNull() ?: 0
    Card(
        onClick = onClick,
        modifier = Modifier.width(WinnerCardWidth),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.padding(MPadding),
            horizontalArrangement = Arrangement.spacedBy(MLSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(DriverPhotoWidth, DriverPhotoHeight)
                    .clip(RoundedCornerShape(LRadius))
                    .background(seaShell)
                    .clearAndSetSemantics {}, // the text next to it already names the driver
                contentAlignment = Alignment.Center,
            ) {
                // Stays visible if there is no photo
                Text(
                    text = "${driver.givenName.take(1)}${driver.familyName.take(1)}",
                    style = MaterialTheme.typography.displaySmall,
                    color = charcoal,
                )
                AsyncImage(
                    model = photoUrl.ifEmpty { null },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter, // faces are at the top
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(SSpacing)) {
                Text(
                    text = "${driver.givenName} ${driver.familyName}",
                    style = MaterialTheme.typography.titleLarge,
                )
                HorizontalDivider(thickness = XSLineWidth, color = red400)
                // Every team of that season: the API doesn't say which one they won with
                Text(text = winner.Constructors.joinToString { it.name })
                Text(
                    text = pluralStringResource(R.plurals.wins, wins, wins),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WinnerCardsPreview() {
    WinnerCards(winners = mockedDrivers, loadPhoto = { "" }, onOpenDriver = {})
}

@Preview(showBackground = true)
@Composable
fun WinnerCardPreview() {
    WinnerCard(
        winner = mockedDrivers.first(),
        loadPhoto = { "https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d5/Charles_Leclerc_at_the_2026_Cannes_Film_Festival_%28cropped%29.jpg/330px-Charles_Leclerc_at_the_2026_Cannes_Film_Festival_%28cropped%29.jpg" },
        onClick = {},
    )
}

@Preview(showBackground = true)
@Composable
fun WinnersSheetPreview() {
    WinnersSheet(season = 2025, winners = mockedDrivers, loadPhoto = { "" }, onOpenDriver = {}, onDismiss = {})
}
