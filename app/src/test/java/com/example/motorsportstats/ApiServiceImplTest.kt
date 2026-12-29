package com.example.motorsportstats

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

    @Test fun `wikipedia title is not encoded twice`() = runBlocking {
        enqueue("""{"thumbnail":{"source":"photo.jpg","width":1,"height":1}}""")
        assertEquals("photo.jpg", api.getWikipediaThumbnailUrl("Sergio_P%C3%A9rez"))
        assertEquals("/api/rest_v1/page/summary/Sergio_P%C3%A9rez", server.takeRequest().path)
    }

    @Test fun `a missing photo is null and an api error is an exception`() {
        server.enqueue(MockResponse().setResponseCode(404))
        runBlocking { assertNull(api.getWikipediaThumbnailUrl("Nobody")) }
        server.enqueue(MockResponse().setResponseCode(404))
        assertThrows(HttpException::class.java) { runBlocking { api.getDriver("nobody") } }
    }

    @Test fun `the usual tour takes 15 requests, and none when repeated`() = runBlocking {
        val person = """{"driverId":"a","constructorId":"a","url":"x"}"""
        val json = """{"MRData":{"total":"1",
            "SeasonTable":{"Seasons":[{"season":"2025"}]},
            "StandingsTable":{"StandingsLists":[{
                "DriverStandings":[{"position":"1","Driver":$person,"Constructors":[$person]}],
                "ConstructorStandings":[{"position":"1","Constructor":$person}]}]},
            "RaceTable":{"Races":[{"season":"2025","round":"5","Results":[],"QualifyingResults":[]}]}}}"""
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) =
                MockResponse().setBody(json).setHeader("Cache-Control", "max-age=600")
        }
        val thisYear = LocalDate.now().year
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
