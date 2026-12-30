package com.example.motorsportstats.season


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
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
class SeasonScreenViewModel @Inject constructor(
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel()  {
    private var _season = MutableStateFlow(0)
    val season = _season.asStateFlow()

    private var _showDriversOrConstructors = MutableStateFlow(StandingEnum.Driver)
    val showDriversOrConstructors: StateFlow<StandingEnum> = _showDriversOrConstructors.asStateFlow()

    private var _driverStandings = MutableStateFlow(listOf<DriverStanding>())
    val driverStandings: StateFlow<List<DriverStanding>> = _driverStandings.asStateFlow()

    private var _constructorStandings = MutableStateFlow(listOf<ConstructorStanding>())
    val constructorStandings: StateFlow<List<ConstructorStanding>> = _constructorStandings.asStateFlow()

    private var _seasonRaceWeekends = MutableStateFlow(listOf<RaceWeekend>())
    val seasonRaceWeekends = _seasonRaceWeekends.asStateFlow()

    private var _seasons = MutableStateFlow(listOf<Int>())
    val seasons = _seasons.asStateFlow()

    private var _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun getSeasonStandings(season: Int) {
        viewModelScope.launch {
            try {
                _seasons.value = apiServiceImpl.getSeasons().map { it.season.toInt() }
            } catch (e: Exception) {
                // The season can be seen without the buttons to the previous and next ones
            }
        }
        viewModelScope.launch {
            _season.value = season
            _showRetry.value = false
            _loading.value = _seasonRaceWeekends.value.isEmpty()
            try {
                coroutineScope {
                    val weekends = async { apiServiceImpl.getSeasonRaceWeekends(season) }
                    val drivers = async { apiServiceImpl.getDriverStandings(season) }
                    val constructors = async { apiServiceImpl.getConstructorStandings(season) }
                    _driverStandings.value = drivers.await()
                    _constructorStandings.value = constructors.await()
                    _seasonRaceWeekends.value = weekends.await()
                }
            } catch (e: Exception) {
                _showRetry.value = _seasonRaceWeekends.value.isEmpty()
            } finally {
                _loading.value = false
            }
        }
    }

    suspend fun getPhotoUrl(driver: Driver): String =
        apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(driver.url)).orEmpty()

    fun retryApiCall() = getSeasonStandings(_season.value)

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
}