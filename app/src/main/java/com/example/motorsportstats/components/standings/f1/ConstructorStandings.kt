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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider

import androidx.compose.runtime.Composable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell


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
) {
    Row (
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (championshipAvailable) Arrangement.spacedBy(MSpacing) else Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding)
            .clickable {
                onNavigate(MotorsportStatsScreen.Constructor.name + "/${standing.Constructor.constructorId}")
            }
    ) {
        if (championshipAvailable) {
            Box(
                modifier = Modifier
                    .weight(0.1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        standing.positionText != "-" && standing.positionText != "E" && standing.positionText != "D"-> standing.positionText
                        standing.positionText == "E" || standing.positionText == "D" -> stringResource(R.string.DSQ)
                        else -> stringResource(R.string.not_qualified)
                    },
                    style = if(standing.positionText == "E" || standing.positionText == "D") MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge
                )
            }
            VerticalDivider(
                thickness = XSLineWidth,
                color = red400
            )
        }
        Row (
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .weight(0.6f)
        ){
            Column (modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)){
                Text(
                    text = standing.Constructor.name,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        if (championshipAvailable) {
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
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
            )
        }
    }
}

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