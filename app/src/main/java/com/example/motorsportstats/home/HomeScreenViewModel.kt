package com.example.motorsportstats.home


import kotlinx.coroutines.CancellationException
import com.example.motorsportstats.functions.getRaceReport
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.race.RaceReport
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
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
    private var _lastRace = MutableStateFlow(Race())
    val lastRace: StateFlow<Race> = _lastRace.asStateFlow()

    private var _driverStandings = MutableStateFlow(listOf<DriverStanding>())
    val driverStandings: StateFlow<List<DriverStanding>> = _driverStandings.asStateFlow()

    private var _constructorStandings = MutableStateFlow(listOf<ConstructorStanding>())
    val constructorStandings: StateFlow<List<ConstructorStanding>> = _constructorStandings.asStateFlow()

    private var _driverImageUrl = MutableStateFlow("")
    val driverImageUrl = _driverImageUrl.asStateFlow()

    // Null while it is being written
    private var _report = MutableStateFlow<RaceReport?>(null)
    val report = _report.asStateFlow()

    private var _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun retryApiCall() = load()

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
            val race = _lastRace.value
            val winner = race.Results.firstOrNull()?.Driver ?: return@launch
            launch { _report.value = getReport(race) }
            apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(winner.url))?.let { _driverImageUrl.value = it }
        }
    }

    /** If the whole one fails, the results are enough to tell who won. */
    private suspend fun getReport(race: Race): RaceReport? = try {
        apiServiceImpl.getRaceReport(race.season.toInt(), race.round.toInt())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        getRaceReport(RaceWeekend(race.season, race.round, race.url, race.raceName, race.Circuit, race.date), race.Results)
    }
}
