package com.example.motorsportstats.driver

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.R

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.entity.FavoriteDriver
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.functions.getUrlEnd
import com.example.motorsportstats.security.BiometricAuthManager
import com.example.motorsportstats.storage.MotorsportStatsDatabase

import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

import javax.inject.Inject


@HiltViewModel
class DriverScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceImpl: ApiServiceImpl,
    private val biometricAuthManager: BiometricAuthManager,
): ViewModel() {

    private val database = MotorsportStatsDatabase.getDatabase(context)
    val favoriteDrivers = database.favoriteDriverDao().getAllDriversFavorites().asFlow()

    private var _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated = _isAuthenticated.asStateFlow()

    private var _driverId = MutableStateFlow("")
    private val driverId = _driverId.asStateFlow()

    private var _driver = MutableStateFlow(Driver())
    val driver = _driver.asStateFlow()

    private var _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    private var _driverImageUrl = MutableStateFlow("")
    val driverImageUrl = _driverImageUrl.asStateFlow()

    private fun getDriverImage() {
        val id = getUrlEnd(driver.value.url)
        if (id.isNotEmpty()) {
            apiServiceImpl.getWikipediaThumbnailUrl(
                id = id,
                context = context,
                onSuccess = {
                    viewModelScope.launch {
                        _driverImageUrl.emit(it)
                    }
                },
                onFail = {
                },
                loadingFinished = {
                }
            )
        }
    }

    private fun getDriverData() {
        apiServiceImpl.getDriver(
            driverId = _driverId.value,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _driver.value = it
                }
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    fun getDriver(driverId: String) {
        viewModelScope.launch {
            _driverId.value = driverId
            _loading.value = true
            try {
                val loadDriverDataDeferred = viewModelScope.async {
                    getDriverData()
                }
                loadDriverDataDeferred.await()
                val driver = _driver.first { it.url.isNotEmpty() }
                val driverImageDeferred = viewModelScope.async {
                    getDriverImage()
                }
                driverImageDeferred.await()
            } catch (e: Exception) {
                _showRetry.value = true
            } finally {
                _loading.value = false
            }
        }
    }

    fun retryApiCall() {
        getDriver(driverId.value)
    }



    fun addDriverToFavorites(
        driverId: String,
        driverName: String,
        driverSurname: String,
        driverNationality: String,
        driverNumber: String = "",
        driverUrl: String = "",
        context: Context
    ) {
        biometricAuthManager.authenticate(
            context,
            onSuccess = {
                _isAuthenticated.value = true
                viewModelScope.launch {
                    if (!(favoriteDrivers.first().any { it.driverId == driverId })) {
                        val favoriteDriver = FavoriteDriver(
                            driverId = driverId,
                            driverName = driverName,
                            driverSurname = driverSurname,
                            driverNationality = driverNationality,
                            driverNumber = driverNumber,
                            driverUrl = driverUrl
                        )
                        database.favoriteDriverDao().addFavorite(favoriteDriver)
                    }
                }
            },
            onError = {
                _isAuthenticated.value = false
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.authentication_error),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            },
            onFail = {
                _isAuthenticated.value = false
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.authentication_failed),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        )
    }fun removeDriverFromFavorites(driverId: String, context: Context) {
        biometricAuthManager.authenticate(
            context,
            onSuccess = {
                _isAuthenticated.value = true
                viewModelScope.launch {
                    if (favoriteDrivers.first().any { it.driverId == driverId }) {
                        database.favoriteDriverDao().deleteFavoriteByDriverId(driverId)
                    }
                }
            },
            onError = {
                _isAuthenticated.value = false
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.authentication_error),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            },
            onFail = {
                _isAuthenticated.value = false
                android.widget.Toast.makeText(
                    context,
                    context.getString(R.string.authentication_failed),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

}