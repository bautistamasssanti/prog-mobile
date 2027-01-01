package com.example.motorsportstats.components.standings.f1

import com.example.motorsportstats.components.standings.StandingRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.navigation.MotorsportStatsScreen

import com.example.motorsportstats.ui.theme.XSLineWidth
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver

@Composable
fun DriverStandings(
    onNavigate: (String) -> Unit,
    standings: List<DriverStanding>
){
    LazyColumn (
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth()
    ){
        itemsIndexed(standings) { index, standing ->
            DriverStanding(
                onNavigate,
                standing,
            )
            if (index != standings.lastIndex) {
                HorizontalDivider(
                    thickness = XSLineWidth,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
fun DriverStanding(
    onNavigate: (String) -> Unit,
    standing: DriverStanding,
) = StandingRow(
    position = if (standing.positionText != "-") standing.positionText else stringResource(R.string.not_qualified),
    name = "${standing.Driver.givenName} ${standing.Driver.familyName}",
    points = standing.points,
    onClick = { onNavigate(MotorsportStatsScreen.Driver.name + "/${standing.Driver.driverId}") },
    detail = standing.Constructors[0].name,
)

val mockedDrivers = listOf(
    DriverStanding(
        position = "1",
        positionText = "1",
        points = "125",
        wins = "3",
        Driver = Driver(
            driverId = "leclerc",
            givenName = "Charles",
            familyName = "Leclerc"
        ),
        Constructors = listOf(
            Constructor(
                constructorId = "ferrari",
                url = "",
                name = "Ferrari",
                nationality = "Italian"
            )
        )
    ),
    DriverStanding(
        position = "2",
        positionText = "2",
        points = "90",
        wins = "2",
        Driver = Driver(
            driverId = "hamilton",
            givenName = "Lewis",
            familyName = "Hamilton"
        ),
        Constructors = listOf(
            Constructor(
                constructorId = "ferrari",
                url = "",
                name = "Ferrari",
                nationality = "Italian"
            )
        )
    )
)

@Preview(showBackground = true)
@Composable
fun PreviewDriverStandings() {
    DriverStandings(
        onNavigate = {},
        standings = mockedDrivers
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewDriverStanding() {
    val mockDriverStanding = mockedDrivers[0]

    DriverStanding(
        onNavigate = {},
        standing = mockDriverStanding
    )
}