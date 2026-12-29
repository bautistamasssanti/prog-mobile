package com.example.motorsportstats.home


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.functions.getUrlEnd

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import javax.inject.Inject


@HiltViewModel
class HomeScreenViewModel @Inject constructor(
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel() {
    private var _showDriversOrConstructors = MutableStateFlow(StandingEnum.Driver)
    val showDriversOrConstructors: StateFlow<StandingEnum> = _showDriversOrConstructors.asStateFlow()

    private var _lastRace = MutableStateFlow(Race())
    val lastRace: StateFlow<Race> = _lastRace.asStateFlow()

    private var _driverStandings = MutableStateFlow(listOf<DriverStanding>())
    val driverStandings: StateFlow<List<DriverStanding>> = _driverStandings.asStateFlow()

    private var _constructorStandings = MutableStateFlow(listOf<ConstructorStanding>())
    val constructorStandings: StateFlow<List<ConstructorStanding>> = _constructorStandings.asStateFlow()

    private var _driverImageUrl = MutableStateFlow("")
    val driverImageUrl = _driverImageUrl.asStateFlow()

    private var _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun retryApiCall() = load()

    fun showDrivers() {
        viewModelScope.launch {
            _showDriversOrConstructors.emit(
                StandingEnum.Driver
            )
        }
    }

    fun showConstructors() {
        viewModelScope.launch {
            _showDriversOrConstructors.emit(
                StandingEnum.Constructor
            )
        }
    }

    fun load() {
        viewModelScope.launch {
            _showRetry.value = false
            _loading.value = _lastRace.value.season.isEmpty()
            try {
                val race = apiServiceImpl.getLastRound()
                val year = race.season.toInt()
                coroutineScope {
                    val drivers = async { apiServiceImpl.getDriverStandings(year) }
                    val constructors = async { apiServiceImpl.getConstructorStandings(year) }
                    _driverStandings.value = drivers.await()
                    _constructorStandings.value = constructors.await()
                }
                _lastRace.value = race
            } catch (e: Exception) {
                _showRetry.value = _lastRace.value.season.isEmpty()
            } finally {
                _loading.value = false
            }
            val winner = _lastRace.value.Results.firstOrNull()?.Driver ?: return@launch
            apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(winner.url))?.let { _driverImageUrl.value = it }
        }
    }
}
