package com.example.motorsportstats.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

import androidx.hilt.navigation.compose.hiltViewModel

import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.components.standings.f1.Standings
import com.example.motorsportstats.data.f1.standings.StandingEnum


@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
){
    val viewModel = hiltViewModel<HomeScreenViewModel>()
    val showDriversOrConstructors by viewModel.showDriversOrConstructors.collectAsState()
    val lastRaceResults by viewModel.lastRace.collectAsState()
    val constructorStandings by viewModel.constructorStandings.collectAsState()
    val driverStandings by viewModel.driverStandings.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val isRetry by viewModel.showRetry.collectAsState()
    Column (
        modifier = Modifier
            .fillMaxHeight()
    ){
        if (isLoading) {
            CircularLoader()
        } else if (isRetry) {
            RetryLoad { viewModel.retryApiCall() }
        } else {
            if(!(driverStandings.isEmpty() || constructorStandings.isEmpty())){
                Standings(
                    onNavigate = onNavigate,
                    showDriversOrConstructors = showDriversOrConstructors,
                    roundNumber = lastRaceResults.round,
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
}