package com.example.motorsportstats.raceAnalysis

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

class AnalyzedRace(val title: String, val analysis: RaceAnalysis)

@HiltViewModel
class RaceAnalysisViewModel @Inject constructor(private val api: ApiServiceImpl) : ViewModel() {

    private val _race = MutableStateFlow<AnalyzedRace?>(null)
    val race = _race.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private var isAsked = false

    fun load(season: Int, round: Int) {
        if (!isAsked) retry(season, round) // and not when the phone is turned
    }

    /** What already arrived is saved, so it only asks for what is missing. */
    fun retry(season: Int, round: Int) {
        isAsked = true
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val weekend = api.getSeasonRaceWeekends(season).first { it.round == "$round" }
                val analysis = api.getRaceAnalysis(
                    LocalDate.parse(weekend.date), api.getRaceResults(season, round), api.getQualifyingResults(season, round)
                )
                if (analysis != null) _race.value = AnalyzedRace("${weekend.raceName} $season", analysis)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("RaceAnalysis", "No race analysis", e)
            }
            _isLoading.value = false
        }
    }
}
