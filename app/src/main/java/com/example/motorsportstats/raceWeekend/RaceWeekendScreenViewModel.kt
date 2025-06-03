package com.example.motorsportstats.raceWeekend

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.entity.FavoriteRaceWeekend
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.ConstructorResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.data.f1.weekend.OptionalSession
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.SessionState
import com.example.motorsportstats.functions.adjustDateTime
import com.example.motorsportstats.functions.getConstructorRaceResults
import com.example.motorsportstats.functions.getUrlEnd
import com.example.motorsportstats.functions.hasDateTimePassed
import com.example.motorsportstats.storage.MotorsportStatsDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RaceWeekendScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel() {

    private val database = MotorsportStatsDatabase.getDatabase(context)

    val favoritesRaceWeekends = database.favoriteRaceWeekendDao().getAllRaceWeekendsFavorites().asFlow()

    fun addRaceWeekendToFavorites(
        season: Int,
        round: Int,
        name: String,
        raceDate: String
    ) {
        viewModelScope.launch {
            if (!(favoritesRaceWeekends.first().any { it.season == season && it.round == round })) {
                val raceWeekend = FavoriteRaceWeekend(
                    season = season,
                    round = round,
                    name = name,
                    raceDate = raceDate
                )
                database.favoriteRaceWeekendDao().addFavorite(raceWeekend)
            }
        }
    }

    fun removeRaceWeekendFromFavorites(
        season: Int,
        round: Int
    ) {
        viewModelScope.launch {
            if (favoritesRaceWeekends.first().any { it.season == season && it.round == round }) {
                database.favoriteRaceWeekendDao().deleteFavoriteBySeasonAndRound(season, round)
            }
        }
    }

    private var _year = MutableStateFlow(1950)
    private val year = _year.asStateFlow()

    private var _round = MutableStateFlow(1)
    val round = _round.asStateFlow()

    private var _lastRoundOfSeason = MutableStateFlow(1)
    val lastRoundOfSeason = _lastRoundOfSeason.asStateFlow()

    //where i get the data of which stuff to show, sprint, qualifying, free practice
    private var _raceWeekend = MutableStateFlow(RaceWeekend())
    val raceWeekend = _raceWeekend.asStateFlow()

    private var _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    private var _showDriversOrConstructors = MutableStateFlow(StandingEnum.Driver)
    val showDriversOrConstructors: StateFlow<StandingEnum> = _showDriversOrConstructors.asStateFlow()

    private var _raceResults = MutableStateFlow(listOf<Result>())
    val raceResults = _raceResults.asStateFlow()

    private var _constructorsRaceResults = MutableStateFlow(listOf<ConstructorResult>())
    val constructorsRaceResults = _constructorsRaceResults.asStateFlow()

    private var _qualifyingResults = MutableStateFlow(listOf<QualifyingResult>())
    val qualifyingResults = _qualifyingResults.asStateFlow()

    private var _sprintResults = MutableStateFlow(listOf<Result>())
    val sprintResults = _sprintResults.asStateFlow()

    private var _showSessions = OptionalSession.entries.associateWith { MutableStateFlow(false) }
    val showSessions = combine(_showSessions.values) {
        statesArray -> OptionalSession.entries.zip(statesArray).toMap()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, _showSessions.mapValues { false })

    private var _sessionStates = SessionState.entries.associateWith { MutableStateFlow(false) }
    val sessionStates = combine(_sessionStates.values) {
            statesArray -> SessionState.entries.zip(statesArray).toMap()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, _sessionStates.mapValues { false })

    private var _constructorStandings = MutableStateFlow(listOf<ConstructorStanding>())
    val constructorStandings = _constructorStandings.asStateFlow()

    private var _driverStandings = MutableStateFlow(listOf<DriverStanding>())
    val driverStandings = _driverStandings.asStateFlow()

    private var _imageUrl = MutableStateFlow("")
    val imageUrl = _imageUrl.asStateFlow()

    fun getRaceData(
        year: Int,
        round: Int,
    ) {
        viewModelScope.launch {
            _year.value = year
            _round.value = round
            _loading.value = true
            try {
                val raceWeekendDeferred = async {
                    getRaceWeekend()
                }
                val lastRoundDeferred = async {
                    getSeasonLastRound()
                }
                raceWeekendDeferred.await()
                lastRoundDeferred.await()
                val raceWeekend = _raceWeekend.first { it.raceName.isNotEmpty() }
                val lastRound = _lastRoundOfSeason.first { it > 1 } //should always return a value greater than 1
                setShows(raceWeekend)
                setTimeStates(raceWeekend)
                //secure that the race has ended
                // (not 100% effective since it could delay data for 2 hours being the max time)
                val raceResultsDeferred = if(_sessionStates[SessionState.RACE_FINISHED]?.value == true) {
                    async {
                        getRaceResults()
                    }
                } else {
                    null
                }
                //secure that there is a qualy data and that the qualy has ended
                // (not 100% effective but it's the min time it should last)
                val qualifyingResultsDeferred = if ((_showSessions[OptionalSession.QUALIFYING]?.value == true) && (_sessionStates[SessionState.QUALIFYING_FINISHED]?.value == true)) {
                    async {
                        getQualifyingResults()
                    }
                } else {
                    null
                }
                //secure that there is a sprint data and that the sprint has ended
                // (not 100% effective since it could delay data since sprint take around 30/40 min time)
                val sprintResultsDeferred = if ((_showSessions[OptionalSession.SPRINT]?.value == true) && (_sessionStates[SessionState.SPRINT_FINISHED]?.value == true)) {
                    async {
                        getSprintResults()
                    }
                } else {
                    null
                }
                val constructorStandingsDeferred = if (_sessionStates[SessionState.RACE_FINISHED]?.value == true) {
                    async {
                        getConstructorStandings()
                    }
                } else {
                    null
                }
                val driverStandingsDeferred = if (_sessionStates[SessionState.RACE_FINISHED]?.value == true) {
                    async {
                        getDriverStandings()
                    }
                } else {
                    null
                }
                val imageUrlDeferred = async {
                    getRaceWeekendImage()
                }
                imageUrlDeferred.await()
                raceResultsDeferred?.await()
                qualifyingResultsDeferred?.await()
                sprintResultsDeferred?.await()
                constructorStandingsDeferred?.await()
                driverStandingsDeferred?.await()
                if (_sessionStates[SessionState.RACE_FINISHED]?.value == true) {
                    val raceResults = _raceResults.first { it.isNotEmpty() }
                    val constructorStandings = _constructorStandings.first { it.isNotEmpty() }
                    val driverStandings = _driverStandings.first { it.isNotEmpty() }
                }
                if ((_showSessions[OptionalSession.QUALIFYING]?.value == true) && (_sessionStates[SessionState.QUALIFYING_FINISHED]?.value == true)) {
                    val qualifyingResults = _qualifyingResults.first { it.isNotEmpty() }
                }
                if ((_showSessions[OptionalSession.SPRINT]?.value == true) && (_sessionStates[SessionState.SPRINT_FINISHED]?.value == true)) {
                    val sprintResults = _sprintResults.first { it.isNotEmpty() }
                }
                if (_year.value >= 1958 && _raceResults.value.isNotEmpty()) {
                    val constructorsRaceResultsDeferred = async {
                        getConstructorsRaceResults()
                    }
                    constructorsRaceResultsDeferred.await()
                    val constructorsRaceResults = _constructorsRaceResults.first { it.isNotEmpty() }
                }
                val imageUrl = _imageUrl.first { it.isNotEmpty() }
            } catch (e: Exception) {
                e.printStackTrace()
                _showRetry.value = true
            } finally {
                _loading.value = false
            }
        }
    }

    private fun getRaceWeekend() {
        apiServiceImpl.getRaceWeekend(
            year = year.value,
            round = round.value,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _raceWeekend.value = it
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun setShows(raceWeekend: RaceWeekend) {
        _showSessions[OptionalSession.FREE_PRACTICE1]?.value = raceWeekend.FirstPractice != null
        _showSessions[OptionalSession.FREE_PRACTICE2]?.value = raceWeekend.SecondPractice != null
        _showSessions[OptionalSession.FREE_PRACTICE3]?.value = raceWeekend.ThirdPractice != null
        _showSessions[OptionalSession.SPRINT]?.value = raceWeekend.Sprint != null
        _showSessions[OptionalSession.SPRINT_QUALIFYING]?.value = raceWeekend.SprintQualifying != null
        _showSessions[OptionalSession.QUALIFYING]?.value = raceWeekend.Qualifying != null
    }

    private fun setTimeStates(raceWeekend: RaceWeekend) {
        val raceOffset = 2
        val qualifyingOffset = 1
        val sprintOffset = 1
        val freePracticeOffset = 1
        _sessionStates[SessionState.RACE_STARTED]?.value = hasSessionPassed(date = raceWeekend.date, time = raceWeekend.time)
        _sessionStates[SessionState.RACE_FINISHED]?.value = hasSessionPassed(date = raceWeekend.date, time = raceWeekend.time, offsetHours = raceOffset)
        if (_showSessions[OptionalSession.QUALIFYING]?.value == true) {
            _sessionStates[SessionState.QUALIFYING_STARTED]?.value = hasSessionPassed(date = raceWeekend.Qualifying?.date, time = raceWeekend.Qualifying?.time)
            _sessionStates[SessionState.QUALIFYING_FINISHED]?.value = hasSessionPassed(date = raceWeekend.Qualifying?.date, time = raceWeekend.Qualifying?.time, offsetHours = qualifyingOffset)
        }
        if (_showSessions[OptionalSession.SPRINT]?.value == true) {
            _sessionStates[SessionState.SPRINT_STARTED]?.value = hasSessionPassed(date = raceWeekend.Sprint?.date, time = raceWeekend.Sprint?.time)
            _sessionStates[SessionState.SPRINT_FINISHED]?.value = hasSessionPassed(date = raceWeekend.Sprint?.date, time = raceWeekend.Sprint?.time, offsetHours = sprintOffset)
        }
        if (_showSessions[OptionalSession.SPRINT_QUALIFYING]?.value == true) {
            _sessionStates[SessionState.SPRINT_QUALIFYING_STARTED]?.value = hasSessionPassed(date = raceWeekend.SprintQualifying?.date, time = raceWeekend.SprintQualifying?.time)
            _sessionStates[SessionState.SPRINT_QUALIFYING_FINISHED]?.value = hasSessionPassed(date = raceWeekend.SprintQualifying?.date, time = raceWeekend.SprintQualifying?.time, offsetHours = sprintOffset)
        }
        if (_showSessions[OptionalSession.FREE_PRACTICE1]?.value == true) {
            _sessionStates[SessionState.FREE_PRACTICE1_STARTED]?.value = hasSessionPassed(date = raceWeekend.FirstPractice?.date, time = raceWeekend.FirstPractice?.time)
            _sessionStates[SessionState.FREE_PRACTICE1_FINISHED]?.value = hasSessionPassed(date = raceWeekend.FirstPractice?.date, time = raceWeekend.FirstPractice?.time, offsetHours = freePracticeOffset)
        }
        if (_showSessions[OptionalSession.FREE_PRACTICE2]?.value == true) {
            _sessionStates[SessionState.FREE_PRACTICE2_STARTED]?.value = hasSessionPassed(date = raceWeekend.SecondPractice?.date, time = raceWeekend.SecondPractice?.time)
            _sessionStates[SessionState.FREE_PRACTICE2_FINISHED]?.value = hasSessionPassed(date = raceWeekend.SecondPractice?.date, time = raceWeekend.SecondPractice?.time, offsetHours = freePracticeOffset)
        }
        if (_showSessions[OptionalSession.FREE_PRACTICE3]?.value == true) {
            _sessionStates[SessionState.FREE_PRACTICE3_STARTED]?.value = hasSessionPassed(date = raceWeekend.ThirdPractice?.date, time = raceWeekend.ThirdPractice?.time)
            _sessionStates[SessionState.FREE_PRACTICE3_FINISHED]?.value = hasSessionPassed(date = raceWeekend.ThirdPractice?.date, time = raceWeekend.ThirdPractice?.time, offsetHours = freePracticeOffset)
        }
    }

    private fun hasSessionPassed(
        date: String?,
        time: String?,
        offsetHours: Int = 0
    ): Boolean {
        val safeDate = date?.takeIf { it.isNotEmpty() } ?: "2000-01-01"
        val safeTime = time?.takeIf { it.isNotEmpty() } ?: "00:00:00Z"
        return hasDateTimePassed(adjustDateTime(safeDate, safeTime, offsetHours))
    }

    private fun getRaceResults() {
        apiServiceImpl.getRaceResults(
            year = year.value,
            round = round.value,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _raceResults.value = it.Results
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getQualifyingResults() {
        apiServiceImpl.getQualifyingResults(
            year = year.value,
            round = round.value,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _qualifyingResults.value = it.QualifyingResults
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getSprintResults() {
        apiServiceImpl.getSprintResults(
            year = year.value,
            round = round.value,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _sprintResults.value = it.SprintResults
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getConstructorsRaceResults() {
        viewModelScope.launch {
            _constructorsRaceResults.emit(getConstructorRaceResults(
                _raceResults.value,
                _sprintResults.value
                , _year.value
            ))
        }
    }

    private fun getConstructorStandings() {
        apiServiceImpl.getRoundConstructorStandings(
            year = year.value,
            round = round.value,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _constructorStandings.emit(it)
                }
            },
            onFail = {
            },
            loadingFinished = {
            }
        )
    }

    private fun getDriverStandings() {
        apiServiceImpl.getRoundDriverStandings(
            year = year.value,
            round = round.value,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _driverStandings.emit(it)
                }
            },
            onFail = {
            },
            loadingFinished = {
            }
        )
    }

    private fun getRaceWeekendImage() {
        val id = getUrlEnd(raceWeekend.value.url)
        if (id.isNotEmpty()) {
            apiServiceImpl.getWikipediaThumbnailUrl(
                id = id,
                context = context,
                onSuccess = {
                    viewModelScope.launch {
                        _imageUrl.emit(it)
                    }
                },
                onFail = {
                },
                loadingFinished = {
                }
            )
        }
    }

    //if there ever is an endpoint that allows to get the last round without this overhead, replace this call
    private fun getSeasonLastRound() {
        apiServiceImpl.getSeasonRaceWeekends(
            year = _year.value,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    if (it.isNotEmpty()) {
                        _lastRoundOfSeason.emit(it.size)
                    } else {
                        //if we have an empty list it is obvious that something went wrong
                        _showRetry.value = true
                    }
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

    fun retryApiCall() {
        getRaceData(
            year = year.value,
            round = round.value,
        )
    }
}