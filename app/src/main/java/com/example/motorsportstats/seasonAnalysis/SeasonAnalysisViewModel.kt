package com.example.motorsportstats.seasonAnalysis

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.season.SeasonTeams
import com.example.motorsportstats.functions.getTeamSeasons
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

class AnalyzedSeason(val teams: SeasonTeams, val isQualifyingMissing: Boolean, val raceNames: Map<Int, String> = emptyMap())

@HiltViewModel
class SeasonAnalysisViewModel @Inject constructor(private val api: ApiServiceImpl) : ViewModel() {

    private val _season = MutableStateFlow<AnalyzedSeason?>(null)
    val season = _season.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private var isAsked = false

    fun load(year: Int) {
        if (!isAsked) retry(year) // and not when the phone is turned
    }

    /** What already arrived is saved, so it only asks for what is missing. */
    fun retry(year: Int) {
        isAsked = true
        _isLoading.value = true
        viewModelScope.launch {
            try {
                getSeason(year)?.let { _season.value = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SeasonAnalysis", "No season analysis", e)
            }
            _isLoading.value = false
        }
    }

    private suspend fun getSeason(year: Int): AnalyzedSeason? = coroutineScope {
        val weekends = api.getSeasonRaceWeekends(year)
        val hasSprints = weekends.any { it.Sprint != null }
        val results = async { api.getSeasonResults(year) }
        val sprints = async { if (hasSprints) api.getSeasonSprints(year) else emptyMap() }
        val standings = async { api.getConstructorStandings(year) }
        val qualifying = async {
            try {
                api.getSeasonQualifying(year)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SeasonAnalysis", "No qualifying times", e)
                null // the rest can be seen without them
            }
        }
        val teams = getTeamSeasons(results.await(), sprints.await(), qualifying.await().orEmpty(), standings.await())
        if (teams.teams.isEmpty()) null else AnalyzedSeason(
            teams, isQualifyingMissing = qualifying.await() == null, raceNames = weekends.associate { it.round.toInt() to it.raceName }
        )
    }
}
