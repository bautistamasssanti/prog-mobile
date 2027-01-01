package com.example.motorsportstats.raceAnalysis

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme

private enum class AnalysisTab(@StringRes val title: Int) { PACE(R.string.pace), RACE(R.string.race), QUALIFYING(R.string.qualifying) }

@Composable
fun RaceAnalysisScreen(season: Int, round: Int) {
    val viewModel = hiltViewModel<RaceAnalysisViewModel>()
    LaunchedEffect(season, round) { viewModel.load(season, round) }
    val race by viewModel.race.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val analyzed = race
    if (analyzed != null) {
        RaceAnalysisContent(analyzed.title, analyzed.analysis)
    } else if (isLoading) {
        CircularLoader()
    } else {
        RetryLoad { viewModel.retry(season, round) }
    }
}

@Composable
fun RaceAnalysisContent(title: String, analysis: RaceAnalysis) {
    var tab by rememberSaveable { mutableStateOf(AnalysisTab.PACE) }
    val compared = rememberCompared(analysis.drivers) { it.code }

    AnalysisPage(title, AnalysisTab.entries.map { it.title }, tab.ordinal, { tab = AnalysisTab.entries[it] }) {
        when (tab) {
            AnalysisTab.PACE -> PaceTab(analysis.drivers, compared)
            AnalysisTab.RACE -> RaceTab(analysis)
            AnalysisTab.QUALIFYING -> QualifyingTab(analysis, compared)
        }
        Text(
            text = stringResource(R.string.openf1_credit),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = MPadding),
        )
    }
}

@Preview(widthDp = 411, heightDp = 900)
@Composable
fun RaceAnalysisContentPreview() {
    MotorsportStatsTheme {
        Surface { RaceAnalysisContent("Austrian Grand Prix 2024", previewAnalysis) }
    }
}

@Preview(widthDp = 850, heightDp = 300)
@Composable
fun RaceAnalysisContentLandscapePreview() {
    MotorsportStatsTheme {
        Surface { RaceAnalysisContent("Austrian Grand Prix 2024", previewAnalysis) }
    }
}
