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
import com.example.motorsportstats.functions.getSessionResults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

private const val LIMIT = 100 // max page size of the API
private const val FIRST_CONSTRUCTORS_SEASON = 1958
private const val ONLY_SAVED = "only-if-cached"
private const val FIRST_OPENF1_SEASON = 2023
private val openF1Sessions = setOf("Practice 1", "Practice 2", "Practice 3", "Sprint Qualifying", "Qualifying")

/** How old a copy of the weekend can be: never from before the third day after the race, when it is final. */
fun maxStaleDays(raceDate: LocalDate, today: LocalDate): Int =
    ChronoUnit.DAYS.between(raceDate.plusDays(3), today).coerceIn(0, 30).toInt()

/** Every function throws if the request fails. An empty list means the API has no data yet. */
@Singleton
class ApiServiceImpl @Inject constructor(private val api: ApiService) {

    // The tables already bring the whole profile of each driver and team
    private val drivers = ConcurrentHashMap<String, Driver>()
    private val constructors = ConcurrentHashMap<String, Constructor>()

    suspend fun getDriverStandings(year: Int): List<DriverStanding> = allPages { offset ->
        val data = api.getSeasonDriverStandings(year, LIMIT, offset).MRData
        data.total to data.StandingsTable.StandingsLists.flatMap { it.DriverStandings }.onEach(::remember)
    }

    suspend fun getRoundDriverStandings(year: Int, round: Int): List<DriverStanding> {
        // After the last race, the standings of the season are the ones of that round
        val season = saved { api.getSeasonDriverStandings(year, LIMIT, 0, ONLY_SAVED) }?.MRData
        val lists = season?.StandingsTable?.StandingsLists
            ?.takeIf { season.total <= LIMIT && it.firstOrNull()?.round == round.toString() }
            ?: api.getRoundDriverStandings(year, round, LIMIT).MRData.StandingsTable.StandingsLists
        return lists.flatMap { it.DriverStandings }.onEach(::remember)
    }

    suspend fun getConstructorStandings(year: Int): List<ConstructorStanding> =
        if (year < FIRST_CONSTRUCTORS_SEASON) emptyList()
        else api.getSeasonConstructorStandings(year, LIMIT)
            .MRData.StandingsTable.StandingsLists.flatMap { it.ConstructorStandings }
            .onEach { remember(it.Constructor) }

    suspend fun getRoundConstructorStandings(year: Int, round: Int): List<ConstructorStanding> {
        if (year < FIRST_CONSTRUCTORS_SEASON) return emptyList()
        val lists = saved { api.getSeasonConstructorStandings(year, LIMIT, ONLY_SAVED) }
            ?.MRData?.StandingsTable?.StandingsLists
            ?.takeIf { it.firstOrNull()?.round == round.toString() }
            ?: api.getRoundConstructorStandings(year, round, LIMIT).MRData.StandingsTable.StandingsLists
        return lists.flatMap { it.ConstructorStandings }.onEach { remember(it.Constructor) }
    }

    suspend fun getLastRound(): Race =
        api.getLastRoundResults(LIMIT).MRData.RaceTable.Races.first().also { it.Results.forEach(::remember) }

    suspend fun getSeasons(): List<Season> = allPages { offset ->
        val data = api.getSeasons(LIMIT, offset).MRData
        data.total.toInt() to data.SeasonTable.Seasons
    }

    suspend fun getSeasonRaceWeekends(year: Int): List<RaceWeekend> =
        api.getSeasonRaceWeekends(year, LIMIT).MRData.RaceTable.Races

    suspend fun getRaceResults(year: Int, round: Int): List<Result> {
        val lastRace = saved { api.getLastRoundResults(LIMIT, ONLY_SAVED) }?.MRData?.RaceTable?.Races
            ?.takeIf { it.firstOrNull()?.season == year.toString() && it.first().round == round.toString() }
        val races = lastRace ?: api.getRaceResults(year, round, LIMIT).MRData.RaceTable.Races
        return races.flatMap { it.Results }.onEach(::remember)
    }

    suspend fun getQualifyingResults(year: Int, round: Int): List<QualifyingResult> =
        api.getQualifyingResults(year, round, LIMIT).MRData.RaceTable.Races.flatMap { it.QualifyingResults }
            .onEach { remember(it.Driver); remember(it.Constructor) }

    suspend fun getSprintResults(year: Int, round: Int): List<Result> =
        api.getSprintResults(year, round, LIMIT).MRData.RaceTable.Races.flatMap { it.SprintResults }.onEach(::remember)

    /** Practices and both qualifyings by their OpenF1 name, only the ones with results. */
    suspend fun getWeekendSessions(raceDate: LocalDate): Map<String, List<QualifyingResult>> = coroutineScope {
        if (raceDate.year < FIRST_OPENF1_SEASON) return@coroutineScope emptyMap()
        val stale = "max-stale=${maxStaleDays(raceDate, LocalDate.now(ZoneOffset.UTC)) * 24 * 60 * 60}"
        val season = api.getOpenF1Sessions(raceDate.year, stale)
        val race = season.find {
            // Las Vegas 2024 is one day later in UTC
            it.name == "Race" && it.isCancelled != true &&
                LocalDate.parse(it.start.take(10)) in raceDate.minusDays(1)..raceDate.plusDays(1)
        } ?: return@coroutineScope emptyMap()
        val results = async { api.getOpenF1Results(race.meetingKey, stale) }
        val drivers = async { api.getOpenF1Drivers(race.meetingKey, stale) }
        // Only to open the page of each driver
        val seasonDrivers = try {
            getDriverStandings(raceDate.year).map { it.Driver }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        val bySession = results.await().groupBy { it.sessionKey }
        season.filter { it.meetingKey == race.meetingKey && it.name in openF1Sessions && it.sessionKey in bySession }
            .associate { it.name to getSessionResults(bySession.getValue(it.sessionKey), drivers.await(), seasonDrivers) }
    }

    // The API only sorts from oldest to newest, so the total is needed to ask for the last ones
    suspend fun getDriverLastRaces(driverId: String, amount: Int): List<Race> {
        val total = api.getDriverResults(driverId, 1, 0).MRData.total.toInt()
        return api.getDriverResults(driverId, amount, (total - amount).coerceAtLeast(0)).MRData.RaceTable.Races
    }

    suspend fun getDriver(driverId: String): Driver =
        drivers[driverId] ?: api.getDriver(driverId).MRData.DriverTable.Drivers.first().also(::remember)

    suspend fun getConstructor(constructorId: String): Constructor =
        constructors[constructorId]
            ?: api.getConstructor(constructorId).MRData.ConstructorTable.Constructors.first().also(::remember)

    /** A missing photo never blocks a screen, so failures are null. */
    suspend fun getWikipediaThumbnailUrl(title: String): String? = try {
        if (title.isEmpty()) null else api.getWikipediaSummary(title).thumbnail?.source
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun remember(driver: Driver) { drivers[driver.driverId] = driver }

    private fun remember(constructor: Constructor) { constructors[constructor.constructorId] = constructor }

    private fun remember(result: Result) {
        remember(result.Driver)
        remember(result.Constructor)
    }

    private fun remember(standing: DriverStanding) {
        remember(standing.Driver)
        standing.Constructors.forEach(::remember)
    }

    /** For requests with ONLY_SAVED: null if there is no valid copy. */
    private suspend fun <T> saved(request: suspend () -> T): T? = try {
        request()
    } catch (e: HttpException) {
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
