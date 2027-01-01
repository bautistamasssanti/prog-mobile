package com.example.motorsportstats.storage

import android.content.Context
import com.example.motorsportstats.functions.TrackLayout
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** The layouts of every circuit. The file is written by tools/update_tracks.py. */
@Singleton
class Tracks @Inject constructor(@ApplicationContext private val context: Context) {
    private val byCircuit by lazy { context.assets.open("tracks.json").reader().use { readTracks(it.readText()) } }

    suspend fun layoutsOf(circuitId: String): List<TrackLayout> = withContext(Dispatchers.IO) { byCircuit[circuitId].orEmpty() }
}

fun readTracks(json: String): Map<String, List<TrackLayout>> =
    Gson().fromJson(json, object : TypeToken<Map<String, List<TrackLayout>>>() {}.type)
