package com.example.motorsportstats.season

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import androidx.hilt.navigation.compose.hiltViewModel

import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.components.standings.f1.Standings
import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.red400


@Composable
fun SeasonScreen(
    season: Int,
    onNavigate: (String) -> Unit
) {
    val viewModel = hiltViewModel<SeasonScreenViewModel>()
    LaunchedEffect (key1 = season) {
        viewModel.getSeasonStandings(season)
    }
    val showDriversOrConstructors by viewModel.showDriversOrConstructors.collectAsState()
    val driverStandings by viewModel.driverStandings.collectAsState()
    val constructorStandings by viewModel.constructorStandings.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val isRetry by viewModel.showRetry.collectAsState()
    val seasonRaceWeekends by viewModel.seasonRaceWeekends.collectAsState()

    Column {
        if (isLoading){
            CircularLoader()
        } else if (isRetry) {
            RetryLoad {
                viewModel.retryApiCall()
            }
        } else {
            if (!(driverStandings.isEmpty() || constructorStandings.isEmpty())) {
                SeasonCard(
                    onNavigate = onNavigate,
                    season = season,
                    raceWeekends = seasonRaceWeekends,
                )
            }
            Standings(
                onNavigate,
                showDriversOrConstructors,
                if (seasonRaceWeekends.isEmpty()) "" else seasonRaceWeekends.size.toString(),
                driverStandings,
                constructorStandings,
                showDrivers = {
                    if(showDriversOrConstructors != StandingEnum.Driver){
                        viewModel.showDrivers()
                    }
                },
                showConstructors = {
                    if(showDriversOrConstructors != StandingEnum.Constructor){
                        viewModel.showConstructors()
                    }
                },
                showRounds = false
            )
        }
    }
}

@Composable
fun SeasonCard(
    onNavigate: (String) -> Unit,
    season: Int,
    raceWeekends: List<RaceWeekend>,
) {
    Card (
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ){
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(LPadding),
            verticalArrangement = Arrangement.spacedBy(SSpacing),
        ){
            Text(
                text = "$season ${stringResource(R.string.season).lowercase()}",
                style = MaterialTheme.typography.displaySmall,
            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            if (raceWeekends.isNotEmpty()) {
                Column (
                    modifier = Modifier.clickable {
                        onNavigate(MotorsportStatsScreen.RaceWeekend.name + "/${raceWeekends.first().season.toInt()}/${raceWeekends.first().round.toInt()}")
                    }
                ) {
                    Text(
                        text = "${stringResource(R.string.first_grand_prix)} ${raceWeekends.first().raceName}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "${stringResource(R.string.date_grand_prix)} ${raceWeekends.first().date}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                HorizontalDivider(
                    thickness = XSLineWidth,
                    color = red400
                )
                Column (
                    modifier = Modifier.clickable {
                        onNavigate(MotorsportStatsScreen.RaceWeekend.name + "/${raceWeekends.last().season.toInt()}/${raceWeekends.last().round.toInt()}")
                    }
                ) {
                    Text(
                        text = "${stringResource(R.string.last_grand_prix)} ${raceWeekends.last().raceName}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "${stringResource(R.string.date_grand_prix)} ${raceWeekends.last().date}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SeasonCardPreview() {
    SeasonCard(
        onNavigate = {},
        season = 2025,
        raceWeekends = listOf(
            RaceWeekend(
                season = "2025",
                round = "1",
                url = "",
                raceName = "Australian Grand Prix",
                Circuit = Circuit(
                    circuitId = "albert_park",
                    url = "https://en.wikipedia.org/wiki/Albert_Park_Circuit",
                    circuitName = "Albert Park Grand Prix Circuit",
                    Location = Location(
                        lat = "-37.8497",
                        long = "144.9681",
                        locality = "Melbourne",
                        country = "Australia"
                    )
                ),
                FirstPractice = Session(
                    date = "2025-03-14",
                    time = "01:30:00Z",
                ),
                SecondPractice = Session(
                    date = "2025-03-14",
                    time = "01:30:00Z",
                ),
                ThirdPractice = Session(
                    date = "2025-03-14",
                    time = "01:30:00Z",
                ),
                Qualifying = Session(
                    date = "2025-03-14",
                    time = "01:30:00Z",
                ),
                Sprint = Session(
                    date = "2025-03-14",
                    time = "01:30:00Z",
                ),
                SprintQualifying = Session(
                    date = "2025-03-14",
                    time = "01:30:00Z",
                ),
                time = "01:30:00Z",
                date = "2025-03-14",
            )
        )
    )
}