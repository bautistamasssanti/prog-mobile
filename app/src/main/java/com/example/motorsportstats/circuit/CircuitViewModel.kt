package com.example.motorsportstats.circuit

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.circuit.CircuitHistory
import com.example.motorsportstats.data.f1.circuit.LoadedCircuit
import com.example.motorsportstats.functions.CircuitVersion
import com.example.motorsportstats.functions.getCircuitVersions
import com.example.motorsportstats.functions.newest
import com.example.motorsportstats.functions.usedIn
import com.example.motorsportstats.storage.Tracks
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** [start] is the place in [versions] of the layout of the race it was opened from. */
class CircuitPage(
    val name: String,
    val url: String,
    val versions: List<CircuitVersion>,
    val start: Int = 0,
    val isLoading: Boolean = false,
    val isComplete: Boolean = true, // false if any request failed
)

@HiltViewModel
class CircuitViewModel @Inject constructor(private val api: ApiServiceImpl, private val tracks: Tracks) : ViewModel() {

    private val _page = MutableStateFlow<CircuitPage?>(null)
    val page = _page.asStateFlow()

    private val _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun load(circuitId: String, season: Int, round: Int) {
        if (_page.value?.run { isLoading || isComplete } == true) return // the phone was turned
        _showRetry.value = false
        viewModelScope.launch {
            val layouts = tracks.layoutsOf(circuitId)
            val history = tracks.historyOf(circuitId)
            fun show(history: CircuitHistory, loaded: LoadedCircuit?) {
                val versions = getCircuitVersions(layouts, history.races + loaded?.newer.orEmpty(), loaded?.wins.orEmpty(), history.country)
                val used = layouts.usedIn(season, round) ?: layouts.newest()
                _page.value = CircuitPage(
                    history.name, history.url, versions, versions.indexOfFirst { it.layout == used }.coerceAtLeast(0),
                    isLoading = loaded == null, isComplete = loaded?.isComplete == true,
                )
            }
            // What is in the phone does not wait for the API
            if (history != null) show(history, loaded = null)
            try {
                val loaded = api.getCircuit(circuitId, history)
                val known = history ?: loaded.circuit?.run { CircuitHistory(circuitName, url, Location.country, emptyList()) }
                if (known != null) show(known, loaded)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Circuit", "No data", e)
            }
            _showRetry.value = _page.value == null
        }
    }
}
