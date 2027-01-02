package com.example.motorsportstats.raceReport

import com.example.motorsportstats.storage.Tracks
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.race.RaceReport
import com.example.motorsportstats.functions.getUrlEnd
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RaceReportViewModel @Inject constructor(private val api: ApiServiceImpl, private val tracks: Tracks) : ViewModel() {

    private val _report = MutableStateFlow<RaceReport?>(null)
    val report = _report.asStateFlow()

    private val _photoUrl = MutableStateFlow("")
    val photoUrl = _photoUrl.asStateFlow()

    private val _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun load(season: Int, round: Int) {
        if (_report.value?.isComplete == true) return // the phone was turned
        _showRetry.value = false
        viewModelScope.launch {
            try {
                _report.value = api.getRaceReport(season, round, tracks.titleRoundsOf(season))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("RaceReport", "No report", e)
            }
            _showRetry.value = _report.value == null
            _report.value?.let { _photoUrl.value = api.getWikipediaThumbnailUrl(getUrlEnd(it.winnerDriver.url)).orEmpty() }
        }
    }
}
