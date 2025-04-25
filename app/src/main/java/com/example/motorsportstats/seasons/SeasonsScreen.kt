package com.example.motorsportstats.seasons

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import androidx.hilt.navigation.compose.hiltViewModel

import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.data.f1.Season
import com.example.motorsportstats.navigation.MotorsportStatsScreen

import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400


@Composable
fun SeasonsScreen(
    onNavigate: (String) -> Unit,
){
    val viewModel = hiltViewModel<SeasonsScreenViewModel>()
    val seasons by viewModel.seasons.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val retry by viewModel.showRetry.collectAsState()
    Column (modifier = Modifier.fillMaxSize()) {
        if (loading) {
            CircularLoader()
        } else if (retry) {
            RetryLoad {
                viewModel.retryApiCall()
            }
        } else {
            val groupedByDecade = seasons
                .sortedByDescending { it.season }
                .groupBy { "${it.season.take(3)}0s" }
            LazyColumn (
                verticalArrangement = Arrangement.spacedBy(MSpacing)
            ){
                groupedByDecade.forEach { (decade, seasons) ->
                    item{
                        DecadeCard(
                            onNavigate = onNavigate,
                            decade = decade,
                            seasons = seasons
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DecadeCard(
    onNavigate: (String) -> Unit,
    decade: String,
    seasons: List<Season>,
) {
    Row (
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(MPadding),
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
    ) {
        Text(
            text = decade,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        VerticalDivider(
            thickness = XSLineWidth,
            color = red400
        )
        Column (
            Modifier.padding(top = MPadding, bottom = MPadding),
        ){
            HorizontalDivider(
                thickness = XSLineWidth,
                color = red400
            )
            seasons.reversed().forEach(
            ) { season ->
                SeasonCard(
                    onNavigate = onNavigate,
                    season = season
                )
                HorizontalDivider(
                    thickness = XSLineWidth,
                    color = red400
                )
            }
        }
    }
}

@Composable
fun SeasonCard(
    onNavigate: (String) -> Unit,
    season: Season
) {
    Row (
        modifier = Modifier
            .clickable { onNavigate(MotorsportStatsScreen.Season.name + "/" + season.season) }
            .fillMaxWidth().padding(MPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
    ){
        Text(
            text = "${season.season} ${stringResource(R.string.season)}",
            style = MaterialTheme.typography.titleLarge,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SeasonCardPreview() {
    SeasonCard(
        onNavigate = {},
        season = Season(
            season = "2023",
            url = "https://www.formula1.com/en/racing-results.html"
        )
    )
}

@Preview(showBackground = true)
@Composable
fun DecadeCardPreview() {
    DecadeCard(
        onNavigate = {},
        decade = "2020s",
        seasons = listOf(
            Season(
                season = "2023",
                url = "https://www.formula1.com/en/racing-results.html"
            ),
            Season(
                season = "2022",
                url = "https://www.formula1.com/en/racing-results.html"
            )
        )
    )
}