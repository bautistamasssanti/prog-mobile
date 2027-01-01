package com.example.motorsportstats

import java.util.Collections
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.apiManager.createApiService
import com.example.motorsportstats.apiManager.createHttpClient
import com.example.motorsportstats.apiManager.maxStaleDays
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.functions.fillMissingTimes
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException
import java.time.LocalDate

class WeekendSessionsTest {
    @get:Rule val folder = TemporaryFolder()
    private val server = MockWebServer()
    private lateinit var api: ApiServiceImpl
    private val asked = Collections.synchronizedList(mutableListOf<String>()) // the requests arrive in many threads
    private var broken = ""
    private var brokenCode = 404
    private var laps = "[]"

    private val sessions = """[
        {"session_key":1,"meeting_key":10,"session_name":"Race","date_start":"2024-11-17T06:00:00+00:00","is_cancelled":true},
        {"session_key":2,"meeting_key":20,"session_name":"Practice 1","date_start":"2024-11-22T02:30:00+00:00","is_cancelled":false},
        {"session_key":3,"meeting_key":20,"session_name":"Sprint Qualifying","date_start":"2024-11-22T06:00:00+00:00","is_cancelled":false},
        {"session_key":5,"meeting_key":20,"session_name":"Qualifying","date_start":"2024-11-23T06:00:00+00:00","is_cancelled":false},
        {"session_key":4,"meeting_key":20,"session_name":"Race","date_start":"2024-11-24T06:00:00+00:00","is_cancelled":false}]"""
    private val results = """[
        {"session_key":2,"driver_number":50,"position":null,"duration":null},
        {"session_key":2,"driver_number":44,"position":2,"duration":59.9},
        {"session_key":2,"driver_number":1,"position":1,"duration":87.128},
        {"session_key":3,"driver_number":1,"position":1,"duration":[87.858,87.384,86.482]},
        {"session_key":3,"driver_number":44,"position":2,"duration":[89.825,null,null]},
        {"session_key":5,"driver_number":1,"position":1,"duration":[86.87,86.643,86.204]},
        {"session_key":4,"driver_number":1,"position":1,"duration":5331.587}]"""
    private fun driver(session: Int, number: Int, code: String, name: String, team: String) =
        """{"session_key":$session,"driver_number":$number,"name_acronym":"$code","last_name":"$name","team_name":"$team"}"""
    private val drivers = listOf(
        driver(2, 1, "VER", "Verstappen", "Red Bull Racing"), driver(2, 44, "HAM", "Hamilton", "Mercedes"),
        driver(2, 50, "HIR", "Hirakawa", "McLaren"),
        driver(3, 1, "VER", "Verstappen", "Red Bull Racing"), driver(3, 44, "HAM", "Hamilton", "Mercedes"),
    ).toString()
    private val standings = """{"MRData":{"total":"2","StandingsTable":{"StandingsLists":[{"round":"24","DriverStandings":[
        {"Driver":{"driverId":"max_verstappen","code":"VER","familyName":"Verstappen"},"Constructors":[]},
        {"Driver":{"driverId":"hamilton","code":"HAM","familyName":"Hamilton"},"Constructors":[]}]}]}}}"""

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path!!
                asked += path
                if (broken.isNotEmpty() && broken in path) return MockResponse().setResponseCode(brokenCode)
                return MockResponse().setBody(when {
                    "/v1/sessions" in path -> sessions
                    "/v1/session_result" in path -> results
                    "/v1/drivers" in path -> drivers
                    "/v1/stints" in path -> """[{"driver_number":1,"stint_number":1,"lap_start":1,"lap_end":50,"compound":"HARD"}]"""
                    "/v1/pit" in path || "/v1/race_control" in path || "/v1/weather" in path ||
                        "/v1/position" in path || "/v1/overtakes" in path || "/v1/location" in path -> "[]"
                    "/v1/laps" in path -> laps
                    else -> standings
                })
            }
        }
        server.start()
        val client = createHttpClient(folder.root).newBuilder().addInterceptor { chain ->
            val url = chain.request().url.newBuilder()
                .scheme("http").host(server.hostName).port(server.port).build()
            chain.proceed(chain.request().newBuilder().url(url).build())
        }.build()
        api = ApiServiceImpl(createApiService(client, server.url("/ergast/f1/").toString()))
    }

    @After fun stop() = server.shutdown()

    @Test fun `the weekend is found even if its date moves in UTC`() = runBlocking {
        val weekend = api.getWeekendSessions(LocalDate.of(2024, 11, 23))
        assertEquals(setOf("Practice 1", "Sprint Qualifying", "Qualifying"), weekend.keys)
        assertEquals(listOf("/v1/session_result?meeting_key=20"), asked.filter { "session_result" in it })
    }

    @Test fun `a cancelled race or a date without race has no sessions`() = runBlocking {
        assertEquals(emptyMap<Any, Any>(), api.getWeekendSessions(LocalDate.of(2024, 11, 17)))
        assertEquals(emptyMap<Any, Any>(), api.getWeekendSessions(LocalDate.of(2024, 7, 7)))
    }

    @Test fun `a practice has one time per driver, sorted, and reserves have no page`() = runBlocking {
        val practice = api.getWeekendSessions(LocalDate.of(2024, 11, 23)).getValue("Practice 1")
        assertEquals(listOf("1", "2", ""), practice.map { it.position })
        assertEquals(listOf("1:27.128", "0:59.900", ""), practice.map { it.Q1 })
        assertEquals(listOf("max_verstappen", "hamilton", ""), practice.map { it.Driver.driverId })
        assertEquals("Hirakawa" to "McLaren", practice.last().let { it.Driver.familyName to it.Constructor.name })
        assertNull(practice.first().Q2)
    }

    @Test fun `sprint qualifying has three times`() = runBlocking {
        val sprint = api.getWeekendSessions(LocalDate.of(2024, 11, 23)).getValue("Sprint Qualifying")
        assertEquals(listOf("1:27.858", "1:27.384", "1:26.482"), sprint.first().let { listOf(it.Q1, it.Q2, it.Q3) })
        assertEquals(listOf("1:29.825", null, null), sprint.last().let { listOf(it.Q1, it.Q2, it.Q3) })
    }

    @Test fun `missing qualifying times are taken from the other api, the rest stays`() {
        fun row(number: String, q1: String, q2: String? = null, team: String = "Jolpica") =
            QualifyingResult(number = number, position = number, Constructor = Constructor(name = team), Q1 = q1, Q2 = q2)
        val other = listOf(row("1", "1:26.870", "1:26.643", "OpenF1"), row("2", "1:27.000", null, "OpenF1"))

        assertEquals(
            listOf(row("1", "1:26.870", "1:26.643"), row("2", "1:30.000"), row("3", "")),
            fillMissingTimes(listOf(row("1", "", ""), row("2", "1:30.000"), row("3", "")), other)
        )
        assertEquals(other, fillMissingTimes(emptyList(), other))
        assertEquals(listOf(row("1", "", "")), fillMissingTimes(listOf(row("1", "", "")), emptyList()))
    }

    @Test fun `before 2023 nothing is requested`() = runBlocking {
        assertEquals(emptyMap<Any, Any>(), api.getWeekendSessions(LocalDate.of(2022, 11, 20)))
        assertEquals(emptyList<String>(), asked)
    }

    @Test fun `without standings the results are still there, without pages`() = runBlocking {
        broken = "driverStandings"
        val practice = api.getWeekendSessions(LocalDate.of(2024, 11, 23)).getValue("Practice 1")
        assertEquals("" to "Verstappen", practice.first().Driver.let { it.driverId to it.familyName })
    }

    @Test fun `an old race opened again takes no requests`() = runBlocking {
        repeat(2) { api.getWeekendSessions(LocalDate.of(2024, 11, 23)) }
        assertEquals(4, asked.size)
    }

    private val winner = Result("1", "1", "1", "25", Driver(), Constructor(), "1", "50", "", null, null)

    @Test fun `the story of a race takes six requests, and none when it is opened again`() = runBlocking {
        repeat(2) { assertEquals(50, api.getRaceStory(LocalDate.of(2024, 11, 23), listOf(winner))!!.laps) }
        assertEquals(
            setOf("sessions?year=2024", "stints?session_key=4", "pit?session_key=4", "race_control?session_key=4",
                "weather?session_key=4", "laps?session_key=4&driver_number=1"),
            asked.map { it.removePrefix("/v1/") }.toSet()
        )
        assertEquals(6, asked.size)
    }

    @Test fun `the story needs the tyres, but not the rest`() = runBlocking {
        broken = "stints" // first, or its copy would be saved
        assertThrows(HttpException::class.java) {
            runBlocking { api.getRaceStory(LocalDate.of(2024, 11, 23), listOf(winner)) }
        }
        broken = "weather"
        assertEquals(1, api.getRaceStory(LocalDate.of(2024, 11, 23), listOf(winner))!!.drivers.size)
        asked.clear()
        assertNull(api.getRaceStory(LocalDate.of(2022, 11, 20), listOf(winner)))
        assertEquals(emptyList<String>(), asked)
    }

    private fun lap(number: Int, start: String) =
        """{"driver_number":1,"lap_number":$number,"date_start":"$start","lap_duration":90.5,"duration_sector_1":30,"duration_sector_2":30,"duration_sector_3":30.5,"is_pit_out_lap":false}"""

    @Test fun `the race map asks for one lap of the car, in UTC`() = runBlocking {
        laps = "[" + lap(1, "2024-11-24T03:05:10.700000-03:00") + "]"
        repeat(2) { assertEquals(1, api.getRaceMap(LocalDate.of(2024, 11, 23), listOf(winner.copy(laps = "1")))!!.laps) }
        assertEquals(
            setOf("laps?session_key=4", "position?session_key=4", "overtakes?session_key=4", "drivers?meeting_key=20",
                "location?session_key=4&driver_number=1&date%3E=2024-11-24T06%3A05%3A10&date%3C=2024-11-24T06%3A06%3A42"),
            asked.map { it.removePrefix("/v1/") }.toSet() -
                setOf("sessions?year=2024", "stints?session_key=4", "pit?session_key=4", "race_control?session_key=4",
                    "weather?session_key=4", "laps?session_key=4&driver_number=1")
        )
        assertEquals(11, asked.size) // the second time it takes none
    }

    @Test fun `the race map is null without laps`() = runBlocking {
        assertNull(api.getRaceMap(LocalDate.of(2024, 11, 23), listOf(winner)))
    }

    @Test fun `the race map works without data that does not exist, but not if a request fails`() = runBlocking {
        val race = LocalDate.of(2024, 11, 23)
        laps = "[" + lap(1, "2024-11-24T06:05:10+00:00") + "]"
        broken = "overtakes"
        brokenCode = 500
        assertThrows(HttpException::class.java) { runBlocking { api.getRaceMap(race, listOf(winner)) } }
        brokenCode = 404
        assertEquals(0, api.getRaceMap(race, listOf(winner))!!.overtakes.size)
    }

    @Test fun `the analysis only adds the laps of the qualifying, and works without them`() = runBlocking {
        val race = LocalDate.of(2024, 11, 23)
        val qualifying = listOf(QualifyingResult("1", "1", winner.Driver, winner.Constructor, "1:30.500"))
        laps = "[" + lap(1, "2024-11-24T06:05:10+00:00") + "]"
        val results = listOf(winner.copy(laps = "1"))
        api.getRaceMap(race, results)
        asked.clear()
        broken = "laps?session_key=5"
        assertEquals(0, api.getRaceAnalysis(race, results, qualifying)!!.qualifying.size)
        broken = ""
        assertEquals(listOf(30.0, 30.0, 30.5), api.getRaceAnalysis(race, results, qualifying)!!.qualifying.single().sectors)
        assertEquals(listOf("/v1/laps?session_key=5", "/v1/laps?session_key=5"), asked)
    }

    @Test fun `the analysis takes the qualifying times that the F1 API lacks from the other one`() = runBlocking {
        laps = "[" + lap(1, "2024-11-24T06:05:10+00:00").replace("90.5", "86.204") + "]"
        val qualifying = listOf(QualifyingResult("1", "1", winner.Driver, winner.Constructor, Q1 = "", Q2 = "", Q3 = ""))
        val lap = api.getRaceAnalysis(LocalDate.of(2024, 11, 23), listOf(winner.copy(laps = "1")), qualifying)!!.qualifying.single()
        assertEquals("Q3", lap.part)
        assertEquals(86.204, lap.seconds, 1e-9)
    }

    @Test fun `a copy saved during the weekend is never used as the final one`() {
        val race = LocalDate.of(2026, 12, 6)
        fun days(today: LocalDate) = maxStaleDays(race, today)
        assertEquals(0, days(LocalDate.of(2026, 12, 4)))
        assertEquals(0, days(LocalDate.of(2026, 12, 9)))
        assertEquals(1, days(LocalDate.of(2026, 12, 10)))
        assertEquals(30, days(LocalDate.of(2027, 6, 1)))
    }
}
