package com.example.motorsportstats.raceWeekend

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.annotation.StringRes
import androidx.compose.ui.text.TextStyle
import com.example.motorsportstats.ui.theme.XSButtonHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.SubcomposeAsyncImage
import com.example.motorsportstats.R
import com.example.motorsportstats.components.carousel.Carousel
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.components.sessionResults.ConstructorResults
import com.example.motorsportstats.components.sessionResults.QualifyingSessionResults
import com.example.motorsportstats.components.sessionResults.RaceResults
import com.example.motorsportstats.components.standings.f1.Standings
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.data.f1.weekend.OptionalSession
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.data.f1.weekend.SessionState
import com.example.motorsportstats.data.f1.weekend.info.SessionStateInfo
import com.example.motorsportstats.data.f1.weekend.info.SessionWinnerInfo
import com.example.motorsportstats.functions.adjustDateTimeToDeviceTimeZoneString
import com.example.motorsportstats.functions.Track
import com.example.motorsportstats.functions.getSharpImageUrl
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.LSpacing
import com.example.motorsportstats.ui.theme.MLSpacing
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XLCardHeight
import com.example.motorsportstats.ui.theme.XLListHeight
import com.example.motorsportstats.ui.theme.XLPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.seaShell
import java.util.Locale

@Composable
fun RaceWeekendScreen(
    season: Int,
    round: Int,
    onNavigate: (String) -> Unit,
) {
    val viewModel = hiltViewModel<RaceWeekendScreenViewModel>()
    LaunchedEffect (key1 = season, key2 = round) {
        viewModel.getRaceData(season, round)
    }

    val favoriteRaceWeekends by viewModel.favoriteRaceWeekends.collectAsState(listOf())
    val raceWeekend by viewModel.raceWeekend.collectAsState()
    val totalRounds by viewModel.lastRoundOfSeason.collectAsState()
    val raceResults by viewModel.raceResults.collectAsState()
    val constructorsRaceResults by viewModel.constructorsRaceResults.collectAsState()
    val qualifyingResults by viewModel.qualifyingResults.collectAsState()
    val sprintResults by viewModel.sprintResults.collectAsState()
    val weekendSessions by viewModel.weekendSessions.collectAsState()
    val raceStory by viewModel.raceStory.collectAsState()
    val showRaceStory by viewModel.showRaceStory.collectAsState()
    val constructorStandings by viewModel.constructorStandings.collectAsState()
    val driverStandings by viewModel.driverStandings.collectAsState()
    val showSessions by viewModel.showSessions.collectAsState()
    val sessionStates by viewModel.sessionStates.collectAsState()
    val showDriversOrConstructors by viewModel.showDriversOrConstructors.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val isRetry by viewModel.showRetry.collectAsState()
    val imageUrl by viewModel.imageUrl.collectAsState()
    val track by viewModel.track.collectAsState()
    val isLoadingResults by viewModel.loadingResults.collectAsState()
    val isResultsRetry by viewModel.showResultsRetry.collectAsState()

    val showResults = raceResults.isNotEmpty() || constructorsRaceResults.isNotEmpty() ||
            qualifyingResults.isNotEmpty() || sprintResults.isNotEmpty() || weekendSessions.isNotEmpty()

    val isFavorite = favoriteRaceWeekends.any { it.season == season && it.round == round }

    fun handleFavoriteToggle() {
        if (isFavorite) {
            viewModel.removeRaceWeekendFromFavorites(season, round)
        } else {
            viewModel.addRaceWeekendToFavorites(
                season,
                round,
                raceWeekend.raceName,
                raceWeekend.date
            )
        }
    }

    Column {
        if (isLoading) {
            CircularLoader()
        } else if (isRetry) {
            RetryLoad {
                viewModel.retryApiCall()
            }
        } else {
            LazyColumn (
                verticalArrangement = Arrangement.spacedBy(LSpacing),
            ){
                item {
                    RaceWeekendInfoCard(
                        raceWeekend = raceWeekend,
                        raceWinner = raceResults.firstOrNull()?.Driver,
                        poleMan = qualifyingResults.firstOrNull()?.Driver?.takeIf { it.driverId.isNotEmpty() },
                        sprintWinner = sprintResults.firstOrNull()?.Driver,
                        constructorWinner = constructorsRaceResults.firstOrNull()?.constructor,
                        showSessions = showSessions,
                        sessionStates = sessionStates,
                        isFavorite = isFavorite,
                        handleFavoriteToggle = { handleFavoriteToggle() },
                        imageUrl = imageUrl,
                        track = track,
                        onNavigate = onNavigate,
                        totalRounds = totalRounds
                    )
                }
                if (showResults) {
                    item {
                        Column (
                            verticalArrangement = Arrangement.spacedBy(LSpacing)
                        ){
                            Column {
                                Text(text = stringResource(R.string.sessions_results),
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                HorizontalDivider(
                                    thickness = XSLineWidth,
                                    color = red400
                                )
                            }
                            Carousel(
                                items = listOfNotNull(
                                    if (raceResults.isNotEmpty()) {
                                        {
                                            RaceResults(
                                                titleText = stringResource(R.string.feature_race),
                                                results = raceResults,
                                                onNavigate = onNavigate,
                                            )
                                        }
                                    } else null,
                                    if (qualifyingResults.isNotEmpty()) {
                                        {
                                            QualifyingSessionResults(
                                                titleText = stringResource(R.string.qualifying),
                                                results = qualifyingResults,
                                                onNavigate = onNavigate,
                                            )
                                        }
                                    } else null,
                                    if (sprintResults.isNotEmpty()) {
                                        {
                                            RaceResults(
                                                titleText = stringResource(R.string.sprint_race),
                                                results = sprintResults,
                                                onNavigate = onNavigate,
                                            )
                                        }
                                    } else null,
                                    if (constructorsRaceResults.isNotEmpty()) {
                                        {
                                            ConstructorResults(
                                                results = constructorsRaceResults,
                                                onNavigate = onNavigate,
                                            )
                                        }
                                    } else null,
                                    *weekendSessionPages(weekendSessions, onNavigate).toTypedArray(),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = SPadding),
                                pageSize = XLCardHeight,
                                color = MaterialTheme.colorScheme.surface
                            )
                            if (weekendSessions.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.openf1_credit),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = SPadding)
                                )
                            }
                        }
                    }
                }
                if (showRaceStory) {
                    item {
                        LaunchedEffect(Unit) { viewModel.loadRaceStory() }
                        RaceStoryCard(
                            story = raceStory,
                            onOpenMap = { onNavigate("${MotorsportStatsScreen.RaceMap.name}/$season/$round") },
                            onOpenAnalysis = { onNavigate("${MotorsportStatsScreen.RaceAnalysis.name}/$season/$round") },
                        )
                    }
                }
                if (driverStandings.isNotEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = XLListHeight)
                        ) {
                            Standings(
                                onNavigate = onNavigate,
                                showDriversOrConstructors = showDriversOrConstructors,
                                roundNumber = round.toString(),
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
                if (isLoadingResults) {
                    item { CircularLoader() }
                } else if (isResultsRetry) {
                    item { RetryLoad { viewModel.retryApiCall() } }
                }
            }
        }
    }
}

/** From the last session to the first one, only the ones with results. */
private fun weekendSessionPages(
    sessions: Map<String, List<QualifyingResult>>,
    onNavigate: (String) -> Unit,
): List<@Composable () -> Unit> = listOf(
    "Sprint Qualifying" to R.string.sprint_qualifying,
    "Practice 3" to R.string.FP3,
    "Practice 2" to R.string.FP2,
    "Practice 1" to R.string.FP1,
).filter { (name, _) -> name in sessions }.map { (name, title) ->
    @Composable { QualifyingSessionResults(stringResource(title), sessions.getValue(name), onNavigate) }
}

@Composable
fun RaceWeekendInfoCard(
    raceWeekend: RaceWeekend,
    totalRounds: Int = 7, //least amount of grand prix in a season till date
    raceWinner: Driver?,
    poleMan: Driver?,
    sprintWinner: Driver?,
    constructorWinner: Constructor?,
    showSessions: Map<OptionalSession, Boolean>,
    sessionStates: Map<SessionState, Boolean>,
    isFavorite: Boolean = false,
    handleFavoriteToggle: () -> Unit,
    imageUrl: String = "",
    track: Track? = null,
    onNavigate: (String) -> Unit
) {
    val sessionsInProgress: Map<String, SessionStateInfo> = mapOf(
        stringResource(R.string.feature_race) to SessionStateInfo(
            started = sessionStates[SessionState.RACE_STARTED] ?: false,
            finished = sessionStates[SessionState.RACE_FINISHED] ?: false
        ),
        stringResource(R.string.qualifying) to SessionStateInfo(
            started = sessionStates[SessionState.QUALIFYING_STARTED] ?: false,
            finished = sessionStates[SessionState.QUALIFYING_FINISHED] ?: false
        ),
        stringResource(R.string.sprint_race) to SessionStateInfo(
            started = sessionStates[SessionState.SPRINT_STARTED] ?: false,
            finished = sessionStates[SessionState.SPRINT_FINISHED] ?: false
        ),
        stringResource(R.string.sprint_qualifying) to SessionStateInfo(
            started = sessionStates[SessionState.SPRINT_QUALIFYING_STARTED] ?: false,
            finished = sessionStates[SessionState.SPRINT_QUALIFYING_FINISHED] ?: false
        ),
        stringResource(R.string.FP1) to SessionStateInfo(
            started = sessionStates[SessionState.FREE_PRACTICE1_STARTED] ?: false,
            finished = sessionStates[SessionState.FREE_PRACTICE1_FINISHED] ?: false
        ),
        stringResource(R.string.FP2) to SessionStateInfo(
            started = sessionStates[SessionState.FREE_PRACTICE2_STARTED] ?: false,
            finished = sessionStates[SessionState.FREE_PRACTICE2_FINISHED] ?: false
        ),
        stringResource(R.string.FP3) to SessionStateInfo(
            started = sessionStates[SessionState.FREE_PRACTICE3_STARTED] ?: false,
            finished = sessionStates[SessionState.FREE_PRACTICE3_FINISHED] ?: false
        )
    )
    val sessionInfoMap = mapOf(
        OptionalSession.QUALIFYING to Triple(stringResource(R.string.qualifying), raceWeekend.Qualifying?.date, raceWeekend.Qualifying?.time),
        OptionalSession.SPRINT to Triple(stringResource(R.string.sprint_race), raceWeekend.Sprint?.date, raceWeekend.Sprint?.time),
        OptionalSession.SPRINT_QUALIFYING to Triple(stringResource(R.string.sprint_qualifying), raceWeekend.SprintQualifying?.date, raceWeekend.SprintQualifying?.time),
        OptionalSession.FREE_PRACTICE1 to Triple(stringResource(R.string.FP1), raceWeekend.FirstPractice?.date, raceWeekend.FirstPractice?.time),
        OptionalSession.FREE_PRACTICE2 to Triple(stringResource(R.string.FP2), raceWeekend.SecondPractice?.date, raceWeekend.SecondPractice?.time),
        OptionalSession.FREE_PRACTICE3 to Triple(stringResource(R.string.FP3), raceWeekend.ThirdPractice?.date, raceWeekend.ThirdPractice?.time),
    )
    val sessionWinnersList = listOf(
        SessionWinnerInfo(
            sessionName = "${stringResource(R.string.feature_race)} ${stringResource(R.string.winner).lowercase(Locale.getDefault())}",
            driver = raceWinner
        ),
        SessionWinnerInfo(
            sessionName = "${stringResource(R.string.sprint_race)} ${stringResource(R.string.winner).lowercase(Locale.getDefault())}",
            driver = sprintWinner
        ),
        SessionWinnerInfo(
            sessionName = "${stringResource(R.string.constructor_standings)} ${stringResource(R.string.winner).lowercase(Locale.getDefault())}",
            constructor = constructorWinner
        ),
        SessionWinnerInfo(
            sessionName = "${stringResource(R.string.best_time)} ${stringResource(R.string.qualifying).lowercase(Locale.getDefault())}",
            driver = poleMan
        )
    ).filter { it.driver != null || it.constructor != null }
    Card (
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPadding),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ){
        Column (
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SPadding),
            verticalArrangement = Arrangement.spacedBy(SSpacing),
        ) {
            Column (
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = XLPadding,
                    ),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (track != null) TrackDrawing(track, raceWeekend.Circuit.circuitName)
                else CircuitMap(
                    imageUrl = imageUrl,
                    circuitName = raceWeekend.Circuit.circuitName,
                )
                Text(
                    text = "${raceWeekend.season} ${raceWeekend.raceName}",
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center
                )
                sessionsInProgress.forEach { (sessionName, stateInfo) ->
                    SessionInProgress(
                        hasSessionStarted = stateInfo.started,
                        hasSessionFinished = stateInfo.finished,
                        sessionName = sessionName,
                    )
                }
            }
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            Column (
                modifier = Modifier.padding(horizontal = MPadding),
                verticalArrangement = Arrangement.spacedBy(MLSpacing),
            ){
                SessionDate(
                    sessionName = stringResource(R.string.feature_race),
                    date = raceWeekend.date,
                    time = raceWeekend.time,
                )
                sessionInfoMap.entries
                    .filter { (session, _) -> showSessions[session] == true }
                    .forEach { (_, sessionInfo) ->
                        val (sessionName, date, time) = sessionInfo
                        SessionDate(
                            sessionName = sessionName,
                            date = date,
                            time = time,
                        )
                    }
            }
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            Column (
                modifier = Modifier
                    .padding(horizontal = MPadding),
                verticalArrangement = Arrangement.spacedBy(MSpacing)
            ) {
                RaceCircuit(
                    circuit = raceWeekend.Circuit,
                    onNavigate = {}//pasar un navigate cuando este la pantalla circuit
                )
                if(sessionWinnersList.isNotEmpty()){
                    HorizontalDivider(
                        thickness = XXSLineWidth,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    sessionWinnersList.forEachIndexed { index, info ->
                        SessionWinner(
                            sessionName = info.sessionName,
                            driver = info.driver,
                            constructor = info.constructor,
                            onNavigate = onNavigate
                        )
                        if (index < sessionWinnersList.lastIndex) {
                            HorizontalDivider(
                                thickness = XXSLineWidth,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            RoundNavigation(
                currentRound = raceWeekend.round.toInt(),
                season = raceWeekend.season.toInt(),
                totalRounds = totalRounds,
                isFavorite = isFavorite,
                handleFavorite = handleFavoriteToggle,
                onNavigate = onNavigate
            )
            if (track != null) Text(
                text = stringResource(R.string.track_credit),
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = MPadding),
            )
            Spacer(modifier = Modifier.height(SSpacing))
        }
    }
}

@Composable
fun SessionInProgress(
    hasSessionStarted: Boolean,
    hasSessionFinished: Boolean,
    sessionName: String,
    modifier: Modifier = Modifier
) {
    if (hasSessionStarted && !hasSessionFinished) {
        Text(
            text = "$sessionName ${stringResource(R.string.session_progress)}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = modifier
        )
    }
}

@Composable
fun CircuitMap(
    imageUrl: String,
    circuitName: String,
) {
    // Tries the sharp version, then the original one, then shows nothing
    var model by remember(imageUrl) { mutableStateOf(getSharpImageUrl(imageUrl)) }
    if (model.isEmpty()) return
    SubcomposeAsyncImage(
        model = model,
        contentDescription = stringResource(R.string.circuit_map, circuitName),
        loading = {
            CircularLoader()
        },
        onError = { model = if (model == imageUrl) "" else imageUrl },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = XLPadding)
            .clip(RoundedCornerShape(LRadius))
            // The maps are drawn for a light page, so the panel is light in dark mode too
            .background(seaShell)
            .padding(SPadding),
        contentScale = ContentScale.FillWidth,
    )
}

@Composable
fun RaceCircuit(
    circuit: Circuit,
    onNavigate: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
//            .clickable {
//                onNavigate(MotorsportStatsScreen.Circuit.name + "/${circuit.circuitId}")
//            }
            ,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "${stringResource(R.string.circuit)}: ${circuit.circuitName}",
            style = MaterialTheme.typography.titleMedium,
        )
//        Icon(
//            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
//            contentDescription = null,
//        )
    }
}

@Composable
fun SessionDate(
    sessionName: String,
    date: String?,
    time: String?,
) {
    val safeDate = date ?: "1950-01-01"
    val safeTime = time ?: "00:00:00Z"
    val dateTime = adjustDateTimeToDeviceTimeZoneString(safeDate, safeTime)
    Text(
        text = "$sessionName ${stringResource(R.string.date).replaceFirstChar { it.lowercase() }}: $dateTime",
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
fun SessionWinner(
    sessionName: String,
    driver: Driver?,
    constructor: Constructor?,
    onNavigate: (String) -> Unit,
    detail: String = "",
) {
    val name = if (driver != null) {
        "${driver.givenName} ${driver.familyName}"
    } else constructor?.name ?: stringResource(R.string.not_available)

    ArrowRow(
        text = "$sessionName: $name$detail",
        onClick = {
            if (driver != null) {
                onNavigate(MotorsportStatsScreen.Driver.name + "/${driver.driverId}")
            } else if (constructor != null) {
                onNavigate(MotorsportStatsScreen.Constructor.name + "/${constructor.constructorId}")
            }
        },
    )
}

@Composable
fun ArrowRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = style,
            modifier = Modifier.weight(1f), // a long name must not push the arrow out
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
        )
    }
}

@Composable
fun RoundNavigation(
    currentRound: Int,
    season: Int,
    totalRounds: Int,
    isFavorite: Boolean = false,
    handleFavorite: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val showPreviousRound = currentRound > 1
    val showNextRound = currentRound < totalRounds
    val favoriteIcon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder
    val favoriteIconColor = if (isFavorite) red400 else MaterialTheme.colorScheme.secondary
    val arrangement = if (showNextRound && showPreviousRound) {
        Arrangement.SpaceBetween
    } else if (showNextRound) {
        Arrangement.Start
    } else {
        Arrangement.End
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = arrangement
    ) {
        Row (
            horizontalArrangement = Arrangement.spacedBy(SSpacing,Alignment.End),
            modifier = Modifier
                .weight(0.4f)
        ) {
            if (showPreviousRound) {
                RoundNavigationButton(
                    round = currentRound - 1,
                    season = season,
                    isNextRound = false,
                    onNavigate = onNavigate
                )
            }
//            VerticalDivider(
//                thickness = XSLineWidth,
//                color = MaterialTheme.colorScheme.secondary
//            )
        }
        //filler till I finish the Favorite race Component
        Box (modifier = Modifier.weight(0.2f))
//        Icon(
//            imageVector = favoriteIcon,
//            contentDescription = null,
//            modifier = Modifier
//                .weight(0.2f)
//                .padding(SPadding)
//                .clickable { handleFavorite() }
//            ,
//            tint = favoriteIconColor
//        )
        Row (
            horizontalArrangement = Arrangement.spacedBy(SSpacing,Alignment.Start),
            modifier = Modifier
                .weight(0.4f)
        ) {
//            VerticalDivider(
//                thickness = XSLineWidth,
//                color = MaterialTheme.colorScheme.secondary
//            )
            if (showNextRound) {
                RoundNavigationButton(
                    round = currentRound + 1,
                    season = season,
                    isNextRound = true,
                    onNavigate = onNavigate
                )
            }
        }

    }
}

@Composable
fun RoundNavigationButton(
    round: Int,
    season: Int,
    isNextRound: Boolean,
    onNavigate: (String) -> Unit
) {
    NavigationButton(
        label = "$season ${stringResource(R.string.round)} $round",
        isNext = isNextRound,
        onClick = { onNavigate(MotorsportStatsScreen.RaceWeekend.name + "/${season}/${round}") },
    )
}

@Composable
fun NavigationButton(
    label: String,
    isNext: Boolean,
    onClick: () -> Unit
) {
    val text = if (isNext) {
        stringResource(R.string.next)
    } else {
        stringResource(R.string.previous)
    }
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = SPadding)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if(!isNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier
                    .padding(SPadding)
            )
        }
        Column (
            modifier = Modifier
                .weight(1f, fill = false) // large text must not push the arrow out
                .width(IntrinsicSize.Max),
            horizontalAlignment = if (isNext) Alignment.Start else Alignment.End,
        ){
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
            )
            HorizontalDivider(
                thickness = XXSLineWidth,
                color = MaterialTheme.colorScheme.secondary
            )
            Row {
                Text(
                    text = label,
                )
            }
        }
        if(isNext) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier
                    .padding(SPadding)
            )
        }
    }
}

val driver = Driver(
    driverId = "piastri",
    permanentNumber = "81",
    code = "PIA",
    url = "http://en.wikipedia.org/wiki/Oscar_Piastri",
    givenName = "Oscar",
    familyName = "Piastri",
    dateOfBirth = "2001-04-06",
    nationality = "Australian"
)
val constructor = Constructor(
    constructorId = "mclaren",
    url = "http://en.wikipedia.org/wiki/McLaren",
    name = "McLaren",
    nationality = "British"
)
val circuit = Circuit(
    circuitId = "monaco",
    url = "https://en.wikipedia.org/wiki/Circuit_de_Monaco",
    circuitName = "Circuit de Monaco",
    Location = Location(
        lat = "43.7347",
        long = "7.42056",
        locality = "Monte-Carlo",
        country = "Monaco"
    )
)

@Preview(showBackground = true)
@Composable
fun RaceWeekendInfoCardPreview() {
    RaceWeekendInfoCard(
        raceWinner = null,
        poleMan = driver,
        sprintWinner = null,
        constructorWinner = constructor,
        raceWeekend = RaceWeekend(
            season = "2025",
            round = "8",
            url = "https://en.wikipedia.org/wiki/2025_Monaco_Grand_Prix",
            raceName = "Monaco Grand Prix",
            Circuit = circuit,
            date = "2025-05-25",
            time = "13:00:00Z",
            FirstPractice = Session(
                date = "2025-05-23",
                time = "11:30:00Z"
            ),
            SecondPractice = Session(
                date = "2025-05-23",
                time = "15:00:00Z"
            ),
            ThirdPractice = Session(
                date = "2025-05-24",
                time = "10:30:00Z"
            ),
            Qualifying = Session(
                date = "2025-05-24",
                time = "14:00:00Z"
            ),
            Sprint = null,
            SprintQualifying = null
        ),
        showSessions = mapOf(
            OptionalSession.FREE_PRACTICE1 to true,
            OptionalSession.FREE_PRACTICE2 to true,
            OptionalSession.FREE_PRACTICE3 to true,
            OptionalSession.SPRINT to false,
            OptionalSession.QUALIFYING to true,
            OptionalSession.SPRINT_QUALIFYING to false
        ),
        sessionStates = mapOf(
            SessionState.RACE_STARTED to true,
            SessionState.RACE_FINISHED to false,
            SessionState.SPRINT_STARTED to false,
            SessionState.SPRINT_FINISHED to false,
            SessionState.QUALIFYING_STARTED to true,
            SessionState.QUALIFYING_FINISHED to true,
            SessionState.FREE_PRACTICE1_STARTED to true,
            SessionState.FREE_PRACTICE1_FINISHED to true,
            SessionState.FREE_PRACTICE2_STARTED to true,
            SessionState.FREE_PRACTICE2_FINISHED to true,
            SessionState.FREE_PRACTICE3_STARTED to true,
            SessionState.FREE_PRACTICE3_FINISHED to true,
            SessionState.SPRINT_QUALIFYING_STARTED to true,
            SessionState.SPRINT_QUALIFYING_FINISHED to true
        ),
        isFavorite = false,
        handleFavoriteToggle = {},
        imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/36/Monte_Carlo_Formula_1_track_map.svg/330px-Monte_Carlo_Formula_1_track_map.svg.png",
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun SessionInProgressPreview() {
    SessionInProgress(
        hasSessionStarted = true,
        hasSessionFinished = false,
        sessionName = stringResource(R.string.feature_race)
    )
}

@Preview(showBackground = true)
@Composable
fun CircuitMapPreview() {
    CircuitMap(
        imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/36/Monte_Carlo_Formula_1_track_map.svg/330px-Monte_Carlo_Formula_1_track_map.svg.png",
        circuitName = "Circuit de Monaco",
    )
}

@Preview(showBackground = true)
@Composable
fun RaceCircuitPreview() {
    RaceCircuit(
        circuit = circuit,
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun SessionDatePreview() {
    SessionDate(
        sessionName = stringResource((R.string.feature_race)),
        date = "2025-03-23",
        time = "13:00:00Z"
    )
}

/** To go to another screen. */
@Composable
fun ScreenLink(@StringRes text: Int, onClick: () -> Unit) =
    ArrowRow(stringResource(text), onClick, Modifier.heightIn(min = XSButtonHeight), MaterialTheme.typography.titleLarge)

@Preview(showBackground = true)
@Composable
fun ScreenLinkPreview() {
    ScreenLink(R.string.season_analysis) {}
}

@Preview(showBackground = true)
@Composable
fun ArrowRowPreview() {
    ArrowRow(text = "4 different winners", onClick = {})
}

@Preview(showBackground = true)
@Composable
fun SessionWinnerPreview() {
    SessionWinner(
        sessionName = "${stringResource(R.string.feature_race)} ${stringResource(R.string.winner).lowercase(Locale.getDefault())}",
        driver = driver,
        constructor = null,
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun RoundNavigationPreview() {
    RoundNavigation(
        currentRound = 10,
        season = 2025,
        totalRounds = 22,
        isFavorite = false,
        handleFavorite = {},
        onNavigate = {}
    )
}

@Preview(showBackground = true)
@Composable
fun RoundNavigationButtonPreview() {
    RoundNavigationButton(
        round = 2,
        season = 2025,
        isNextRound = true,
        onNavigate = {}
    )
}