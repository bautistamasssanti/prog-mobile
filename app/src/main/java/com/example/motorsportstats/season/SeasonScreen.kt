package com.example.motorsportstats.season

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview

import androidx.hilt.navigation.compose.hiltViewModel

import coil3.compose.AsyncImage

import com.example.motorsportstats.apiManager.FIRST_CONSTRUCTORS_SEASON
import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.components.standings.f1.Standings
import com.example.motorsportstats.components.standings.f1.mockedConstructors
import com.example.motorsportstats.components.standings.f1.mockedDrivers
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.functions.SeasonSummary
import com.example.motorsportstats.functions.adjustDateTimeToDeviceTimeZoneString
import com.example.motorsportstats.functions.getFlagUrl
import com.example.motorsportstats.functions.getSeasonSummary
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.raceWeekend.ArrowRow
import com.example.motorsportstats.raceWeekend.NavigationButton
import com.example.motorsportstats.raceWeekend.SessionWinner
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.RaceCardWidth
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell

import java.time.LocalDate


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
    val seasons by viewModel.seasons.collectAsState()

    Column {
        if (isLoading){
            CircularLoader()
        } else if (isRetry) {
            RetryLoad {
                viewModel.retryApiCall()
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(MSpacing)) {
                if (seasonRaceWeekends.isNotEmpty()) {
                    item {
                        SeasonCard(
                            onNavigate = onNavigate,
                            season = season,
                            seasons = seasons,
                            raceWeekends = seasonRaceWeekends,
                            driverStandings = driverStandings,
                            constructorStandings = constructorStandings,
                            loadPhoto = viewModel::getPhotoUrl,
                        )
                    }
                    item {
                        RaceCards(
                            raceWeekends = seasonRaceWeekends,
                            onNavigate = onNavigate,
                        )
                    }
                }
                item {
                    // As tall as the screen, so the whole list can be used after scrolling past the cards
                    Box(modifier = Modifier.fillParentMaxHeight()) {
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
        }
    }
}

@Composable
fun SeasonCard(
    onNavigate: (String) -> Unit,
    season: Int,
    seasons: List<Int>,
    raceWeekends: List<RaceWeekend>,
    driverStandings: List<DriverStanding>,
    constructorStandings: List<ConstructorStanding>,
    loadPhoto: suspend (Driver) -> String,
) {
    val summary = getSeasonSummary(raceWeekends, driverStandings, constructorStandings, LocalDate.now())
    var showWinners by rememberSaveable { mutableStateOf(false) }
    if (showWinners) {
        WinnersSheet(
            season = season,
            winners = summary.winners,
            loadPhoto = loadPhoto,
            onOpenDriver = {
                showWinners = false
                onNavigate(MotorsportStatsScreen.Driver.name + "/${it.driverId}")
            },
            onDismiss = { showWinners = false },
        )
    }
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
                SeasonFacts(
                    summary = summary,
                    onNavigate = onNavigate,
                    onShowWinners = { showWinners = true },
                )
                if (season >= FIRST_CONSTRUCTORS_SEASON && summary.completedRounds > 0) {
                    OutlinedButton(
                        onClick = { onNavigate(MotorsportStatsScreen.SeasonAnalysis.name + "/$season") },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(R.string.season_analysis))
                    }
                }
                HorizontalDivider(
                    thickness = XSLineWidth,
                    color = red400
                )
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
                HorizontalDivider(
                    thickness = XSLineWidth,
                    color = red400
                )
                SeasonNavigation(season, seasons, onNavigate)
            }
        }
    }
}

/** Same as the round navigation of the race screen. */
@Composable
fun SeasonNavigation(
    season: Int,
    seasons: List<Int>,
    onNavigate: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (other in listOf(season - 1, season + 1)) {
            Box(modifier = Modifier.weight(0.4f)) {
                if (other in seasons) {
                    NavigationButton(
                        label = "$other ${stringResource(R.string.season).lowercase()}",
                        isNext = other > season,
                        onClick = { onNavigate(MotorsportStatsScreen.Season.name + "/$other") },
                    )
                }
            }
            if (other < season) Spacer(modifier = Modifier.weight(0.2f))
        }
    }
}

@Composable
fun SeasonFacts(
    summary: SeasonSummary,
    onNavigate: (String) -> Unit,
    onShowWinners: () -> Unit,
) {
    val rounds = if (summary.isFinished || summary.completedRounds == 0) {
        pluralStringResource(R.plurals.races, summary.rounds, summary.rounds)
    } else {
        stringResource(R.string.round_of, summary.completedRounds, summary.rounds)
    }
    val sprints = if (summary.sprints == 0) "" else {
        " · " + pluralStringResource(R.plurals.sprints, summary.sprints, summary.sprints)
    }
    Text(text = rounds + sprints, style = MaterialTheme.typography.titleMedium)

    val place = stringResource(if (summary.isFinished) R.string.champion else R.string.leader).lowercase()
    if (summary.driver != null) {
        SessionWinner(
            sessionName = "${stringResource(R.string.driver_standings)} $place",
            driver = summary.driver,
            constructor = null,
            onNavigate = onNavigate,
        )
    }
    if (summary.constructor != null) {
        SessionWinner(
            sessionName = "${stringResource(R.string.constructor_standings)} $place",
            driver = null,
            constructor = summary.constructor,
            onNavigate = onNavigate,
        )
    }
    if (summary.winners.isNotEmpty()) {
        val mostWins = stringResource(R.string.most_wins)
        if (summary.topWinners.size == 1) {
            SessionWinner(
                sessionName = mostWins,
                driver = summary.topWinners.first().Driver,
                constructor = null,
                onNavigate = onNavigate,
                detail = ", ${summary.mostWins}",
            )
        } else {
            ArrowRow(
                text = "$mostWins: " + stringResource(R.string.tied_winners, summary.topWinners.size, summary.mostWins),
                onClick = onShowWinners,
            )
        }
        ArrowRow(
            text = pluralStringResource(R.plurals.different_winners, summary.winners.size, summary.winners.size),
            onClick = onShowWinners,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SeasonCardPreview() {
    SeasonCard(
        onNavigate = {},
        season = 2025,
        seasons = listOf(2024, 2025, 2026),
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
        ),
        driverStandings = mockedDrivers,
        constructorStandings = mockedConstructors,
        loadPhoto = { "" },
    )
}

@Preview(showBackground = true)
@Composable
fun SeasonNavigationPreview() {
    // The first season, so there is no previous one
    SeasonNavigation(season = 1950, seasons = listOf(1950, 1951), onNavigate = {})
}

@Preview(showBackground = true)
@Composable
fun SeasonFactsPreview() {
    Column {
        SeasonFacts(
            // In progress and with tied winners, the season card preview shows a finished one
            summary = SeasonSummary(
                rounds = 24,
                completedRounds = 10,
                sprints = 6,
                driver = mockedDrivers[0].Driver,
                constructor = mockedConstructors[0].Constructor,
                winners = mockedDrivers.map { it.copy(wins = "3") },
            ),
            onNavigate = {},
            onShowWinners = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RaceCardPreview() {
    RaceCard(
        race = RaceWeekend(
            season = "2025",
            round = "8",
            raceName = "Monaco Grand Prix",
            date = "2025-05-25",
            Circuit = Circuit(
                circuitName = "Circuit de Monaco",
                Location = Location(country = "Monaco"),
            ),
        ),
        onClick = {},
    )
}

@Composable
fun RaceCards(
    raceWeekends: List<RaceWeekend>,
    onNavigate: (String) -> Unit,
) {
    // The current season starts at the next race, the others at the first one
    val today = LocalDate.now().toString()
    val nextRace = raceWeekends.indexOfFirst { it.date >= today }.coerceAtLeast(0)
    LazyRow(
        state = rememberLazyListState(initialFirstVisibleItemIndex = nextRace),
        contentPadding = PaddingValues(horizontal = MPadding),
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
    ) {
        items(raceWeekends) { race ->
            RaceCard(
                race = race,
                onClick = { onNavigate(MotorsportStatsScreen.RaceWeekend.name + "/${race.season}/${race.round}") },
            )
        }
    }
}

@Composable
fun RaceCard(
    race: RaceWeekend,
    onClick: () -> Unit,
) {
    val twoLines = with(LocalDensity.current) { MaterialTheme.typography.titleLarge.lineHeight.toDp() * 2 }
    Card(
        onClick = onClick,
        modifier = Modifier.width(RaceCardWidth),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(MPadding),
            verticalArrangement = Arrangement.spacedBy(SSpacing),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f) // wider cuts stars and stripes off the 3:2 flags
                    .clip(RoundedCornerShape(LRadius))
                    .background(seaShell)
                    .clearAndSetSemantics {}, // the text below already names the circuit
                contentAlignment = Alignment.Center,
            ) {
                // Stays visible if there is no flag
                Text(
                    text = race.Circuit.Location.country,
                    style = MaterialTheme.typography.titleLarge,
                    color = charcoal,
                )
                AsyncImage(
                    model = getFlagUrl(race),
                    contentDescription = null,
                    contentScale = ContentScale.Crop, // flags have different proportions
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(
                text = race.raceName,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = twoLines) // same height for every card
                    .wrapContentHeight(),
            )
            HorizontalDivider(thickness = XSLineWidth, color = red400)
            // Same date as the race screen, without the time
            val date = adjustDateTimeToDeviceTimeZoneString(race.date, race.time.orEmpty()).substringBefore(" ")
            Text(text = "${stringResource(R.string.round)} ${race.round} · $date")
            Text(
                text = race.Circuit.circuitName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RaceCardsPreview() {
    RaceCards(
        // The first one has no flag, so it shows the country
        raceWeekends = listOf(
            "Unknown Grand Prix" to Location(country = "Atlantis"),
            "Miami Grand Prix" to Location(country = "USA", locality = "Miami"),
        ).mapIndexed { index, (name, location) ->
            RaceWeekend(season = "2025", round = "${index + 1}", raceName = name, date = "2025-03-16", Circuit = Circuit(Location = location))
        },
        onNavigate = {},
    )
}
