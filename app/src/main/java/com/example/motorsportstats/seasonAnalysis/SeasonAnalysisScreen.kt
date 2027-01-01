package com.example.motorsportstats.seasonAnalysis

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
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

    val current = analyzed
    if (current != null) {
        SeasonAnalysisContent(season, current, isLoading) { viewModel.retry(season) }
    } else if (isLoading) {
        CircularLoader()
    } else {
        RetryLoad { viewModel.retry(season) }
    }
}

@Composable
fun SeasonAnalysisContent(year: Int, season: AnalyzedSeason, isLoading: Boolean = false, onRetry: () -> Unit) {
    val teams = season.teams.teams
    val compared = rememberCompared(teams) { it.id }
    val shown = listOf(compared.first, compared.second).distinct()
    var chosenRound by rememberSaveable { mutableStateOf<Int?>(null) } // the same in both charts
    val chosen = ChosenRace(chosenRound, season.raceNames[chosenRound].orEmpty()) { chosenRound = it }

    BoxWithConstraints {
        val isOnItsSide = maxWidth > maxHeight // there the title and the selectors would take half of the height, so they move too
        val scroll = rememberScrollState()
        Column(modifier = Modifier.fillMaxSize().then(if (isOnItsSide) Modifier.verticalScroll(scroll) else Modifier)) {
            Text(
                text = stringResource(R.string.season_teams, year),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(MPadding),
            )
            HorizontalDivider(thickness = XSLineWidth, color = red400, modifier = Modifier.padding(bottom = MPadding))
            if (teams.size > 1) Selectors(compared, teams, R.string.compare_team) { it.name }
            Column(
                modifier = Modifier
                    .then(if (isOnItsSide) Modifier else Modifier.verticalScroll(scroll))
                    .padding(vertical = MPadding),
                verticalArrangement = Arrangement.spacedBy(MSpacing),
            ) {
                HighlightsCard(shown)
                ChampionshipCard(season.teams, shown, chosen)
                if (season.isQualifyingMissing) MissingQualifyingCard(isLoading, onRetry)
                else if (season.teams.hasQualifying) QualifyingPaceCard(season.teams, shown, chosen)
                DriversCard(shown)
                RaceDaysCard(shown)
            }
        }
    }
}

@Preview(widthDp = 411, heightDp = 2000)
@Composable
fun SeasonAnalysisContentPreview() {
    MotorsportStatsTheme { Surface { SeasonAnalysisContent(2024, AnalyzedSeason(previewTeams, false)) {} } }
}

@Preview(widthDp = 850, heightDp = 300)
@Composable
fun SeasonAnalysisContentLandscapePreview() {
    MotorsportStatsTheme { Surface { SeasonAnalysisContent(2024, AnalyzedSeason(previewTeams, false)) {} } }
}
