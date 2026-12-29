package com.example.motorsportstats.seasons

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.Season


@HiltViewModel
class SeasonsScreenViewModel @Inject constructor(
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel() {
    private var _seasons = MutableStateFlow(listOf<Season>())
    val seasons = _seasons.asStateFlow()

    private var _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    init {
        getSeasons()
    }

    fun retryApiCall() = getSeasons()

    private fun getSeasons() {
        viewModelScope.launch {
            _showRetry.value = false
            _loading.value = true
            try {
                _seasons.value = apiServiceImpl.getSeasons()
            } catch (e: Exception) {
                _showRetry.value = true
            } finally {
                _loading.value = false
            }
        }
    }
}
