package com.example.motorsportstats.raceMap

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.race.RaceMap
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A race on screen and the moment it is at. */
class PlayedRace(val title: String, val map: RaceMap, lap: Int? = null) {
    val playback = Playback(map.firstLap, map.laps).apply { if (lap != null) openAt(lap) }
}

@HiltViewModel
class RaceMapViewModel @Inject constructor(private val api: ApiServiceImpl) : ViewModel() {

    private val _race = MutableStateFlow<PlayedRace?>(null)
    val race = _race.asStateFlow()

    private val _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun load(season: Int, round: Int, lap: Int?) {
        if (_race.value != null) return // the phone was turned
        _showRetry.value = false
        viewModelScope.launch {
            try {
                val weekend = api.getSeasonRaceWeekends(season).first { it.round == "$round" }
                val map = api.getRaceMap(LocalDate.parse(weekend.date), api.getRaceResults(season, round))
                _race.value = map?.let { PlayedRace("${weekend.raceName} $season", it, lap) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("RaceMap", "No race map", e)
            }
            _showRetry.value = _race.value == null
        }
    }
}
