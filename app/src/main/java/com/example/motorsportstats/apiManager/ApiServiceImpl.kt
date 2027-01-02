package com.example.motorsportstats.apiManager

import com.example.motorsportstats.functions.getTeamLogo
import com.example.motorsportstats.functions.getUrlEnd
import com.example.motorsportstats.data.f1.circuit.TitleRounds
import com.example.motorsportstats.functions.lapSeconds
import com.example.motorsportstats.data.f1.circuit.LoadedCircuit
import com.example.motorsportstats.data.f1.circuit.Lap
import com.example.motorsportstats.data.f1.circuit.CircuitWin
import com.example.motorsportstats.data.f1.circuit.CircuitRace
import com.example.motorsportstats.data.f1.circuit.CircuitHistory
import com.example.motorsportstats.functions.shortNames
import com.example.motorsportstats.functions.getRaceReport
import com.example.motorsportstats.functions.getChampionshipChange
import com.example.motorsportstats.functions.Ranked
import com.example.motorsportstats.functions.ChampionshipChange
import com.example.motorsportstats.data.f1.race.RaceReport
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.Season
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.data.f1.race.RaceMap
import com.example.motorsportstats.data.f1.race.RaceStory
import com.example.motorsportstats.data.openf1.OpenF1Session
import com.example.motorsportstats.functions.fastestLap
import com.example.motorsportstats.functions.fillMissingTimes
import com.example.motorsportstats.functions.getRaceAnalysis
import com.example.motorsportstats.functions.getRaceMap
import com.example.motorsportstats.functions.getRaceStory
import com.example.motorsportstats.functions.getSeasonStarts
import com.example.motorsportstats.functions.getSessionResults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import retrofit2.HttpException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

private const val LIMIT = 100 // max page size of the API
const val FIRST_CONSTRUCTORS_SEASON = 1958
private const val FIRST_QUALIFYING_SEASON = 1994
private const val ONLY_SAVED = "only-if-cached"
const val FIRST_OPENF1_SEASON = 2023
private val openF1Date = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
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

    /** From January 1st until the first race of the year the API answers 404, so it is the last one of the year before. */
    suspend fun getLastRound(): Race {
        val response = try {
            api.getLastRoundResults(LIMIT)
        } catch (e: HttpException) {
            if (e.code() != 404) throw e
            api.getLastRoundResultsOf(LocalDate.now(ZoneOffset.UTC).year - 1, LIMIT)
        }
        return response.MRData.RaceTable.Races.first().also { it.Results.forEach(::remember) }
    }

    /** The API lists the new season before its calendar, and until then there is nothing to show. */
    suspend fun getSeasons(): List<Season> = allPages { offset ->
        val data = api.getSeasons(LIMIT, offset).MRData
        data.total.toInt() to data.SeasonTable.Seasons
    }.dropLastWhile {
        val year = it.season.toInt()
        year >= LocalDate.now(ZoneOffset.UTC).year && orNull { getSeasonRaceWeekends(year) }?.isEmpty() == true
    }

    suspend fun getSeasonRaceWeekends(year: Int): List<RaceWeekend> =
        api.getSeasonRaceWeekends(year, LIMIT).MRData.RaceTable.Races

    /** The saved calendar can be a day old, this one is not. */
    suspend fun getFreshCalendar(year: Int): List<RaceWeekend> =
        api.getSeasonRaceWeekends(year, LIMIT, "no-cache").MRData.RaceTable.Races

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

    /** By round. The pages are cut by rows, so a race can come in two of them. */
    suspend fun getSeasonResults(year: Int): Map<Int, List<Result>> = allPages { offset ->
        val data = api.getSeasonResults(year, LIMIT, offset).MRData
        data.total.toInt() to data.RaceTable.Races.flatMap { race -> race.Results.map { race.round.toInt() to it } }
    }.byRound()

    suspend fun getSeasonSprints(year: Int): Map<Int, List<Result>> = allPages { offset ->
        val data = api.getSeasonSprints(year, LIMIT, offset).MRData
        data.total.toInt() to data.RaceTable.Races.flatMap { race -> race.SprintResults.map { race.round.toInt() to it } }
    }.byRound()

    suspend fun getSeasonQualifying(year: Int): Map<Int, List<QualifyingResult>> =
        if (year < FIRST_QUALIFYING_SEASON) emptyMap()
        else allPages { offset ->
            val data = api.getSeasonQualifying(year, LIMIT, offset).MRData
            data.total.toInt() to data.RaceTable.Races.flatMap { race -> race.QualifyingResults.map { race.round.toInt() to it } }
        }.byRound()

    private fun <T> List<Pair<Int, T>>.byRound(): Map<Int, List<T>> = groupBy({ it.first }, { it.second })

    /** Practices and both qualifyings by their OpenF1 name, only the ones with results. */
    suspend fun getWeekendSessions(raceDate: LocalDate): Map<String, List<QualifyingResult>> = coroutineScope {
        if (raceDate.year < FIRST_OPENF1_SEASON) return@coroutineScope emptyMap()
        val stale = staleHeader(raceDate)
        val season = api.getOpenF1Sessions(raceDate.year, stale)
        val race = season.findRace(raceDate) ?: return@coroutineScope emptyMap()
        val results = async { api.getOpenF1Results(race.meetingKey, stale) }
        val drivers = async { api.getOpenF1Drivers(race.meetingKey, stale) }
        // Only to open the page of each driver
        val seasonDrivers = orEmpty { getDriverStandings(raceDate.year).map { it.Driver } }
        val bySession = results.await().groupBy { it.sessionKey }
        season.filter { it.meetingKey == race.meetingKey && it.name in openF1Sessions && it.sessionKey in bySession }
            .associate { it.name to getSessionResults(bySession.getValue(it.sessionKey), drivers.await(), seasonDrivers) }
    }

    /** Tyres, stops, flags and weather. Null if OpenF1 does not have the tyres of that race. */
    suspend fun getRaceStory(raceDate: LocalDate, results: List<Result>): RaceStory? = coroutineScope {
        if (raceDate.year < FIRST_OPENF1_SEASON || results.isEmpty()) return@coroutineScope null
        val stale = staleHeader(raceDate)
        val race = api.getOpenF1Sessions(raceDate.year, stale).findRace(raceDate)?.sessionKey
            ?: return@coroutineScope null
        val stints = async { api.getOpenF1Stints(race, stale) }
        // Some races lack one of these, like the stops of Australia 2023
        val pits = async { orEmpty { api.getOpenF1Pits(race, stale) } }
        val messages = async { orEmpty { api.getOpenF1Messages(race, stale) } }
        val weather = async { orEmpty { api.getOpenF1Weather(race, stale) } }
        val laps = async { orEmpty { api.getOpenF1Laps(race, results.first().number, stale) } }
        getRaceStory(results, stints.await(), pits.await(), messages.await(), weather.await(), laps.await())
    }

    /** The race to be played, or null without its laps. If a request fails it throws, so the user can try again. */
    suspend fun getRaceMap(raceDate: LocalDate, results: List<Result>): RaceMap? = coroutineScope {
        val story = getRaceStory(raceDate, results) ?: return@coroutineScope null
        val stale = staleHeader(raceDate)
        val race = api.getOpenF1Sessions(raceDate.year, stale).findRace(raceDate) ?: return@coroutineScope null
        val key = race.sessionKey
        val laps = async { ifExists { api.getOpenF1Laps(key, null, stale) } }
        val positions = async { ifExists { api.getOpenF1Positions(key, stale) } }
        val overtakes = async { ifExists { api.getOpenF1Overtakes(key, stale) } }
        val pits = async { ifExists { api.getOpenF1Pits(key, stale) } }
        val messages = async { ifExists { api.getOpenF1Messages(key, stale) } }
        val drivers = async { ifExists { api.getOpenF1Drivers(race.meetingKey, stale) } }
        val location = fastestLap(laps.await())?.let { lap ->
            val start = OffsetDateTime.parse(lap.start).withOffsetSameInstant(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS)
            val end = start.plusSeconds(lap.duration!!.toLong() + 2)
            ifExists { api.getOpenF1Location(key, lap.driverNumber, start.format(openF1Date), end.format(openF1Date), stale) }
        }.orEmpty()
        getRaceMap(
            story, results, laps.await(), positions.await(), overtakes.await(), pits.await(), messages.await(),
            drivers.await().filter { it.sessionKey == key }, location
        )
    }

    /** The numbers of the race, or null without its laps. If a request fails it throws, except the one of the qualifying. */
    suspend fun getRaceAnalysis(raceDate: LocalDate, results: List<Result>, qualifying: List<QualifyingResult>): RaceAnalysis? = coroutineScope {
        val story = getRaceStory(raceDate, results) ?: return@coroutineScope null
        val stale = staleHeader(raceDate)
        val season = api.getOpenF1Sessions(raceDate.year, stale)
        val race = season.findRace(raceDate) ?: return@coroutineScope null
        val laps = async { ifExists { api.getOpenF1Laps(race.sessionKey, null, stale) } }
        val pits = async { ifExists { api.getOpenF1Pits(race.sessionKey, stale) } }
        val drivers = async { ifExists { api.getOpenF1Drivers(race.meetingKey, stale) } }
        val qualifyingLaps = season.find { it.meetingKey == race.meetingKey && it.name == "Qualifying" }
            ?.let { orEmpty { api.getOpenF1Laps(it.sessionKey, null, stale) } }.orEmpty()
        val official = if (qualifying.isNotEmpty() && qualifying.none { it.Q1.isEmpty() }) qualifying
        else fillMissingTimes(qualifying, orEmpty { getWeekendSessions(raceDate)["Qualifying"].orEmpty() })
        getRaceAnalysis(
            story, results, laps.await(), pits.await(), drivers.await().filter { it.sessionKey == race.sessionKey }, official, qualifyingLaps
        )
    }

    /** The places each driver won in the first lap of each race, with the [dates] and [results] by round. Null before OpenF1. */
    suspend fun getSeasonStarts(dates: Map<Int, LocalDate>, results: Map<Int, List<Result>>): Map<String, List<Int>>? = coroutineScope {
        val last = dates.values.maxOrNull()?.takeIf { it.year >= FIRST_OPENF1_SEASON } ?: return@coroutineScope null
        val stale = staleHeader(last)
        val season = api.getOpenF1Sessions(last.year, stale)
        val rounds = dates.entries.mapNotNull { (round, date) -> season.findRace(date)?.let { it.sessionKey to round } }.toMap()
        if (rounds.isEmpty()) return@coroutineScope emptyMap()
        val (from, to) = rounds.keys.min() to rounds.keys.max()
        val laps = async { ifExists { api.getOpenF1SeasonLaps(2, from, to, stale) } }
        val flags = async { ifExists { api.getOpenF1SeasonFlags("RED", 1, from, to, stale) } }
        getSeasonStarts(
            results = results,
            secondLaps = laps.await().filter { it.sessionKey in rounds }.groupBy { rounds.getValue(it.sessionKey) },
            stopped = flags.await().mapNotNull { rounds[it.sessionKey] }.toSet(),
        )
    }

    /** Null without results. If any of the other requests fails, the report only tells less. */
    suspend fun getRaceReport(season: Int, round: Int, titles: TitleRounds = TitleRounds()): RaceReport? = coroutineScope {
        val calendar = getSeasonRaceWeekends(season)
        val weekend = calendar.first { it.round == "$round" }
        val results = getRaceResults(season, round).ifEmpty { return@coroutineScope null }
        val date = LocalDate.parse(weekend.date)
        val left = calendar.filter { it.round.toInt() > round }

        var isComplete = true
        suspend fun <T> part(request: suspend () -> T): T? = orNull(onFailure = { isComplete = false }, request)
        suspend fun getChange(isTeams: Boolean, table: suspend (round: Int) -> List<Ranked>): ChampionshipChange? = part {
            val before = if (round > 1) table(round - 1) else emptyList()
            getChampionshipChange(
                before, table(round), season, isTeams, left.size, left.count { it.Sprint != null }, hadSprint = weekend.Sprint != null,
                toTitle = (if (isTeams) titles.teams else titles.drivers)?.minus(round),
            )
        }
        val drivers = async {
            getChange(isTeams = false) { getRoundDriverStandings(season, it).ranked() }
        }
        val teams = async {
            getChange(isTeams = true) { getRoundConstructorStandings(season, it).ranked() }
        }
        val wins = async { part { getWins(results.first().Driver.driverId) } }
        // One after the other, because the map asks for the same data and finds it saved
        val story = part { getRaceStory(date, results) }
        val map = if (story == null) null else part { getRaceMap(date, results) }
        getRaceReport(weekend, results, map, story?.rain.orEmpty(), wins.await(), drivers.await(), teams.await())?.copy(isComplete = isComplete)
    }

    @JvmName("rankedDrivers")
    private fun List<DriverStanding>.ranked(): List<Ranked> {
        val names = map { it.Driver }.shortNames()
        return mapNotNull { Ranked(it.Driver.driverId, names.getValue(it.Driver.driverId), it.positionText.toIntOrNull() ?: return@mapNotNull null, it.points.toDouble()) }
    }

    @JvmName("rankedTeams")
    private fun List<ConstructorStanding>.ranked(): List<Ranked> =
        mapNotNull { Ranked(it.Constructor.constructorId, it.Constructor.name, it.positionText.toIntOrNull() ?: return@mapNotNull null, it.points.toDouble()) }

    private suspend fun getWins(driverId: String): List<LocalDate> = allPages { offset ->
        val data = api.getDriverWins(driverId, LIMIT, offset).MRData
        data.total.toInt() to data.RaceTable.Races.map { LocalDate.parse(it.date) }
    }

    /** The winners of a circuit, and the laps of the races that are not in [history] yet. */
    suspend fun getCircuit(circuitId: String, history: CircuitHistory?): LoadedCircuit = coroutineScope {
        var isComplete = true
        suspend fun <T> part(request: suspend () -> List<T>): List<T> = orNull(onFailure = { isComplete = false }, request).orEmpty()
        suspend fun results(which: String) = allPages { offset ->
            val data = api.getCircuitResults(circuitId, which, LIMIT, offset).MRData
            data.total.toInt() to data.RaceTable.Races.flatMap { race -> race.Results.map { race to it } }
        }
        val seconds = async { part { results("results/2") }.associate { (race, result) -> race.date to gapMillis(result) } }
        val won = part { results("results/1") }
        val newest = history?.races?.lastOrNull()?.run { season * 100 + round } ?: 0
        val km = history?.races?.lastOrNull()?.km ?: 0.0
        val newer = won.map { it.first }.distinctBy { it.date }.filter { it.season.toInt() * 100 + it.round.toInt() > newest }

        val poles = async {
            if (newer.isEmpty()) emptyMap() else part {
                allPages { offset ->
                    val data = api.getCircuitPoles(circuitId, LIMIT, offset).MRData
                    data.total.toInt() to data.RaceTable.Races.flatMap { race -> race.QualifyingResults.map { race.date to it } }
                }
            }.toMap()
        }
        val fastest = if (newer.isEmpty()) emptyMap() else part { results("fastest/1/results") }
            .associate { (race, result) -> race.date to lap(result.Driver, result.Constructor, result.FastestLap?.Time?.time) }
        LoadedCircuit(
            circuit = newer.lastOrNull()?.Circuit,
            newer = newer.map { race ->
                // The pole is the last lap that counted, even if an earlier one was better
                val times = poles.await()[race.date]?.run { listOf(Q3, Q2, Q1).filter { !it.isNullOrEmpty() }.map { lap(Driver, Constructor, it) } }.orEmpty()
                val (pole, best) = times.firstOrNull() to times.filterNotNull().minByOrNull { it.millis }
                CircuitRace(race.season.toInt(), race.round.toInt(), km, pole, best.takeIf { it != pole }, fastest[race.date])
            },
            wins = won.groupBy({ it.first.date }).values.map { same ->
                val race = same.first().first
                CircuitWin(race.season.toInt(), race.round.toInt(), same.map { it.second }, seconds.await()[race.date])
            },
            isComplete = isComplete, // after all the parts
        )
    }

    /** Null if it was lapped. */
    private fun gapMillis(second: Result): Long? =
        second.Time?.time?.takeIf { it.startsWith("+") }?.let { lapSeconds(it.drop(1)) }?.let { Math.round(it * 1000) }

    private fun lap(driver: Driver, team: Constructor, time: String?): Lap? =
        time?.let(::lapSeconds)?.let { Lap(Math.round(it * 1000), driver.familyName, team.name) }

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
    suspend fun getWikipediaThumbnailUrl(title: String): String? =
        orNull { if (title.isEmpty()) null else api.getWikipediaSummary(title).thumbnail?.source }

    /** [url] is the Wikipedia page of the team. */
    suspend fun getTeamLogoUrl(url: String): String? = getUrlEnd(url).let { getTeamLogo(it) ?: getWikipediaThumbnailUrl(it) }

    private fun staleHeader(raceDate: LocalDate) =
        "max-stale=${maxStaleDays(raceDate, LocalDate.now(ZoneOffset.UTC)) * 24 * 60 * 60}"

    private fun List<OpenF1Session>.findRace(raceDate: LocalDate) = find {
        // Las Vegas 2024 is one day later in UTC
        it.name == "Race" && it.isCancelled != true &&
            LocalDate.parse(it.start.take(10)) in raceDate.minusDays(1)..raceDate.plusDays(1)
    }

    /** OpenF1 answers 404 when it does not have the data. */
    private suspend fun <T> ifExists(request: suspend () -> List<T>): List<T> = try {
        request()
    } catch (e: HttpException) {
        if (e.code() == 404) emptyList() else throw e
    }

    /** For data that can be missing without hiding the rest. */
    private suspend fun <T> orNull(onFailure: () -> Unit = {}, request: suspend () -> T): T? = try {
        request()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onFailure()
        null
    }

    private suspend fun <T> orEmpty(request: suspend () -> List<T>): List<T> = orNull(request = request).orEmpty()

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

    /** The first page says how many rows there are, the rest are asked together. */
    private suspend fun <T> allPages(fetch: suspend (offset: Int) -> Pair<Int, List<T>>): List<T> = coroutineScope {
        val (total, first) = fetch(0)
        if (first.isEmpty()) return@coroutineScope first
        val rest = (first.size until total step first.size).map { offset -> async { fetch(offset).second } }
        first + rest.awaitAll().flatten()
    }
}
