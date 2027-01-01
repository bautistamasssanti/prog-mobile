package com.example.motorsportstats.seasonAnalysis

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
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
import com.example.motorsportstats.raceAnalysis.Selectors
import com.example.motorsportstats.raceAnalysis.rememberCompared
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400

@Composable
fun SeasonAnalysisScreen(season: Int) {
    val viewModel = hiltViewModel<SeasonAnalysisViewModel>()
    LaunchedEffect(season) { viewModel.load(season) }
    val analyzed by viewModel.season.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val starts by viewModel.starts.collectAsState()

    val current = analyzed
    if (current != null) {
        SeasonAnalysisContent(season, current, isLoading, starts, viewModel::retryStarts) { viewModel.retry(season) }
    } else if (isLoading) {
        CircularLoader()
    } else {
        RetryLoad { viewModel.retry(season) }
    }
}

private enum class SeasonTab(@StringRes val title: Int) { TEAMS(R.string.teams), DRIVERS(R.string.driver_standings), TITLE(R.string.title) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonAnalysisContent(
    year: Int,
    season: AnalyzedSeason,
    isLoading: Boolean = false,
    starts: SeasonStarts = SeasonStarts.None,
    onRetryStarts: () -> Unit = {},
    onRetry: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(SeasonTab.TEAMS) }
    val (teams, drivers) = season.teams.teams to season.drivers.drivers
    val comparedTeams = rememberCompared(teams) { it.id }
    val comparedDrivers = rememberCompared(drivers) { it.id }
    val titleChoice = rememberTitleChoice()
    var chosenRound by rememberSaveable { mutableStateOf<Int?>(null) } // the same in every chart
    val chosen = ChosenRace(chosenRound, season.raceNames[chosenRound].orEmpty()) { chosenRound = it }

    BoxWithConstraints {
        val isOnItsSide = maxWidth > maxHeight // there the title and the selectors would take half of the height, so they move too
        val scroll = key(tab) { rememberScrollState() } // each tab begins at its top
        Column(modifier = Modifier.fillMaxSize().then(if (isOnItsSide) Modifier.verticalScroll(scroll) else Modifier)) {
            Text(
                text = stringResource(R.string.season_title, year),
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
                modifier = Modifier.padding(bottom = MPadding),
            ) {
                for (option in SeasonTab.entries) {
                    Tab(selected = option == tab, onClick = { tab = option }, text = { Text(stringResource(option.title)) })
                }
            }
            when (tab) {
                SeasonTab.TEAMS -> if (teams.size > 1) Selectors(comparedTeams, teams, R.string.compare_team) { it.name }
                SeasonTab.DRIVERS -> if (drivers.size > 1) Selectors(comparedDrivers, drivers, R.string.compare_driver) { it.name }
                SeasonTab.TITLE -> Unit // it has its own controls
            }
            Column(
                modifier = Modifier
                    .then(if (isOnItsSide) Modifier else Modifier.verticalScroll(scroll))
                    .padding(vertical = MPadding),
                verticalArrangement = Arrangement.spacedBy(MSpacing),
            ) {
                when (tab) {
                    SeasonTab.TEAMS -> {
                        val shown = listOf(comparedTeams.first, comparedTeams.second).distinct()
                        HighlightsCard(shown)
                        ChampionshipCard(season.teams.rounds, teams, shown, chosen)
                        if (season.isQualifyingMissing) MissingQualifyingCard(isLoading, onRetry)
                        else if (season.teams.hasQualifying) QualifyingPaceCard(season.teams.rounds, shown, chosen)
                        DriversCard(shown)
                        RaceDaysCard(shown)
                    }
                    SeasonTab.DRIVERS -> {
                        val shown = listOf(comparedDrivers.first, comparedDrivers.second).distinct()
                        DriverHighlightsCard(shown)
                        ChampionshipCard(season.drivers.rounds, drivers, shown, chosen)
                        if (season.isQualifyingMissing) MissingQualifyingCard(isLoading, onRetry)
                        else if (season.drivers.hasQualifying) QualifyingPaceCard(season.drivers.rounds, shown, chosen)
                        val (first, second) = comparedDrivers.first to comparedDrivers.second
                        if (first != second) HeadToHeadCard(first, second, season.drivers.hasQualifying)
                        TeammatesCard(drivers, shown, season.drivers.hasQualifying)
                        PlacesGainedCard(shown, starts, onRetryStarts)
                        ResultsCard(shown)
                    }
                    SeasonTab.TITLE -> TitleTab(season.title, titleChoice, chosen)
                }
            }
        }
    }
}

@Preview(widthDp = 411, heightDp = 2000)
@Composable
fun SeasonAnalysisContentPreview() {
    MotorsportStatsTheme { Surface { SeasonAnalysisContent(2024, AnalyzedSeason(previewTeams, previewDrivers, previewTitle, false)) {} } }
}

@Preview(widthDp = 850, heightDp = 300)
@Composable
fun SeasonAnalysisContentLandscapePreview() {
    MotorsportStatsTheme { Surface { SeasonAnalysisContent(2024, AnalyzedSeason(previewTeams, previewDrivers, previewTitle, false)) {} } }
}
