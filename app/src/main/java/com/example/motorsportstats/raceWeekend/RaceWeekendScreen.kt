package com.example.motorsportstats.raceWeekend

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.SubcomposeAsyncImage
import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.data.f1.weekend.OptionalSession
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.data.f1.weekend.SessionState
import com.example.motorsportstats.data.f1.weekend.SessionStateInfo
import com.example.motorsportstats.functions.adjustDateTimeToDeviceTimeZoneString
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.XLPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400

@Composable
fun RaceWeekendScreen(
    season: Int,
    round: Int,
    onNavigate: () -> Unit,
) {
    val viewModel = hiltViewModel<RaceWeekendScreenViewModel>()
    LaunchedEffect (key1 = season, key2 = round) {
        viewModel.getRaceData(season, round)
    }

    val raceWeekend by viewModel.raceWeekend.collectAsState()
    val raceResults by viewModel.raceResults.collectAsState()
    val qualifyingResults by viewModel.qualifyingResults.collectAsState()
    val sprintResults by viewModel.sprintResults.collectAsState()
    val showSessions by viewModel.showSessions.collectAsState()
    val sessionStates by viewModel.sessionStates.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val isRetry by viewModel.showRetry.collectAsState()
    val imageUrl by viewModel.imageUrl.collectAsState()

    Column {
        if (isLoading) {
            CircularLoader()
        } else if (isRetry) {
            RetryLoad {
                viewModel.retryApiCall()
            }
        } else {
            LazyColumn {

            }
        }
    }
}

@Composable
fun RaceWeekendInfoCard(
    raceWeekend: RaceWeekend,
    raceWinner: Driver?,
    poleMan: Driver?,
    sprintWinner: Driver?,
    constructorWinner: Constructor?,
    showSessions: Map<OptionalSession, Boolean>,
    sessionStates: Map<SessionState, Boolean>,
    imageUrl: String = "",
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
    Card (
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPadding),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ){
        Column (
            modifier = Modifier.fillMaxWidth(),

        ){
            if(imageUrl.isNotEmpty()) {
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    loading = {
                        CircularLoader()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(XLPadding)
                        .clip(RoundedCornerShape(topStart = LRadius, topEnd = LRadius)),
                )
            }
            Column (
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(
                        horizontal = XLPadding,
                    )
            ){
                Text(
                    text = "${raceWeekend.season} ${raceWeekend.raceName}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                sessionsInProgress.forEach { (sessionName, stateInfo) ->
                    SessionInProgress(
                        hasSessionStarted = stateInfo.started,
                        hasSessionFinished = stateInfo.finished,
                        sessionName = sessionName,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
                HorizontalDivider(
                    thickness = XSLineWidth,
                    color = red400
                )
            }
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
        style = MaterialTheme.typography.bodyLarge
    )
}

@Preview(showBackground = true)
@Composable
fun RaceWeekendInfoCardPreview() {
    RaceWeekendInfoCard(
        raceWinner = null,
        poleMan = Driver(
            driverId = "piastri",
            permanentNumber = "81",
            code = "PIA",
            url = "http://en.wikipedia.org/wiki/Oscar_Piastri",
            givenName = "Oscar",
            familyName = "Piastri",
            dateOfBirth = "2001-04-06",
            nationality = "Australian"
        ),
        sprintWinner = null,
        constructorWinner = Constructor(
            constructorId = "mclaren",
            url = "http://en.wikipedia.org/wiki/McLaren",
            name = "McLaren",
            nationality = "British"
        ),
        raceWeekend = RaceWeekend(
            season = "2025",
            round = "8",
            url = "https://en.wikipedia.org/wiki/2025_Monaco_Grand_Prix",
            raceName = "Monaco Grand Prix",
            Circuit = Circuit(
                circuitId = "monaco",
                url = "https://en.wikipedia.org/wiki/Circuit_de_Monaco",
                circuitName = "Circuit de Monaco",
                Location = Location(
                    lat = "43.7347",
                    long = "7.42056",
                    locality = "Monte-Carlo",
                    country = "Monaco"
                )
            ),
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
        imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/36/Monte_Carlo_Formula_1_track_map.svg/330px-Monte_Carlo_Formula_1_track_map.svg.png"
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
fun SessionDatePreview() {
    SessionDate(
        sessionName = stringResource((R.string.feature_race)),
        date = "2025-03-23",
        time = "13:00:00Z"
    )
}