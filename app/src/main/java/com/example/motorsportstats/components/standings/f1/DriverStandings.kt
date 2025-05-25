package com.example.motorsportstats.components.standings.f1

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.navigation.MotorsportStatsScreen

import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.red400
import androidx.compose.material3.Icon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.ui.theme.seaShell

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
){
    Row (
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding)
            .clickable {
                onNavigate(MotorsportStatsScreen.Driver.name + "/${standing.Driver.driverId}")
            }
    ) {
        Box(
            modifier = Modifier
                .weight(0.1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (standing.positionText != "-") {standing.positionText} else {
                    stringResource(R.string.not_qualified)},
                style = MaterialTheme.typography.titleLarge
            )
        }
        VerticalDivider(
            thickness = XSLineWidth,
            color = red400
        )
        Row (
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .weight(0.6f)
        ){
            Column (
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Text(
                    text = standing.Driver.givenName + " " + standing.Driver.familyName,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = standing.Constructors[0].name,
                )
            }
        }
        Row (
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .weight(0.3f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(MRadius))
                    .background(color = red400)
                    .padding(SPadding)
                    .weight(0.5f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = standing.points,
                    color = seaShell
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier
                    .weight(0.4f)
            )

        }
    }
}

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