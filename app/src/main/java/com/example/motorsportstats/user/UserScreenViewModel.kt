package com.example.motorsportstats.user

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.R
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.functions.getUrlEnd
import com.example.motorsportstats.storage.MotorsportStatsDatabase
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

const val TAG = "UserViewModel"

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@HiltViewModel
class UserScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel() {
    private val database = MotorsportStatsDatabase.getDatabase(context)
    val favoriteDrivers = database.favoriteDriverDao().getAllDriversFavorites().asFlow()
    val favoriteConstructors = database.favoriteConstructorDao().getAllConstructorsFavorites().asFlow()
    val favoriteRaceWeekends = database.favoriteRaceWeekendDao().getAllRaceWeekendsFavorites().asFlow()

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val credentialManager = CredentialManager.create(context)

    private val _userData = MutableStateFlow(auth.currentUser)
    val userData = _userData.asStateFlow()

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

    fun launchCredentialManager() {
        // Instantiate a Google sign-in request
        val googleIdOption = GetGoogleIdOption.Builder()
            // Your server's client ID, not your Android client ID.
            .setServerClientId(context.getString(R.string.google))
            // Only show accounts previously used to sign in.
            .setFilterByAuthorizedAccounts(false)
            .build()

        // Create the Credential Manager request
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        viewModelScope.launch {
            try {
                // Launch Credential Manager UI
                val result = credentialManager.getCredential(
                    context = context,
                    request = request
                )

                // Extract credential from the result returned by Credential Manager
                handleSignIn(result.credential)
            } catch (e: GetCredentialException) {
                Log.e(TAG, "Couldn't retrieve user's credentials: ${e.localizedMessage}")
            }
        }
    }

    private fun handleSignIn(credential: Credential) {
        // Check if credential is of type Google ID
        if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            // Create Google ID Token
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)

            // Sign in to Firebase with using the token
            firebaseAuthWithGoogle(googleIdTokenCredential.idToken)
        } else {
            Log.w(TAG, "Credential is not of type Google ID!")
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // Sign in success, update UI with the signed-in user's information
                    Log.d(TAG, "signInWithCredential:success")
                    val user = auth.currentUser
                    viewModelScope.launch {
                        _userData.emit(user)
                    }
                } else {
                    // If sign in fails, display a message to the user
                    viewModelScope.launch {
                        _userData.emit(null)
                    }
                    Log.w(TAG, "signInWithCredential:failure", task.exception)
                }
            }
    }

    fun signOut() {
        // Firebase sign out
        auth.signOut()

        // When a user signs out, clear the current user credential state from all credential providers.
        viewModelScope.launch {
            try {
                val clearRequest = ClearCredentialStateRequest()
                credentialManager.clearCredentialState(clearRequest)
                viewModelScope.launch {
                    _userData.emit(null)
                }
            } catch (e: ClearCredentialException) {
                Log.e(TAG, "Couldn't clear user credentials: ${e.localizedMessage}")
            }
        }
    }
}