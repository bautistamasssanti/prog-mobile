package com.example.motorsportstats.season

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.data.f1.weekend.RaceWeekend

import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import javax.inject.Inject


@HiltViewModel
class SeasonScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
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

    private var _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun getSeasonStandings(season: Int){
        viewModelScope.launch {
            _season.value = season
            _loading.emit(true)
            try {
                val seasonResultsDeferred = viewModelScope.async { getSeasonRaceWeekends(season) }
                val driversDeferred = viewModelScope.async { getDriversStandings(season) }
                val constructorsDeferred = viewModelScope.async { getConstructorStandings(season) }
                seasonResultsDeferred.await()
                driversDeferred.await()
                constructorsDeferred.await()
                val seasonResults = _seasonRaceWeekends.first { it.isNotEmpty() }
                val drivers = _driverStandings.first { it.isNotEmpty() }
                val constructors = _constructorStandings.first { it.isNotEmpty() }
            } catch (e: Exception) {
                _showRetry.value = true
            } finally {
                _loading.value = false
            }
        }
    }

    fun retryApiCall(){
        viewModelScope.launch{
            _showRetry.emit(false)
        }
        getSeasonStandings(_season.value)
    }

    private fun getDriversStandings(year: Int) {

        apiServiceImpl.getDriverStandings(
            year = year,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _driverStandings.emit(it)
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getConstructorStandings(year: Int) {
        apiServiceImpl.getConstructorStandings(
            year = year,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _constructorStandings.emit(it)
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getSeasonRaceWeekends(year: Int) {
        apiServiceImpl.getSeasonRaceWeekends(
            year = year,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _seasonRaceWeekends.emit(it)
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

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