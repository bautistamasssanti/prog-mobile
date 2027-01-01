package com.example.motorsportstats.components.standings.f1

import com.example.motorsportstats.components.standings.StandingRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme

import androidx.compose.runtime.Composable

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.ui.theme.XSLineWidth


@Composable
fun ConstructorStandings(
    onNavigate: (String) -> Unit,
    standings: List<ConstructorStanding>
) {
    val isConstructorStandingsAvailable = standings.firstOrNull()?.positionText != "-"
    LazyColumn (
        modifier = Modifier
        .fillMaxHeight()
    ){
        itemsIndexed(standings) { index, standing ->
            ConstructorStanding(
                onNavigate,
                standing = standing,
                championshipAvailable = isConstructorStandingsAvailable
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
fun ConstructorStanding(
    onNavigate: (String) -> Unit,
    standing: ConstructorStanding,
    championshipAvailable: Boolean = true
) = StandingRow(
    position = when {
        !championshipAvailable -> null
        standing.positionText == "-" -> stringResource(R.string.not_qualified)
        standing.positionText in setOf("E", "D") -> stringResource(R.string.DSQ)
        else -> standing.positionText
    },
    name = standing.Constructor.name,
    points = standing.points,
    onClick = { onNavigate(MotorsportStatsScreen.Constructor.name + "/${standing.Constructor.constructorId}") },
)

val mockedConstructors = listOf(
    ConstructorStanding(
        position = "1",
        positionText = "1",
        points = "100",
        wins = "5",
        Constructor = Constructor(
            constructorId = "ferrari",
            url = "",
            name = "Ferrari",
            nationality = "Italian"
        ),
    ),
    ConstructorStanding(
        position = "2",
        positionText = "2",
        points = "90",
        wins = "4",
        Constructor = Constructor(
            constructorId = "mclaren",
            url = "",
            name = "Mclaren",
            nationality = "British"
        )
    )
)

@Preview(showBackground = true)
@Composable
fun ConstructorStandingsPreview() {
    ConstructorStandings(
        onNavigate = {},
        standings = mockedConstructors
    )
}

@Preview(showBackground = true)
@Composable
fun ConstructorStandingPreview() {
    ConstructorStanding(
        onNavigate = {},
        standing = mockedConstructors[0]
    )
}