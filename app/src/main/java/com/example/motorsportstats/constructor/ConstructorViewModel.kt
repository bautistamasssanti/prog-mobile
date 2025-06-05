package com.example.motorsportstats.constructor

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.entity.FavoriteConstructor
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.functions.getUrlEnd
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
class ConstructorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel(){

    private val database = MotorsportStatsDatabase.getDatabase(context)
    val favoriteConstructors = database.favoriteConstructorDao().getAllConstructorsFavorites().asFlow()

    private var _constructorId = MutableStateFlow("")
    private val constructorId = _constructorId.asStateFlow()

    private var _constructor = MutableStateFlow(Constructor())
    val constructor = _constructor.asStateFlow()

    private var _constructorImageUrl = MutableStateFlow("")
    val constructorImageUrl = _constructorImageUrl.asStateFlow()

    private var _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun getConstructor(constructorId: String) {
        viewModelScope.launch {
            _constructorId.value = constructorId
            _loading.value = true
            try {
                val loadConstructorDeferred = viewModelScope.async {
                    getConstructorData()
                }
                loadConstructorDeferred.await()
                val constructor = _constructor.first { it.url.isNotEmpty() }
                val constructorImageDeferred = viewModelScope.async {
                    getConstructorImage()
                }
                constructorImageDeferred.await()
            } catch (e: Exception) {
                _showRetry.value = true
            } finally {
                _loading.value = false
            }
        }
    }

    private fun getConstructorData() {
        apiServiceImpl.getConstructor(
            context = context,
            constructorId = constructorId.value,
            onSuccess = {
                _constructor.value = it
            },
            onFail = {
                _showRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getConstructorImage() {
        val id = getUrlEnd(constructor.value.url)
        if (id.isNotEmpty()) {
            apiServiceImpl.getWikipediaThumbnailUrl(
                id = id,
                context = context,
                onSuccess = {
                    viewModelScope.launch {
                        _constructorImageUrl.emit(it)
                    }
                },
                onFail = {
                },
                loadingFinished = {
                }
            )
        }
    }

    fun retryApiCall() {
        _showRetry.value = false
        getConstructor(constructorId.value)
    }

    fun addConstructorToFavorites(
        constructorId: String,
        constructorName: String,
        constructorNationality: String,
        imageUrl: String
    ) {
        viewModelScope.launch {
            if (!(favoriteConstructors.first().any { it.constructorId == constructorId })) {
                val favoriteConstructor = FavoriteConstructor(
                    constructorId = constructorId,
                    constructorName = constructorName,
                    nationality = constructorNationality,
                    url = imageUrl
                )
                database.favoriteConstructorDao().addFavorite(favoriteConstructor)
            }
        }
    }

    fun removeConstructorFromFavorites(constructorId: String) {
        viewModelScope.launch {
            if (favoriteConstructors.first().any { it.constructorId == constructorId }) {
                database.favoriteConstructorDao().deleteFavoriteByConstructorId(constructorId)
            }
        }
    }
}