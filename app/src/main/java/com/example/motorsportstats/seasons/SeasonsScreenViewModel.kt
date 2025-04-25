package com.example.motorsportstats.seasons

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.Season


@HiltViewModel
class SeasonsScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel() {
    private var _seasons = MutableStateFlow(listOf<Season>())
    val seasons = _seasons.asStateFlow()

    private var _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    init {
        getSeasons()
    }

    fun retryApiCall() {
        _showRetry.value = false
        getSeasons()
    }

    private fun getSeasons() {
        _loading.value = true
        apiServiceImpl.getSeasons(
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _seasons.emit(it)
                }
                _showRetry.value = false
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
                _loading.value = false
            }
        )
    }
}