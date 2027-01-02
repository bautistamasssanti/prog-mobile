package com.example.motorsportstats.storage

import com.example.motorsportstats.data.f1.circuit.TitleRounds
import android.content.Context
import androidx.compose.ui.graphics.vector.PathParser
import com.example.motorsportstats.apiManager.ApiService
import com.example.motorsportstats.data.f1.circuit.CircuitHistory
import com.example.motorsportstats.functions.TrackLayout
import com.example.motorsportstats.functions.usedIn
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

// .github/workflows/update-circuits.yml writes them there every week
private const val NEWEST = "https://raw.githubusercontent.com/bautistamasssanti/prog-mobile/circuit-data/"
private const val TRACKS = "tracks.json"
private const val LAPS = "laps.json"

/**
 * The layouts and the laps of every circuit. The app comes with both files, written by tools/update_tracks.py,
 * and [update] leaves newer ones in [folder].
 */
@Singleton
class Tracks(
    private val folder: File,
    private val api: ApiService,
    private val checkPath: (String) -> Unit, // throws if it can not be drawn
    private val bundled: (file: String) -> String,
) {
    @Inject constructor(@ApplicationContext context: Context, api: ApiService) : this(
        File(context.filesDir, "circuits"), api, { PathParser().parsePathString(it) }, { file -> context.assets.open(file).reader().use { it.readText() } },
    )

    private class Circuits(read: (file: String) -> String) {
        val layouts = readTracks(read(TRACKS))
        val histories = readHistories(read(LAPS))
        val races = histories.values.sumOf { it.races.size }
    }

    private val mutex = Mutex()
    private var current: Circuits? = null

    private suspend fun circuits(): Circuits = mutex.withLock {
        current ?: withContext(Dispatchers.IO) {
            val own = Circuits(bundled)
            // A new version of the app can come with newer files than the saved ones, or with more data of the same races
            val saved = runCatching { Circuits { File(folder, it).readText() } }.getOrNull()
            if (saved != null && saved.races > own.races) saved else own
        }.also { current = it }
    }

    suspend fun layoutsOf(circuitId: String): List<TrackLayout> = circuits().layouts[circuitId].orEmpty()

    /** Null if the circuit is newer than the file. */
    suspend fun historyOf(circuitId: String): CircuitHistory? = circuits().histories[circuitId]

    suspend fun titleRoundsOf(season: Int): TitleRounds {
        val races = circuits().histories.values.flatMap { it.races }.filter { it.season == season }
        return TitleRounds(races.find { it.isDecider }?.round, races.find { it.isTeamDecider }?.round)
    }

    /** Saves the newest files. If they are broken it throws, and the ones of before stay. */
    suspend fun update() {
        val before = circuits()
        withContext(Dispatchers.IO) {
            val files = listOf(TRACKS, LAPS).associateWith { api.getFile(NEWEST + it).string() }
            val newest = Circuits(files::getValue)
            check(newest.races >= before.races) { "${newest.races} races, and there were ${before.races}" }
            for ((circuit, history) in newest.histories) for (race in history.races) {
                check(race.km > 0 && race.pole != null && newest.layouts.getValue(circuit).usedIn(race.season, race.round) != null) { "$circuit $race" }
            }
            newest.layouts.values.flatten().forEach { checkPath(it.path) }

            // Both files change at the same time
            val next = File(folder.path + ".new").apply { deleteRecursively(); mkdirs() }
            for ((file, text) in files) File(next, file).writeText(text)
            mutex.withLock {
                folder.deleteRecursively()
                check(next.renameTo(folder)) { "Not saved" }
                current = newest
            }
        }
    }
}

fun readTracks(json: String): Map<String, List<TrackLayout>> =
    Gson().fromJson(json, object : TypeToken<Map<String, List<TrackLayout>>>() {}.type)

fun readHistories(json: String): Map<String, CircuitHistory> =
    Gson().fromJson(json, object : TypeToken<Map<String, CircuitHistory>>() {}.type)
