package com.example.motorsportstats

import com.example.motorsportstats.data.f1.circuit.TitleRounds
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.apiManager.createApiService
import com.example.motorsportstats.apiManager.createHttpClient
import com.example.motorsportstats.data.f1.race.RaceFact
import com.example.motorsportstats.functions.PlaceChange
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** A season of three races. In the second one Ann wins for the first time and passes Bob. */
class RaceReportRequestsTest {
    @get:Rule val folder = TemporaryFolder()
    private val server = MockWebServer()
    private lateinit var api: ApiServiceImpl
    private var failing = "nothing"
    private var hasResults = true

    private val ann = """{"driverId":"ann","familyName":"Ann","url":"x"}"""
    private val bob = """{"driverId":"bob","familyName":"Bob","url":"x"}"""
    private fun team(id: String) = """{"constructorId":"$id","name":"$id"}"""

    private fun answer(path: String): String {
        val round = Regex("/2024/(\\d)/").find(path)?.groupValues?.get(1)
        val (first, second) = if (round == "1") bob to ann else ann to bob
        fun rows(key: String, a: String, b: String) = """{"positionText":"1","points":"30","$key":$a,"Constructors":[]},{"positionText":"2","points":"25","$key":$b,"Constructors":[]}"""
        val data = when {
            path.startsWith("/v1/") -> return "[]"
            "races" in path -> """"RaceTable":{"Races":[${(1..3).joinToString { """{"season":"2024","round":"$it","raceName":"R$it","date":"2024-03-0$it"}""" }}]}"""
            "driverStandings" in path -> """"StandingsTable":{"StandingsLists":[{"DriverStandings":[${rows("Driver", first, second)}]}]}"""
            "constructorStandings" in path -> """"StandingsTable":{"StandingsLists":[{"ConstructorStandings":[${rows("Constructor", team("red"), team("blue"))}]}]}"""
            "drivers/ann/results" in path -> """"RaceTable":{"Races":[]}"""
            !hasResults -> """"RaceTable":{"Races":[]}"""
            else -> """"RaceTable":{"Races":[{"season":"2024","round":"2","Results":[
                {"position":"1","positionText":"1","grid":"2","laps":"9","points":"25","Driver":$ann,"Constructor":${team("red")}},
                {"position":"2","positionText":"2","grid":"1","laps":"9","points":"18","Driver":$bob,"Constructor":${team("blue")}}]}]}"""
        }
        return """{"MRData":{"total":"0",$data}}"""
    }

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) =
                if (failing in request.path!!) MockResponse().setResponseCode(500)
                else MockResponse().setBody(answer(request.path!!)).setHeader("Cache-Control", "max-age=600")
        }
        server.start()
        val client = createHttpClient(folder.root).newBuilder().addInterceptor { chain ->
            val url = chain.request().url.newBuilder().scheme("http").host(server.hostName).port(server.port).build()
            chain.proceed(chain.request().newBuilder().url(url).build())
        }.build()
        api = ApiServiceImpl(createApiService(client, server.url("/ergast/f1/").toString()))
    }

    @After fun stop() = server.shutdown()

    @Test fun `it takes eight requests without the laps, and none when repeated`() = runBlocking {
        val report = api.getRaceReport(2024, 2)!!
        assertEquals(RaceFact.FirstWin("Ann") to listOf(RaceFact.NewLeader("Ann")), report.headline to report.others)
        assertTrue(report.isComplete)
        assertEquals(listOf(PlaceChange("Ann", 2, 1), PlaceChange("Bob", 1, 2)), report.drivers!!.moves)
        assertEquals(8, server.requestCount)
        assertEquals(report, api.getRaceReport(2024, 2))
        assertEquals(8, server.requestCount)
    }

    @Test fun `it can know where each title was decided`() = runBlocking {
        val report = api.getRaceReport(2024, 2, TitleRounds(drivers = 2, teams = 3))!!
        assertEquals(RaceFact.Champion("Ann"), report.headline)
        assertEquals(true to false, report.drivers!!.isDecided to report.teams!!.isDecided)
    }

    @Test fun `a failure of one championship leaves the rest`() = runBlocking {
        failing = "driverStandings"
        val report = api.getRaceReport(2024, 2)!!
        assertNull(report.drivers)
        assertNotNull(report.teams)
        assertEquals(RaceFact.FirstWin("Ann"), report.headline)
        assertFalse(report.isComplete)

        // Asked again, only what failed is requested
        failing = "nothing"
        val before = server.requestCount
        assertTrue(api.getRaceReport(2024, 2)!!.let { it.isComplete && it.drivers != null })
        assertEquals(2, server.requestCount - before)
    }

    @Test fun `without the wins it is not known if it is the first one`() = runBlocking {
        failing = "drivers/ann"
        assertEquals(RaceFact.NewLeader("Ann"), api.getRaceReport(2024, 2)!!.headline)
    }

    @Test fun `without the table before, nothing is said about the championship`() = runBlocking {
        failing = "2024/1/"
        api.getRaceReport(2024, 2)!!.let { assertNull(it.drivers); assertNull(it.teams) }
    }

    @Test fun `a race without results has no report`() = runBlocking {
        hasResults = false
        assertNull(api.getRaceReport(2024, 2))
    }
}
