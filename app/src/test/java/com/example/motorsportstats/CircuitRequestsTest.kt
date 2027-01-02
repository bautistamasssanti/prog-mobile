package com.example.motorsportstats

import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.apiManager.createApiService
import com.example.motorsportstats.apiManager.createHttpClient
import com.example.motorsportstats.data.f1.circuit.CircuitHistory
import com.example.motorsportstats.data.f1.circuit.CircuitRace
import com.example.motorsportstats.data.f1.circuit.Lap
import com.example.motorsportstats.functions.getCircuitStats
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** A circuit with a race in 2025, where two drivers shared the car, and another in 2026. */
class CircuitRequestsTest {
    @get:Rule val folder = TemporaryFolder()
    private val server = MockWebServer()
    private lateinit var api: ApiServiceImpl
    private var failing = "nothing"

    private val old = CircuitRace(2025, 16, 5.0, Lap(80_000, "Ann", "Red"), fastest = Lap(82_000, "Ann", "Red"))
    private val older = CircuitHistory("Oval", "x", "Italy", listOf(old))
    private val upToDate = older.copy(races = listOf(old, old.copy(season = 2026, round = 13)))

    private fun race(season: Int, round: Int, rows: String) =
        """{"season":"$season","round":"$round","date":"$season-09-01","Circuit":{"circuitId":"oval","circuitName":"Oval","url":"x","Location":{"country":"Italy"}},$rows}"""

    private fun result(driver: String, extra: String) =
        """{"grid":"2","Driver":{"driverId":"$driver","givenName":"A","familyName":"$driver","nationality":"Italian"},"Constructor":{"constructorId":"Red","name":"Red"},$extra}"""

    private fun answer(path: String): String {
        val (total, races) = when {
            "results/1" in path && "fastest" !in path -> 3 to listOf(
                race(2025, 16, """"Results":[${result("Ann", """"position":"1"""")},${result("Bob", """"position":"1"""")}]"""),
                race(2026, 13, """"Results":[${result("Cid", """"position":"1"""")}]"""),
            )
            "results/2" in path -> 2 to listOf(
                race(2025, 16, """"Results":[${result("Dan", """"Time":{"time":"+1:02.500"}""")}]"""),
                race(2026, 13, """"Results":[${result("Dan", """"Time":{"time":"+1 Lap"}""")}]"""),
            )
            "fastest" in path -> 2 to listOf(
                race(2025, 16, """"Results":[${result("Ann", """"FastestLap":{"Time":{"time":"1:22.000"}}""")}]"""),
                race(2026, 13, """"Results":[${result("Eve", """"FastestLap":{"Time":{"time":"1:21.500"}}""")}]"""),
            )
            else -> 2 to listOf(
                race(2025, 16, """"QualifyingResults":[${result("Ann", """"Q1":"1:20.000"""")}]"""),
                race(2026, 13, """"QualifyingResults":[${result("Cid", """"Q1":"1:19.100","Q2":"1:18.900","Q3":"1:19.000"""")}]"""),
            )
        }
        return """{"MRData":{"total":"$total","RaceTable":{"Races":[${races.joinToString()}]}}}"""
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

    @Test fun `with the file up to date it only asks who won`() = runBlocking {
        val loaded = api.getCircuit("oval", upToDate)
        assertEquals(2, server.requestCount)
        assertTrue(loaded.isComplete && loaded.newer.isEmpty())
        assertEquals(listOf(2025 to listOf("Ann", "Bob"), 2026 to listOf("Cid")), loaded.wins.map { win -> win.season to win.winners.map { it.Driver.familyName } })
        assertEquals(listOf(62_500L, null), loaded.wins.map { it.gapMillis })
    }

    @Test fun `a new record appears without changing the file`() = runBlocking {
        val loaded = api.getCircuit("oval", older)
        assertEquals(4, server.requestCount)
        assertEquals(listOf(CircuitRace(2026, 13, 5.0, Lap(79_000, "Cid", "Red"), best = Lap(78_900, "Cid", "Red"), fastest = Lap(81_500, "Eve", "Red"))), loaded.newer)
        val stats = getCircuitStats(older.races + loaded.newer, loaded.wins, "Italy")
        assertEquals(listOf("Eve", "Cid"), listOf(stats.raceRecords, stats.qualifyingRecords).map { it.single().lap.driver })
    }

    @Test fun `each failure only takes its part away, and only that is asked again`() = runBlocking {
        failing = "results/2"
        val loaded = api.getCircuit("oval", upToDate)
        assertFalse(loaded.isComplete)
        assertEquals(2 to null, loaded.wins.size to loaded.wins.first().gapMillis)
        failing = "nothing"
        val before = server.requestCount
        assertTrue(api.getCircuit("oval", upToDate).isComplete)
        assertEquals(1, server.requestCount - before)

        failing = "qualifying"
        assertEquals(null to "Eve", api.getCircuit("oval", older).newer.single().run { pole?.driver to fastest?.driver })
    }

    @Test fun `without the winners the rest of the screen is still there`() = runBlocking {
        failing = "results/1/?"
        val loaded = api.getCircuit("oval", upToDate)
        assertFalse(loaded.isComplete)
        assertTrue(loaded.wins.isEmpty() && loaded.newer.isEmpty())
    }

    @Test fun `a circuit that is not in the file has its name, and no speeds`() = runBlocking {
        val loaded = api.getCircuit("oval", null)
        assertEquals("Oval" to "Italy", loaded.circuit!!.run { circuitName to Location.country })
        assertEquals(1, getCircuitStats(loaded.newer, loaded.wins, "Italy").raceRecords.size)
    }
}
