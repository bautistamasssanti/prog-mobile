package com.example.motorsportstats.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScheduleNotificationViewModel @Inject constructor(private val alerts: RaceAlerts) : ViewModel() {
    val isOn = alerts.isOn.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isError = MutableStateFlow(false)
    val isError = _isError.asStateFlow()

    fun toggle() {
        if (_isLoading.value) return
        _isLoading.value = true
        _isError.value = false
        viewModelScope.launch {
            try {
                if (alerts.isOn.first()) alerts.turnOff() else alerts.turnOn()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isError.value = true
            } finally {
                _isLoading.value = false
            }
        }
    }
}
