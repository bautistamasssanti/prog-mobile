package com.example.motorsportstats.raceMap

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.motorsportstats.R
import com.example.motorsportstats.components.carousel.PagerDots
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.data.f1.race.MapDriver
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400

private const val LAST_SPEED_WITH_NOTICE = 2.0 // faster than this there is no time to read it
private const val LONGEST_FRAME_SECONDS = 0.25

/** With a [lap] it opens there, waiting. */
@Composable
fun RaceMapScreen(season: Int, round: Int, lap: Int? = null) {
    val viewModel = hiltViewModel<RaceMapViewModel>()
    LaunchedEffect(season, round) { viewModel.load(season, round, lap) }
    val race by viewModel.race.collectAsState()
    val showRetry by viewModel.showRetry.collectAsState()

    val played = race
    if (played != null) {
        PlayRace(played.playback)
        RaceMapContent(played.title, played.map, played.playback)
    } else if (showRetry) {
        RetryLoad { viewModel.load(season, round, lap) }
    } else {
        CircularLoader()
    }
}

/** Moves the clock while it plays, and keeps the screen on. */
@Composable
private fun PlayRace(playback: Playback) {
    LaunchedEffect(playback.isPlaying) {
        var last = withFrameNanos { it }
        while (playback.isPlaying) withFrameNanos { now ->
            playback.advance(((now - last) / 1e9).coerceAtMost(LONGEST_FRAME_SECONDS))
            last = now
        }
    }
    val view = LocalView.current
    DisposableEffect(playback.isPlaying) {
        view.keepScreenOn = playback.isPlaying
        onDispose { view.keepScreenOn = false }
    }
    val activity = LocalActivity.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) playback.isPlaying = false // it goes on when the phone turns
    }
}

@Composable
fun RaceMapContent(title: String, map: RaceMap, playback: Playback) {
    // Read on each frame, but they only change when there is something new to show
    val frame by remember(map) { derivedStateOf { map.frameAt(playback.lap) } }
    val overtakes by remember(map) { derivedStateOf { map.overtakesAt(playback.lap, playback.overtakeLaps, playback.jump) } }
    val isAnimated by remember(map) { derivedStateOf { playback.isAnimated } }
    val lapNumber by remember(map) { derivedStateOf { playback.lap.toInt().coerceAtMost(map.laps) } }
    val hasLapped by remember(map) { derivedStateOf { map.carsAt(playback.lap).any { it.isLapped } } }
    var highlightedCode by rememberSaveable { mutableStateOf("") }
    val highlighted = map.drivers.find { it.code == highlightedCode }
    val onHighlight = { driver: MapDriver -> highlightedCode = if (driver == highlighted) "" else driver.code }
    val circuit = map.circuit
    val pagerState = rememberPagerState { if (circuit == null) 2 else 3 }

    val header = @Composable {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(MPadding),
        )
        HorizontalDivider(thickness = XSLineWidth, color = red400)
        if (map.firstLap > 1) {
            Text(
                text = stringResource(R.string.missing_laps, map.firstLap - 1),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = MPadding),
            )
        }
    }
    val cards = @Composable { modifier: Modifier ->
        HorizontalPager(state = pagerState, modifier = modifier) { page ->
            val card = Modifier
                .fillMaxSize()
                .padding(horizontal = SPadding)
                .padding(top = SPadding)
            if (page == 0 && circuit != null) {
                CircuitCard(
                    map = map,
                    circuit = circuit,
                    lap = { playback.lap },
                    leaders = frame.rows.take(3),
                    lapNumber = lapNumber,
                    overtakes = overtakes,
                    hasLapped = hasLapped,
                    showNotice = playback.speed <= LAST_SPEED_WITH_NOTICE,
                    highlighted = highlighted,
                    onHighlight = onHighlight,
                    modifier = card,
                )
            } else if (page == pagerState.pageCount - 1) {
                GapCard(map, { playback.lap }, highlighted, playback::jumpTo, card)
            } else {
                PositionsCard(frame.rows, overtakes, isAnimated, highlighted, onHighlight, card)
            }
        }
        PagerDots(pagerState)
    }
    val controls = @Composable { PlaybackControls(playback, map.firstLap, map.laps, frame.flag) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // On its side there is no height for everything, so the cards take it whole
            Row {
                Column(modifier = Modifier.weight(3f), horizontalAlignment = Alignment.CenterHorizontally) { cards(Modifier.weight(1f)) }
                Column(
                    modifier = Modifier
                        .weight(2f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    header()
                    controls()
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                header()
                cards(Modifier.weight(1f))
                controls()
            }
        }
    }
}

@Preview(widthDp = 411, heightDp = 750)
@Composable
fun RaceMapContentPreview() {
    MotorsportStatsTheme {
        Surface { RaceMapContent("British Grand Prix 2024", previewRaceMap, Playback(1, 5)) }
    }
}

@Preview(widthDp = 850, heightDp = 300)
@Composable
fun RaceMapContentLandscapePreview() {
    MotorsportStatsTheme {
        Surface { RaceMapContent("British Grand Prix 2024", previewRaceMap, Playback(1, 5)) }
    }
}
