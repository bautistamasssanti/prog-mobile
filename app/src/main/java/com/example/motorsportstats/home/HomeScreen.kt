package com.example.motorsportstats.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.toLowerCase
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.SubcomposeAsyncImage
import com.example.motorsportstats.R

import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.components.standings.f1.Standings
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.data.f1.race.FastestLap
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.race.Time
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.ui.theme.ImageSize
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400
import java.util.Locale


@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
){
    val viewModel = hiltViewModel<HomeScreenViewModel>()
    val showDriversOrConstructors by viewModel.showDriversOrConstructors.collectAsState()
    val lastRaceResults by viewModel.lastRace.collectAsState()
    val constructorStandings by viewModel.constructorStandings.collectAsState()
    val driverStandings by viewModel.driverStandings.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val isRetry by viewModel.showRetry.collectAsState()
    val lastWinnerImageUrl by viewModel.driverImageUrl.collectAsState()
    Column (
        modifier = Modifier
            .fillMaxHeight()
    ){
        if (isLoading) {
            CircularLoader()
        } else if (isRetry) {
            RetryLoad { viewModel.retryApiCall() }
        } else {
            if(lastRaceResults.Results.isNotEmpty()){
                LastRaceReport(
                    onNavigate = onNavigate,
                    race = lastRaceResults,
                    imageUrl = lastWinnerImageUrl
                )
            }
            if(!(driverStandings.isEmpty() || constructorStandings.isEmpty())){
                Standings(
                    onNavigate = onNavigate,
                    showDriversOrConstructors = showDriversOrConstructors,
                    roundNumber = lastRaceResults.round,
                    driverStandings = driverStandings,
                    constructorStandings = constructorStandings,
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
                    showRounds = true
                )
            }
        }
    }
}

@Composable
fun LastRaceReport(
    onNavigate: (String) -> Unit,
    race: Race,
    imageUrl: String
) {
    Card (
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column (
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(
                    top = MPadding,
                    bottom = 0.dp,
                    start = MPadding,
                    end = MPadding
                )
        ) {
            Text(
                text = "${
                    stringResource(R.string.latest)
                } ${
                    race.raceName
                } ${
                    stringResource(R.string.report).lowercase()
                }",
                style = MaterialTheme.typography.titleLarge
            )
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
        }
        Row (
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(MPadding),
            horizontalArrangement = Arrangement.spacedBy(SSpacing),
        ){
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                loading = {
                    CircularLoader()
                },
                modifier = Modifier
                    .width(ImageSize)
                    .height(ImageSize * 1.5f)
                    .clip(RoundedCornerShape(
                        topStart = MRadius,
                        bottomStart = MRadius,
                        )),
            )
            VerticalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            Column (
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
                ) {
                Text(
                    style = MaterialTheme.typography.bodyMedium,
                    text = "${
                        race.Results.first().Constructor.name.replaceFirstChar { it.titlecase() }
                    } ${
                        stringResource(R.string.f1_driver).lowercase(
                            Locale.getDefault()
                        )
                    } ${
                        race.Results.first().Driver.givenName.replaceFirstChar { it.titlecase() }
                    } ${
                        race.Results.first().Driver.familyName.replaceFirstChar { it.titlecase() }
                    } ${
                        stringResource(R.string.race_winner).lowercase(
                            Locale.getDefault()
                        )} ${
                        race.raceName
                    } ${
                        stringResource(R.string.race_place).lowercase(
                            Locale.getDefault()
                        )
                    } ${
                        race.Circuit.circuitName
                    }.${
                        if (race.Results.size >= 3){
                            "\n${
                                stringResource(R.string.race_podium)
                            } ${
                                race.Results[1].Constructor.name.replaceFirstChar { it.titlecase() }
                            } ${
                                stringResource(R.string.driver).lowercase(
                                    Locale.getDefault()
                                )
                            } ${
                                race.Results[1].Driver.givenName.replaceFirstChar { it.titlecase() }
                            } ${
                                race.Results[1].Driver.familyName.replaceFirstChar { it.titlecase() }
                            } ${
                                stringResource(R.string.and).lowercase(
                                    Locale.getDefault()
                                )
                            } ${
                                race.Results[2].Constructor.name.replaceFirstChar { it.titlecase() }
                            } ${
                                stringResource(R.string.driver).lowercase(
                                    Locale.getDefault()
                                )
                            } ${
                                race.Results[2].Driver.givenName.replaceFirstChar { it.titlecase() }
                            } ${
                                race.Results[2].Driver.familyName.replaceFirstChar { it.titlecase() }
                            }."
                        } else {
                            ""
                        }
                    }"
                )
                Column {
                    HorizontalDivider(
                        thickness = XSLineWidth,
                        color = red400
                    )
                    Row (
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clickable {
                                onNavigate(MotorsportStatsScreen.RaceWeekend.name + "/${race.season.toInt()}/${race.round.toInt()}")
                            }
                    ){
                        Text(
                            text = stringResource(R.string.race_link),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LastRaceReportPreview() {
    LastRaceReport(
        onNavigate = {},
        Race(
            season = "2025",
            round = "1",
            url = "https://en.wikipedia.org/wiki/2025_Australian_Grand_Prix",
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
            date = "2025-03-16",
            time = "04:00:00Z",
            Results = listOf(
                Result(
                    number = "81",
                    position = "1",
                    positionText = "1",
                    points = "25",
                    Driver = Driver(
                        driverId = "piastri",
                        permanentNumber = "81",
                        code = "PIA",
                        url = "http://en.wikipedia.org/wiki/Oscar_Piastri",
                        givenName = "Oscar",
                        familyName = "Piastri",
                        dateOfBirth = "2001-04-06",
                        nationality = "Australian"
                    ),
                    Constructor = Constructor(
                        constructorId = "mclaren",
                        url = "http://en.wikipedia.org/wiki/McLaren",
                        name = "McLaren",
                        nationality = "British"
                    ),
                    grid = "4",
                    laps = "57",
                    status = "Finished",
                    Time = Time(millis = "5331587", time = "1:28:51.587"),
                    FastestLap = FastestLap(
                        rank = "2",
                        lap = "35",
                        Time = Time(millis = null , time = "1:29.822")
                    )
                ),
                Result(
                    number = "4",
                    position = "2",
                    positionText = "2",
                    points = "18",
                    Driver = Driver(
                        driverId = "norris",
                        permanentNumber = "4",
                        code = "NOR",
                        url = "http://en.wikipedia.org/wiki/Lando_Norris",
                        givenName = "Lando",
                        familyName = "Norris",
                        dateOfBirth = "1999-11-13",
                        nationality = "British"
                    ),
                    Constructor = Constructor(
                        constructorId = "mclaren",
                        url = "http://en.wikipedia.org/wiki/McLaren",
                        name = "McLaren",
                        nationality = "British"
                    ),
                    grid = "2",
                    laps = "57",
                    status = "Finished",
                    Time = Time(millis = "5336217", time = "+4.630"),
                    FastestLap = FastestLap(
                        rank = "1",
                        lap = "36",
                        Time = Time(millis = null , time = "1:29.746")
                    )
                ),
                Result(
                    number = "63",
                    position = "3",
                    positionText = "3",
                    points = "15",
                    Driver = Driver(
                        driverId = "russell",
                        permanentNumber = "63",
                        code = "RUS",
                        url = "http://en.wikipedia.org/wiki/George_Russell_(racing_driver)",
                        givenName = "George",
                        familyName = "Russell",
                        dateOfBirth = "1998-02-15",
                        nationality = "British"
                    ),
                    Constructor = Constructor(
                        constructorId = "mercedes",
                        url = "http://en.wikipedia.org/wiki/Mercedes-Benz_in_Formula_One",
                        name = "Mercedes",
                        nationality = "German"
                    ),
                    grid = "5",
                    laps = "57",
                    status = "Finished",
                    Time = Time(millis = "5369231", time = "+37.644"),
                    FastestLap = FastestLap(
                        rank = "3",
                        lap = "31",
                        Time = Time(millis = null , time = "1:30.318")
                    )
                )
            )
        ),
        imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/7b/2024-08-25_Motorsport%2C_Formel_1%2C_Gro%C3%9Fer_Preis_der_Niederlande_2024_STP_3978_by_Stepro_%28cropped2%29.jpg/330px-2024-08-25_Motorsport%2C_Formel_1%2C_Gro%C3%9Fer_Preis_der_Niederlande_2024_STP_3978_by_Stepro_%28cropped2%29.jpg"
    )
}