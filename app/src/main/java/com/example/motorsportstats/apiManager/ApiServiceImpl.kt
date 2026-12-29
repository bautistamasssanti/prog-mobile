package com.example.motorsportstats.apiManager

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.Season
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

private const val LIMIT = 100 // max page size of the API
private const val FIRST_CONSTRUCTORS_SEASON = 1958

/** Every function throws if the request fails. An empty list means the API has no data yet. */
class ApiServiceImpl @Inject constructor(private val api: ApiService) {

    suspend fun getDriverStandings(year: Int): List<DriverStanding> = allPages { offset ->
        val data = api.getSeasonDriverStandings(year, LIMIT, offset).MRData
        data.total to data.StandingsTable.StandingsLists.flatMap { it.DriverStandings }
    }

    suspend fun getRoundDriverStandings(year: Int, round: Int): List<DriverStanding> =
        api.getRoundDriverStandings(year, round, LIMIT)
            .MRData.StandingsTable.StandingsLists.flatMap { it.DriverStandings }

    suspend fun getConstructorStandings(year: Int): List<ConstructorStanding> =
        if (year < FIRST_CONSTRUCTORS_SEASON) emptyList()
        else api.getSeasonConstructorStandings(year, LIMIT)
            .MRData.StandingsTable.StandingsLists.flatMap { it.ConstructorStandings }

    suspend fun getRoundConstructorStandings(year: Int, round: Int): List<ConstructorStanding> =
        if (year < FIRST_CONSTRUCTORS_SEASON) emptyList()
        else api.getRoundConstructorStandings(year, round, LIMIT)
            .MRData.StandingsTable.StandingsLists.flatMap { it.ConstructorStandings }

    suspend fun getLastRound(): Race = api.getLastRoundResults(LIMIT).MRData.RaceTable.Races.first()

    suspend fun getSeasons(): List<Season> = allPages { offset ->
        val data = api.getSeasons(LIMIT, offset).MRData
        data.total.toInt() to data.SeasonTable.Seasons
    }

    suspend fun getSeasonRaceWeekends(year: Int): List<RaceWeekend> =
        api.getSeasonRaceWeekends(year, LIMIT).MRData.RaceTable.Races

    suspend fun getRaceResults(year: Int, round: Int): List<Result> =
        api.getRaceResults(year, round, LIMIT).MRData.RaceTable.Races.flatMap { it.Results }

    suspend fun getQualifyingResults(year: Int, round: Int): List<QualifyingResult> =
        api.getQualifyingResults(year, round, LIMIT).MRData.RaceTable.Races.flatMap { it.QualifyingResults }

    suspend fun getSprintResults(year: Int, round: Int): List<Result> =
        api.getSprintResults(year, round, LIMIT).MRData.RaceTable.Races.flatMap { it.SprintResults }

    // The API only sorts from oldest to newest, so the total is needed to ask for the last ones
    suspend fun getDriverLastRaces(driverId: String, amount: Int): List<Race> {
        val total = api.getDriverResults(driverId, 1, 0).MRData.total.toInt()
        return api.getDriverResults(driverId, amount, (total - amount).coerceAtLeast(0)).MRData.RaceTable.Races
    }

    suspend fun getDriver(driverId: String): Driver =
        api.getDriver(driverId).MRData.DriverTable.Drivers.first()

    suspend fun getConstructor(constructorId: String): Constructor =
        api.getConstructor(constructorId).MRData.ConstructorTable.Constructors.first()

    /** A missing photo never blocks a screen, so failures are null. */
    suspend fun getWikipediaThumbnailUrl(title: String): String? = try {
        if (title.isEmpty()) null else api.getWikipediaSummary(title).thumbnail?.source
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private suspend fun <T> allPages(fetch: suspend (offset: Int) -> Pair<Int, List<T>>): List<T> {
        val all = mutableListOf<T>()
        do {
            val (total, page) = fetch(all.size)
            all += page
        } while (page.isNotEmpty() && all.size < total)
        return all
    }
}
