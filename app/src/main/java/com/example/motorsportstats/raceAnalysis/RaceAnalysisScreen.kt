package com.example.motorsportstats.raceAnalysis

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.example.motorsportstats.data.f1.race.AnalyzedDriver
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaceAnalysisContent(title: String, analysis: RaceAnalysis) {
    var tab by rememberSaveable { mutableStateOf(AnalysisTab.PACE) }
    var firstCode by rememberSaveable { mutableStateOf(analysis.drivers.first().code) }
    var secondCode by rememberSaveable { mutableStateOf(analysis.drivers.getOrElse(1) { analysis.drivers.first() }.code) }
    fun find(code: String): AnalyzedDriver = analysis.drivers.first { it.code == code }
    val compared = Compared(
        first = find(firstCode),
        second = find(secondCode),
        onFirst = {
            if (it.code == secondCode) secondCode = firstCode // they swap
            firstCode = it.code
        },
        onSecond = {
            if (it.code == firstCode) firstCode = secondCode
            secondCode = it.code
        },
    )

    BoxWithConstraints {
        val isOnItsSide = maxWidth > maxHeight // there the title and the tabs would take half of the height, so they move too
        val scroll = key(tab) { rememberScrollState() } // each tab begins at its top
        Column(modifier = Modifier.fillMaxSize().then(if (isOnItsSide) Modifier.verticalScroll(scroll) else Modifier)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(MPadding),
            )
            HorizontalDivider(thickness = XSLineWidth, color = red400)
            PrimaryTabRow(
                selectedTabIndex = tab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                indicator = { TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(tab.ordinal), color = red400) },
            ) {
                for (option in AnalysisTab.entries) {
                    Tab(selected = option == tab, onClick = { tab = option }, text = { Text(stringResource(option.title)) })
                }
            }
            Column(
                modifier = Modifier
                    .then(if (isOnItsSide) Modifier else Modifier.verticalScroll(scroll))
                    .padding(vertical = MPadding),
                verticalArrangement = Arrangement.spacedBy(MSpacing),
            ) {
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
