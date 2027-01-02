package com.example.motorsportstats

import com.example.motorsportstats.functions.getTeamLogo
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.apiManager.createApiService
import com.example.motorsportstats.apiManager.createHttpClient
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
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ApiServiceImplTest {
    @get:Rule val folder = TemporaryFolder()
    private val server = MockWebServer()
    private lateinit var api: ApiServiceImpl

    @Before fun start() {
        server.start()
        // Sends the Wikipedia calls to the test server too
        val client = createHttpClient(folder.root).newBuilder().addInterceptor { chain ->
            val url = chain.request().url.newBuilder()
                .scheme("http").host(server.hostName).port(server.port).build()
            chain.proceed(chain.request().newBuilder().url(url).build())
        }.build()
        api = ApiServiceImpl(createApiService(client, server.url("/ergast/f1/").toString()))
    }

    @After fun stop() = server.shutdown()

    private fun enqueue(json: String) = server.enqueue(MockResponse().setBody(json))

    @Test fun `empty standings are an empty list`() = runBlocking {
        enqueue("""{"MRData":{"total":"0","StandingsTable":{"StandingsLists":[]}}}""")
        assertEquals(emptyList<Any>(), api.getDriverStandings(2027))
    }

    @Test fun `before the first race of the year the last round is the one of the year before`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"detail":"Race round not found"}"""))
        enqueue("""{"MRData":{"RaceTable":{"Races":[{"season":"2026","round":"23","Results":[]}]}}}""")
        assertEquals("23", api.getLastRound().round)
        server.takeRequest()
        assertEquals("/ergast/f1/${LocalDate.now(ZoneOffset.UTC).year - 1}/last/results/?limit=100", server.takeRequest().path)
    }

    @Test fun `the last round still fails if the api does`() {
        server.enqueue(MockResponse().setResponseCode(400))
        assertThrows(HttpException::class.java) { runBlocking { api.getLastRound() } }
        assertEquals(1, server.requestCount)
    }

    private fun enqueueSeasonsUntil(year: Int) =
        enqueue("""{"MRData":{"total":"2","SeasonTable":{"Seasons":[{"season":"${year - 1}"},{"season":"$year"}]}}}""")

    @Test fun `a season without a calendar yet is not in the list`() = runBlocking {
        val year = LocalDate.now(ZoneOffset.UTC).year
        enqueueSeasonsUntil(year)
        enqueue("""{"MRData":{"total":"0","RaceTable":{"season":"$year","Races":[]}}}""")
        assertEquals(listOf("${year - 1}"), api.getSeasons().map { it.season })
        assertEquals(2, server.requestCount) // the past ones are not asked
    }

    @Test fun `the new season is in the list as soon as it has a calendar`() = runBlocking {
        val year = LocalDate.now(ZoneOffset.UTC).year
        enqueueSeasonsUntil(year)
        enqueue("""{"MRData":{"total":"1","RaceTable":{"season":"$year","Races":[{"season":"$year","round":"1"}]}}}""")
        assertEquals(listOf("${year - 1}", "$year"), api.getSeasons().map { it.season })
    }

    @Test fun `the list of seasons does not fail with the calendar`() = runBlocking {
        val year = LocalDate.now(ZoneOffset.UTC).year
        enqueueSeasonsUntil(year)
        server.enqueue(MockResponse().setResponseCode(400))
        assertEquals(listOf("${year - 1}", "$year"), api.getSeasons().map { it.season })
    }

    @Test fun `constructors before 1958 do not use the network`() = runBlocking {
        assertEquals(emptyList<Any>(), api.getConstructorStandings(1955))
        assertEquals(emptyList<Any>(), api.getRoundConstructorStandings(1955, 1))
        assertEquals(0, server.requestCount)
    }

    @Test fun `all pages are joined`() = runBlocking {
        enqueue("""{"MRData":{"total":"3","SeasonTable":{"Seasons":[{"season":"1950"},{"season":"1951"}]}}}""")
        enqueue("""{"MRData":{"total":"3","SeasonTable":{"Seasons":[{"season":"1952"}]}}}""")
        assertEquals(listOf("1950", "1951", "1952"), api.getSeasons().map { it.season })
        server.takeRequest()
        assertEquals("/ergast/f1/seasons/?limit=100&offset=2", server.takeRequest().path)
    }

    @Test fun `pages after the first are asked together and keep their order`() = runBlocking {
        val others = CountDownLatch(2)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val offset = request.requestUrl!!.queryParameter("offset")!!.toInt()
                if (offset > 0) {
                    others.countDown()
                    // Asked one by one, the second page would wait for a third that never comes
                    if (!others.await(3, TimeUnit.SECONDS)) return MockResponse().setResponseCode(404)
                }
                val seasons = listOf("1950", "1951", "1952", "1953", "1954").drop(offset).take(2)
                return MockResponse().setBodyDelay(if (offset == 2) 300 else 0, TimeUnit.MILLISECONDS)
                    .setBody("""{"MRData":{"total":"5","SeasonTable":{"Seasons":[${seasons.joinToString { """{"season":"$it"}""" }}]}}}""")
            }
        }
        assertEquals(listOf("1950", "1951", "1952", "1953", "1954"), api.getSeasons().map { it.season })
        assertEquals(3, server.requestCount)
    }

    private fun seasonRace(round: Int, list: String, vararg drivers: String) = """{"season":"2007","round":"$round","$list":[${
        drivers.joinToString { """{"position":"1","positionText":"1","points":"0","Driver":{"driverId":"$it"},"Constructor":{"constructorId":"red"}}""" }
    }]}"""

    @Test fun `a race cut between two pages is whole again`() = runBlocking {
        enqueue("""{"MRData":{"total":"4","RaceTable":{"Races":[${seasonRace(1, "Results", "a", "b")},${seasonRace(2, "Results", "a")}]}}}""")
        enqueue("""{"MRData":{"total":"4","RaceTable":{"Races":[${seasonRace(2, "Results", "b")}]}}}""")
        val results = api.getSeasonResults(2007)
        assertEquals(mapOf(1 to listOf("a", "b"), 2 to listOf("a", "b")), results.mapValues { race -> race.value.map { it.Driver.driverId } })
        assertEquals("/ergast/f1/2007/results/?limit=100&offset=0", server.takeRequest().path)
        assertEquals("/ergast/f1/2007/results/?limit=100&offset=3", server.takeRequest().path) // rows, not races
        assertEquals(2, server.requestCount)
    }

    @Test fun `sprints and qualifyings of a season, and none before 1994`() = runBlocking {
        enqueue("""{"MRData":{"total":"1","RaceTable":{"Races":[${seasonRace(5, "SprintResults", "a")}]}}}""")
        assertEquals(setOf(5), api.getSeasonSprints(2024).keys)
        enqueue("""{"MRData":{"total":"1","RaceTable":{"Races":[${seasonRace(3, "QualifyingResults", "a")}]}}}""")
        assertEquals("a", api.getSeasonQualifying(1994).getValue(3).single().Driver.driverId)
        assertEquals(emptyMap<Int, Any>(), api.getSeasonQualifying(1993))
        assertEquals(2, server.requestCount)
    }

    @Test fun `wikipedia title is not encoded twice`() = runBlocking {
        enqueue("""{"thumbnail":{"source":"photo.jpg","width":1,"height":1}}""")
        assertEquals("photo.jpg", api.getWikipediaThumbnailUrl("Sergio_P%C3%A9rez"))
        assertEquals("/api/rest_v1/page/summary/Sergio_P%C3%A9rez", server.takeRequest().path)
    }

    @Test fun `only a team without a logo of its own asks wikipedia`() = runBlocking {
        assertEquals(getTeamLogo("Team_Lotus"), api.getTeamLogoUrl("http://en.wikipedia.org/wiki/Team_Lotus"))
        assertEquals("", api.getTeamLogoUrl("http://en.wikipedia.org/wiki/Porsche_in_motorsport"))
        assertEquals(0, server.requestCount)
        enqueue("""{"thumbnail":{"source":"ferrari.png","width":1,"height":1}}""")
        assertEquals("ferrari.png", api.getTeamLogoUrl("http://en.wikipedia.org/wiki/Scuderia_Ferrari"))
    }

    @Test fun `a missing photo is null and an api error is an exception`() {
        server.enqueue(MockResponse().setResponseCode(404))
        runBlocking { assertNull(api.getWikipediaThumbnailUrl("Nobody")) }
        server.enqueue(MockResponse().setResponseCode(404))
        assertThrows(HttpException::class.java) { runBlocking { api.getDriver("nobody") } }
    }

    @Test fun `a driver or team already seen in a table is not requested`() = runBlocking {
        val driver = """{"driverId":"norris","familyName":"Norris"}"""
        val team = """{"constructorId":"mclaren","name":"McLaren"}"""
        enqueue("""{"MRData":{"total":"1","StandingsTable":{"StandingsLists":[{"round":"3",
            "DriverStandings":[{"position":"1","Driver":$driver,"Constructors":[$team]}]}]}}}""")
        api.getDriverStandings(2025)
        assertEquals("Norris", api.getDriver("norris").familyName)
        assertEquals("McLaren", api.getConstructor("mclaren").name)
        assertEquals(1, server.requestCount)
        enqueue("""{"MRData":{"DriverTable":{"Drivers":[{"driverId":"senna","familyName":"Senna"}]}}}""")
        repeat(2) { assertEquals("Senna", api.getDriver("senna").familyName) }
        assertEquals(2, server.requestCount)
    }

    @Test fun `the last race reuses what home already has, other races do not`() = runBlocking {
        val year = LocalDate.now().year
        val driver = """{"driverId":"a"}"""
        val team = """{"constructorId":"a"}"""
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                // Each address answers with its own points, to know where the data came from
                val from = request.path!!.removePrefix("/ergast/f1/").substringBefore("/?")
                val result = """{"points":"$from","Driver":$driver,"Constructor":$team}"""
                return MockResponse().setHeader("Cache-Control", "max-age=600").setBody("""{"MRData":{"total":"1",
                    "StandingsTable":{"StandingsLists":[{"season":"$year","round":"23",
                        "DriverStandings":[{"points":"$from","Driver":$driver,"Constructors":[$team]}],
                        "ConstructorStandings":[{"points":"$from","Constructor":$team}]}]},
                    "RaceTable":{"Races":[{"season":"$year","round":"23","Results":[$result]}]}}}""")
            }
        }
        suspend fun points(round: Int) = listOf(
            api.getRaceResults(year, round).single().points,
            api.getRoundDriverStandings(year, round).single().points,
            api.getRoundConstructorStandings(year, round).single().points,
        )
        assertEquals(listOf("$year/23/results", "$year/23/driverStandings", "$year/23/constructorStandings"), points(23))
        api.getLastRound(); api.getDriverStandings(year); api.getConstructorStandings(year)
        assertEquals(6, server.requestCount)
        assertEquals(listOf("current/last/results", "$year/driverStandings", "$year/constructorStandings"), points(23))
        assertEquals(6, server.requestCount)
        assertEquals(listOf("$year/22/results", "$year/22/driverStandings", "$year/22/constructorStandings"), points(22))
    }

    @Test fun `the usual tour takes 15 requests, and none when repeated`() = runBlocking {
        val thisYear = LocalDate.now().year
        val person = """{"driverId":"a","constructorId":"a","url":"x"}"""
        val json = """{"MRData":{"total":"1",
            "SeasonTable":{"Seasons":[{"season":"2025"}]},
            "StandingsTable":{"StandingsLists":[{
                "DriverStandings":[{"position":"1","Driver":$person,"Constructors":[$person]}],
                "ConstructorStandings":[{"position":"1","Constructor":$person}]}]},
            "RaceTable":{"Races":[{"season":"$thisYear","round":"23","Results":[],"QualifyingResults":[]}]}}}"""
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) =
                MockResponse().setBody(json).setHeader("Cache-Control", "max-age=600")
        }
        val past = thisYear - 1

        suspend fun home() {
            api.getLastRound(); api.getDriverStandings(thisYear); api.getConstructorStandings(thisYear)
        }
        suspend fun season() {
            api.getSeasonRaceWeekends(past); api.getDriverStandings(past); api.getConstructorStandings(past)
        }
        suspend fun race(round: Int) {
            api.getSeasonRaceWeekends(past); api.getRaceResults(past, round); api.getQualifyingResults(past, round)
            api.getRoundDriverStandings(past, round); api.getRoundConstructorStandings(past, round)
        }
        suspend fun tour() {
            home(); api.getSeasons(); season(); race(5); season(); race(6); season(); home()
        }
        tour()
        assertEquals(15, server.requestCount)
        tour()
        assertEquals(15, server.requestCount)
    }
}
