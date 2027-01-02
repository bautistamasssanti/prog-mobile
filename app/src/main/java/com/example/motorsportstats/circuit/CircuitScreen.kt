package com.example.motorsportstats.circuit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.motorsportstats.R
import com.example.motorsportstats.components.carousel.PagerDots
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryButton
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.functions.CircuitVersion
import com.example.motorsportstats.functions.Track
import com.example.motorsportstats.functions.TrackLayout
import com.example.motorsportstats.functions.yearsText
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.raceAnalysis.AnalysisCard
import com.example.motorsportstats.raceWeekend.ScreenLink
import com.example.motorsportstats.raceWeekend.TrackDrawing
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400
import kotlinx.coroutines.launch

@Composable
fun CircuitScreen(circuitId: String, season: Int, round: Int, onNavigate: (String) -> Unit) {
    val viewModel = hiltViewModel<CircuitViewModel>()
    LaunchedEffect(circuitId) { viewModel.load(circuitId, season, round) }
    val page by viewModel.page.collectAsState()
    val showRetry by viewModel.showRetry.collectAsState()

    val ready = page
    if (ready != null) {
        CircuitContent(ready, onNavigate, onRetry = { viewModel.load(circuitId, season, round) })
    } else if (showRetry) {
        RetryLoad { viewModel.load(circuitId, season, round) }
    } else {
        CircularLoader()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CircuitContent(page: CircuitPage, onNavigate: (String) -> Unit, onRetry: () -> Unit = {}) {
    val pagerState = rememberPagerState(initialPage = page.start) { page.versions.size }
    val scope = rememberCoroutineScope()
    val browser = LocalUriHandler.current
    val version = page.versions[pagerState.currentPage]
    Column(modifier = Modifier.fillMaxSize()) {
        Text(text = page.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(MPadding))
        HorizontalDivider(thickness = XSLineWidth, color = red400)
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = MPadding),
            verticalArrangement = Arrangement.spacedBy(MSpacing),
        ) {
            if (version.layout != null || page.versions.size > 1) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // All of them are measured, so the cards below do not move when another one is shown
                HorizontalPager(pagerState, beyondViewportPageCount = page.versions.size, verticalAlignment = Alignment.Top) { index ->
                    val layout = page.versions[index].layout
                    if (layout != null) LayoutCard(layout, page.versions[index], page.name)
                    else AllLayoutsCard(page.versions) { scope.launch { pagerState.animateScrollToPage(it) } }
                }
                if (page.versions.size > 1) PagerDots(pagerState)
            }
            key(pagerState.currentPage) { // each layout has its own chosen year and lists
                RecordsCard(version)
                if (version.stats.poles.isNotEmpty()) PolesCard(version)
                if (version.stats.wins.isNotEmpty()) WinsCards(version.stats) { onNavigate("${MotorsportStatsScreen.RaceWeekend.name}/${it.season}/${it.round}") }
            }
            if (page.isLoading) Box(modifier = Modifier.height(160.dp)) { CircularLoader() }
            else if (!page.isComplete) Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.circuit_incomplete), style = MaterialTheme.typography.bodyMedium)
                RetryButton(onClick = onRetry)
            }
            if (page.url.isNotEmpty()) AnalysisCard(stringResource(R.string.see_more)) {
                ScreenLink(R.string.read_more_wikipedia) { browser.openUri(page.url) }
            }
            Text(
                text = "${stringResource(R.string.laps_credit)}\n${stringResource(R.string.track_credit)}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = MPadding),
            )
        }
    }
}

@Composable
private fun TrackLayout.title() = yearsText(stringResource(R.string.since)).replaceFirstChar { it.uppercase() }

@Composable
private fun LayoutCard(layout: TrackLayout, version: CircuitVersion, circuitName: String) = AnalysisCard(layout.title()) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        TrackDrawing(Track(layout.path, years = null), circuitName)
        // The newest length: it changed a little in some of them
        val km = version.stats.poles.lastOrNull()?.km ?: version.stats.raceRecords.firstOrNull()?.km
        if (km != null && layout.turns != null) Text(
            text = stringResource(
                R.string.layout_facts, kmText(km), layout.turns,
                stringResource(if (layout.isClockwise) R.string.clockwise else R.string.anticlockwise),
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllLayoutsCard(versions: List<CircuitVersion>, onOpen: (index: Int) -> Unit) = AnalysisCard(stringResource(R.string.all_layouts)) {
    FlowRow(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
        versions.forEachIndexed { index, version ->
            val layout = version.layout ?: return@forEachIndexed
            val spoken = stringResource(R.string.see_layout, layout.title())
            TrackDrawing(
                Track(layout.path, years = null), circuitName = "",
                modifier = Modifier
                    .width(72.dp)
                    .height(110.dp)
                    .clickable { onOpen(index) }
                    .clearAndSetSemantics {
                        contentDescription = spoken
                        onClick { onOpen(index); true }
                    },
            )
        }
    }
    val races = versions.first().stats.wins.size
    val amount = if (races == 0) "" else pluralStringResource(R.plurals.races, races, races)
    Text(
        text = listOf(amount, stringResource(R.string.layouts_amount, versions.size - 1)).filter { it.isNotEmpty() }.joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.align(Alignment.CenterHorizontally),
    )
}

@Preview(widthDp = 411, heightDp = 1900)
@Composable
fun CircuitContentPreview() {
    MotorsportStatsTheme { Surface(color = MaterialTheme.colorScheme.background) { CircuitContent(previewCircuit, onNavigate = {}) } }
}

@Preview(widthDp = 411, heightDp = 1900)
@Composable
fun AllLayoutsPreview() {
    MotorsportStatsTheme {
        Surface(color = MaterialTheme.colorScheme.background) { CircuitContent(previewCircuit.run { CircuitPage(name, url, versions, start = 0) }, onNavigate = {}) }
    }
}
