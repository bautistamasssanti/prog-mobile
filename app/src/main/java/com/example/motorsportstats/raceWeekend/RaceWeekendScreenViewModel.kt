package com.example.motorsportstats.raceWeekend

import java.time.Instant
import com.example.motorsportstats.functions.hasFinished
import com.example.motorsportstats.data.notifications.NotificationSession
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.apiManager.FIRST_OPENF1_SEASON
import com.example.motorsportstats.data.entity.FavoriteRaceWeekend
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.ConstructorResult
import com.example.motorsportstats.data.f1.race.RaceStory
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.standings.StandingEnum
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.functions.fillMissingTimes
import com.example.motorsportstats.functions.getConstructorRaceResults
import com.example.motorsportstats.functions.getUrlEnd
import com.example.motorsportstats.R
import com.example.motorsportstats.functions.Track
import com.example.motorsportstats.functions.getTrack
import com.example.motorsportstats.storage.Tracks
import com.example.motorsportstats.storage.MotorsportStatsDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class RaceWeekendScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceImpl: ApiServiceImpl,
    private val tracks: Tracks,
): ViewModel() {

    private val database = MotorsportStatsDatabase.getDatabase(context)
    val favoriteRaceWeekends = database.favoriteRaceWeekendDao().getAllRaceWeekendsFavorites().asFlow()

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

    private var _sprintResults = MutableStateFlow(listOf<Result>())
    val sprintResults = _sprintResults.asStateFlow()

    // Practices and both qualifyings, by their OpenF1 name
    private var _weekendSessions = MutableStateFlow(mapOf<String, List<QualifyingResult>>())
    val weekendSessions = _weekendSessions.asStateFlow()

    // The tyres, flags and weather of the race. Null while it loads
    private var _raceStory = MutableStateFlow<RaceStory?>(null)
    val raceStory = _raceStory.asStateFlow()

    private var _showRaceStory = MutableStateFlow(false)
    val showRaceStory = _showRaceStory.asStateFlow()

    private var raceStoryJob: Job? = null

    val qualifyingResults = combine(_qualifyingResults, _weekendSessions) { results, sessions ->
        fillMissingTimes(results, sessions["Qualifying"].orEmpty())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var _constructorStandings = MutableStateFlow(listOf<ConstructorStanding>())
    val constructorStandings = _constructorStandings.asStateFlow()

    private var _driverStandings = MutableStateFlow(listOf<DriverStanding>())
    val driverStandings = _driverStandings.asStateFlow()

    private var _imageUrl = MutableStateFlow("")
    val imageUrl = _imageUrl.asStateFlow()

    private var _track = MutableStateFlow<Track?>(null)
    val track = _track.asStateFlow()

    private var _loadingResults = MutableStateFlow(false)
    val loadingResults = _loadingResults.asStateFlow()

    private var _showResultsRetry = MutableStateFlow(false)
    val showResultsRetry = _showResultsRetry.asStateFlow()

    fun getRaceData(year: Int, round: Int) {
        viewModelScope.launch {
            _year.value = year
            _round.value = round
            _showRetry.value = false
            _showResultsRetry.value = false
            _loading.value = _raceWeekend.value.raceName.isEmpty()
            try {
                // The season calendar already has every race, and it is usually cached
                val calendar = apiServiceImpl.getSeasonRaceWeekends(year)
                val raceWeekend = calendar.first { it.round == round.toString() }
                _lastRoundOfSeason.value = calendar.size
                _track.value = getTrack(tracks.layoutsOf(raceWeekend.Circuit.circuitId), year, round, context.getString(R.string.since))
                _raceWeekend.value = raceWeekend
            } catch (e: Exception) {
                _showRetry.value = _raceWeekend.value.raceName.isEmpty()
                return@launch
            } finally {
                _loading.value = false
            }
            // Only for a circuit without its layouts
            if (_track.value == null) launch {
                apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(_raceWeekend.value.url))?.let { _imageUrl.value = it }
            }
            loadResults(year, round)
            _showRaceStory.value = year >= FIRST_OPENF1_SEASON && _raceResults.value.isNotEmpty()
            loadWeekendSessions()
        }
    }

    // Extra data from another API: if it fails, the rest of the screen stays the same
    private suspend fun loadWeekendSessions() {
        if (!hasFinished(NotificationSession.FREE_PRACTICE1)) return
        try {
            _weekendSessions.value = apiServiceImpl.getWeekendSessions(LocalDate.parse(_raceWeekend.value.date))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("RaceWeekend", "No practice data", e)
        }
    }

    /** Called when its card is on screen, because it takes several requests. Without the data the card goes away. */
    fun loadRaceStory() {
        if (raceStoryJob?.isActive == true || _raceStory.value != null) return
        raceStoryJob = viewModelScope.launch {
            try {
                _raceStory.value = apiServiceImpl.getRaceStory(LocalDate.parse(_raceWeekend.value.date), _raceResults.value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("RaceWeekend", "No race story", e)
            }
            _showRaceStory.value = _raceStory.value != null
        }
    }

    private suspend fun loadResults(year: Int, round: Int) = coroutineScope {
        val raceFinished = hasFinished(NotificationSession.RACE)
        val qualifyingFinished = hasFinished(NotificationSession.QUALIFYING)
        val sprintFinished = hasFinished(NotificationSession.SPRINT)

        _loadingResults.value = (raceFinished && (_raceResults.value.isEmpty() || _driverStandings.value.isEmpty())) ||
            (qualifyingFinished && _qualifyingResults.value.isEmpty()) ||
            (sprintFinished && _sprintResults.value.isEmpty())

        val race = async { !raceFinished || load(_raceResults) { apiServiceImpl.getRaceResults(year, round) } }
        val sprint = async { !sprintFinished || load(_sprintResults) { apiServiceImpl.getSprintResults(year, round) } }
        val others = listOf(
            launch { if (qualifyingFinished) load(_qualifyingResults) { apiServiceImpl.getQualifyingResults(year, round) } },
            launch { if (raceFinished) load(_driverStandings) { apiServiceImpl.getRoundDriverStandings(year, round) } },
            launch { if (raceFinished) load(_constructorStandings) { apiServiceImpl.getRoundConstructorStandings(year, round) } },
        )
        // Both are needed, otherwise the points per constructor would be incomplete
        if (race.await() && sprint.await()) {
            _constructorsRaceResults.value = getConstructorRaceResults(_raceResults.value, _sprintResults.value, year)
        }
        others.joinAll()
        _loadingResults.value = false
    }

    private fun hasFinished(session: NotificationSession) = _raceWeekend.value.hasFinished(session, Instant.now())

    /** Returns false if it failed. Data already on screen stays there. */
    private suspend fun <T> load(target: MutableStateFlow<List<T>>, fetch: suspend () -> List<T>): Boolean = try {
        target.value = fetch()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (target.value.isEmpty()) _showResultsRetry.value = true
        false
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

    fun addRaceWeekendToFavorites(
        season: Int,
        round: Int,
        name: String,
        raceDate: String
    ) {
        viewModelScope.launch {
            if (!(favoriteRaceWeekends.first().any { it.season == season && it.round == round })) {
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
            if (favoriteRaceWeekends.first().any { it.season == season && it.round == round }) {
                database.favoriteRaceWeekendDao().deleteFavoriteBySeasonAndRound(season, round)
            }
        }
    }
}