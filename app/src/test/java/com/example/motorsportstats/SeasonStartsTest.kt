package com.example.motorsportstats

import java.util.Collections
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.apiManager.createApiService
import com.example.motorsportstats.apiManager.createHttpClient
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.openf1.OpenF1Lap
import com.example.motorsportstats.functions.getSeasonStarts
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

class SeasonStartsTest {
    @get:Rule val folder = TemporaryFolder()
    private val server = MockWebServer()
    private lateinit var api: ApiServiceImpl
    private val asked = Collections.synchronizedList(mutableListOf<String>()) // the requests arrive in many threads
    private var lapsCode = 200

    private fun result(number: Int, grid: String) = Result(
        number = "$number", position = "1", positionText = "1", points = "0", Driver = Driver(driverId = "d$number"),
        Constructor = Constructor(), grid = grid, laps = "", status = "", Time = null, FastestLap = null,
    )

    private fun lap(number: Int, second: Int?) = OpenF1Lap(2, second?.let { "2024-03-02T15:05:$it+00:00" }, number)

    @Test fun `the places are won until the second lap begins`() {
        val starts = getSeasonStarts(
            results = mapOf(1 to listOf(result(1, "1"), result(4, "2"), result(44, "3")), 2 to listOf(result(1, "1"), result(4, "2"))),
            secondLaps = mapOf(1 to listOf(lap(4, 32), lap(44, 30), lap(1, 31)), 2 to listOf(lap(1, 40), lap(4, 41))),
            stopped = emptySet(),
        )
        assertEquals(mapOf("d1" to listOf(-1, 0), "d4" to listOf(-1, 0), "d44" to listOf(2)), starts)
    }

    @Test fun `the pit lane, a retirement in the first lap, a stopped race and one without data do not count`() {
        val cars = listOf(result(1, "1"), result(4, "0"), result(44, "3"), result(63, "4"))
        val laps = listOf(lap(1, 30), lap(4, 33), lap(63, null))
        val starts = getSeasonStarts(mapOf(1 to cars, 2 to cars, 3 to cars), mapOf(1 to laps, 2 to laps), stopped = setOf(2))
        assertEquals(mapOf("d1" to listOf(0)), starts)
    }

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path!!
                asked += path.removePrefix("/v1/")
                return when {
                    "sessions" in path -> MockResponse().setBody("""[
                        {"session_key":10,"meeting_key":1,"session_name":"Race","date_start":"2024-03-02T15:00:00+00:00","is_cancelled":false},
                        {"session_key":15,"meeting_key":2,"session_name":"Sprint","date_start":"2024-03-09T12:00:00+00:00","is_cancelled":false},
                        {"session_key":20,"meeting_key":2,"session_name":"Race","date_start":"2024-03-10T01:00:00+00:00","is_cancelled":false}]""")
                    "laps" in path -> MockResponse().setResponseCode(lapsCode).setBody("""[
                        {"session_key":10,"lap_number":2,"driver_number":1,"date_start":"2024-03-02T15:02:02+00:00"},
                        {"session_key":10,"lap_number":2,"driver_number":4,"date_start":"2024-03-02T15:02:01.500000+00:00"},
                        {"session_key":15,"lap_number":2,"driver_number":1,"date_start":"2024-03-09T12:02:00+00:00"},
                        {"session_key":20,"lap_number":2,"driver_number":1,"date_start":"2024-03-10T01:02:00+00:00"}]""")
                    else -> MockResponse().setResponseCode(404) // no red flags
                }
            }
        }
        server.start()
        val client = createHttpClient(folder.root).newBuilder().addInterceptor { chain ->
            val url = chain.request().url.newBuilder().scheme("http").host(server.hostName).port(server.port).build()
            chain.proceed(chain.request().newBuilder().url(url).build())
        }.build()
        api = ApiServiceImpl(createApiService(client, server.url("/ergast/f1/").toString()))
    }

    @After fun stop() = server.shutdown()

    private val dates = mapOf(1 to LocalDate.of(2024, 3, 2), 2 to LocalDate.of(2024, 3, 9), 3 to LocalDate.of(2024, 3, 24))
    private val results = dates.mapValues { listOf(result(1, "1"), result(4, "2")) }

    @Test fun `a season takes three requests, and none when it is opened again`() = runBlocking {
        repeat(2) { assertEquals(mapOf("d1" to listOf(-1, 0), "d4" to listOf(1)), api.getSeasonStarts(dates, results)) }
        assertEquals(
            setOf("sessions?year=2024", "laps?lap_number=2&session_key%3E=10&session_key%3C=20", "race_control?flag=RED&lap_number=1&session_key%3E=10&session_key%3C=20"),
            asked.toSet()
        )
        // The 404 is not saved, so only that one is asked again
        assertEquals(4, asked.size)
    }

    @Test fun `before 2023 nothing is requested, and a failure is an exception`() {
        runBlocking { assertNull(api.getSeasonStarts(mapOf(1 to LocalDate.of(2022, 3, 20)), results)) }
        assertEquals(emptyList<String>(), asked)
        lapsCode = 400
        assertThrows(HttpException::class.java) { runBlocking { api.getSeasonStarts(dates, results) } }
    }
}
