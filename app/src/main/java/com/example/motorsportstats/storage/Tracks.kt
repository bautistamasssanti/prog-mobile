package com.example.motorsportstats.storage

import com.example.motorsportstats.data.f1.circuit.CircuitHistory
import android.content.Context
import com.example.motorsportstats.functions.TrackLayout
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** The layouts and the laps of every circuit. The files are written by tools/update_tracks.py. */
@Singleton
class Tracks @Inject constructor(@ApplicationContext private val context: Context) {
    private val byCircuit by lazy { readTracks(read("tracks.json")) }
    private val histories by lazy { readHistories(read("laps.json")) }

    private fun read(file: String) = context.assets.open(file).reader().use { it.readText() }

    suspend fun layoutsOf(circuitId: String): List<TrackLayout> = withContext(Dispatchers.IO) { byCircuit[circuitId].orEmpty() }

    /** Null if the circuit is newer than the file. */
    suspend fun historyOf(circuitId: String): CircuitHistory? = withContext(Dispatchers.IO) { histories[circuitId] }
}

fun readTracks(json: String): Map<String, List<TrackLayout>> =
    Gson().fromJson(json, object : TypeToken<Map<String, List<TrackLayout>>>() {}.type)

fun readHistories(json: String): Map<String, CircuitHistory> =
    Gson().fromJson(json, object : TypeToken<Map<String, CircuitHistory>>() {}.type)
