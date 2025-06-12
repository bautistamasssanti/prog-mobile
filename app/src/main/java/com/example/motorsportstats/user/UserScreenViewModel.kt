package com.example.motorsportstats.user

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.functions.getUrlEnd
import com.example.motorsportstats.storage.MotorsportStatsDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel() {
    private val database = MotorsportStatsDatabase.getDatabase(context)
    val favoriteDrivers = database.favoriteDriverDao().getAllDriversFavorites().asFlow()
    val favoriteConstructors = database.favoriteConstructorDao().getAllConstructorsFavorites().asFlow()
    val favoriteRaceWeekends = database.favoriteRaceWeekendDao().getAllRaceWeekendsFavorites().asFlow()

    private var _favoriteDriverRaces = MutableStateFlow(listOf<Race>())
    val favoriteDriverRaces = _favoriteDriverRaces.asStateFlow()

    private var _isFavoriteDriverRacesLoading = MutableStateFlow(true)
    val isFavoriteDriverRacesLoading = _isFavoriteDriverRacesLoading.asStateFlow()

    private var _isFavoriteDriverRacesError = MutableStateFlow(false)
    val isFavoriteDriverRacesError = _isFavoriteDriverRacesError.asStateFlow()

    private var _favoriteDriverImageUrl = MutableStateFlow("")
    val favoriteDriverImageUrl = _favoriteDriverImageUrl.asStateFlow()

    private var _failedDriverImageLoad = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            if (favoriteDrivers.first().isNotEmpty()) {
                loadFavoriteDriverLastResults(
                    driverId = favoriteDrivers.first().first().driverId,
                )
            }
        }
    }

    fun loadFavoriteDriverLastResults(
        driverId: String,
        amountOfRounds: Int = 5
        ) {
        viewModelScope.launch {
            if (!_isFavoriteDriverRacesLoading.value) {
                _isFavoriteDriverRacesLoading.emit(true)
                Log.d("UserScreenViewModel", "emitted true")
                val loading = _isFavoriteDriverRacesLoading.first { it }
                Log.d("UserScreenViewModel", "passed loading check")
            }
            if (_isFavoriteDriverRacesError.value) {
                _isFavoriteDriverRacesError.emit(false)
            }
            val loading = _isFavoriteDriverRacesLoading.first { it }
            try {
                val driverRacesDeferred = async {
                    apiServiceImpl.getDriverLastRaces(
                        driverId = driverId,
                        amountOfRounds = amountOfRounds,
                        context = context,
                        onSuccess = {
                            viewModelScope.launch {
                                _favoriteDriverRaces.emit(it)
                            }
                        },
                        onFail = {
                            viewModelScope.launch {
                                _isFavoriteDriverRacesError.emit(true)
                            }
                        },
                        loadingFinished = {}
                    )
                }
                val driverImageDeferred = async {
                    getDriverImage(driverId)
                }
                driverRacesDeferred.await()
                val results = _favoriteDriverRaces.first { it.isNotEmpty() }
                driverImageDeferred.await()
                if (!_failedDriverImageLoad.value) {
                    val url = _favoriteDriverImageUrl.first { it.isNotEmpty() }
                }
            } catch (e: Exception) {
                _isFavoriteDriverRacesError.emit(true)
            } finally {
                Log.d("UserScreenViewModel", "finally block reached")
                _isFavoriteDriverRacesLoading.emit(false)
                val loading = _isFavoriteDriverRacesLoading.first { !it }
            }
        }
    }

    private suspend fun getDriverImage(driverId: String) {
        val id = getUrlEnd(favoriteDrivers.first().firstOrNull()?.driverUrl ?: "")
        if (id.isNotEmpty()) {
            viewModelScope.launch {
                _failedDriverImageLoad.emit(false)
            }
            apiServiceImpl.getWikipediaThumbnailUrl(
                id = id,
                context = context,
                onSuccess = {
                    viewModelScope.launch {
                        _favoriteDriverImageUrl.emit(it)
                    }
                },
                onFail = {
                    viewModelScope.launch {
                        _failedDriverImageLoad.emit(true)
                    }
                },
                loadingFinished = {
                }
            )
        }
    }
}