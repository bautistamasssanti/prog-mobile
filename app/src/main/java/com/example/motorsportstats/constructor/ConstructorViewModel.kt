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

    private var _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    private var _showRetry = MutableStateFlow(false)
    val showRetry = _showRetry.asStateFlow()

    fun getConstructor(constructorId: String) {
        viewModelScope.launch {
            _constructorId.value = constructorId
            _showRetry.value = false
            _loading.value = _constructor.value.constructorId.isEmpty()
            try {
                _constructor.value = apiServiceImpl.getConstructor(constructorId)
            } catch (e: Exception) {
                _showRetry.value = _constructor.value.constructorId.isEmpty()
            } finally {
                _loading.value = false
            }
            apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(_constructor.value.url))?.let { _constructorImageUrl.value = it }
        }
    }

    fun retryApiCall() = getConstructor(constructorId.value)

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