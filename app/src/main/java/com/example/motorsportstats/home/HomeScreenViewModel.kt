package com.example.motorsportstats.home

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.functions.getUrlEnd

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
class HomeScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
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

    init {
        getStandings()
    }

    fun retryApiCall() {
        viewModelScope.launch{
            _showRetry.emit(false)
        }
        getStandings()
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

    private fun getStandings() {
        viewModelScope.launch {
            try {
                _loading.value = true
                val loadLastRaceDeferred = async { getLastRace() }
                loadLastRaceDeferred.await()

                // Esperar solo el primer valor válido de _lastRace
                val race = _lastRace.first { it.season.isNotEmpty() }

                val driversDeferred = async { getDriversStandings(race.season.toInt()) }
                val constructorsDeferred = async { getConstructorStandings(race.season.toInt()) }
                driversDeferred.await()
                constructorsDeferred.await()
                val drivers = _driverStandings.first { it.isNotEmpty() }
                val constructors = _constructorStandings.first { it.isNotEmpty() }
                val getLastRaceWinnerImageUrlDeferred = async { getLastRaceWinnerImageUrl() }
                getLastRaceWinnerImageUrlDeferred.await()
            } catch (e: Exception) {
                _showRetry.value = true
            } finally {
                _loading.value = false
            }
        }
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

    private fun getLastRace() {
        apiServiceImpl.getLastRoundResponse(
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _lastRace.emit(it)
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getLastRaceWinnerImageUrl() {
        val id = getUrlEnd(_lastRace.value.Results.first().Driver.url)
        if (id.isNotEmpty()){
            apiServiceImpl.getWikipediaThumbnailUrl(
                id = id,
                context = context,
                onSuccess = {
                    viewModelScope.launch {
                        _driverImageUrl.emit(it)
                    }
                },
                onFail = {
                },
                loadingFinished = {
                }
            )
        }
    }

}