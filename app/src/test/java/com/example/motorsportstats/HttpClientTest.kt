package com.example.motorsportstats

import com.example.motorsportstats.apiManager.createHttpClient
import com.example.motorsportstats.apiManager.maxAgeSeconds
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.time.LocalDate
import kotlin.system.measureTimeMillis

class HttpClientTest {
    @get:Rule val folder = TemporaryFolder()
    private val server = MockWebServer()
    private var today = LocalDate.of(2026, 12, 29)
    private val client by lazy { createHttpClient(folder.root) { today } }
    private val thisYear = 2026
    private val calendar = """{"Races":[{"date":"2026-12-06","FirstPractice":{"date":"2026-12-04"}}]}"""

    @Before fun start() = server.start()
    @After fun stop() = server.shutdown()

    private fun get(path: String): Pair<Int, String> =
        client.newCall(Request.Builder().url(server.url(path)).build()).execute()
            .use { it.code to it.body!!.string() }

    private fun ok(body: String, cacheControl: String = "max-age=600") =
        MockResponse().setBody(body).setHeader("Cache-Control", cacheControl)

    @Test fun `each kind of url gets its own lifetime`() {
        fun age(path: String) = maxAgeSeconds("https://api.jolpi.ca/ergast/f1/$path".toHttpUrl(), 2026)
        val day = 24 * 60 * 60
        assertEquals(30 * day, age("2025/races/?limit=100"))
        assertEquals(30 * day, age("2025/5/results/"))
        assertEquals(day, age("seasons/"))
        assertEquals(7 * day, age("drivers/colapinto/"))
        assertEquals(7 * day, age("constructors/alpine/"))
        assertNull(age("2026/races/"))
        assertNull(age("current/last/results/"))
        assertNull(age("drivers/colapinto/results/"))
        assertEquals(7 * day, maxAgeSeconds("https://en.wikipedia.org/api/rest_v1/page/summary/X".toHttpUrl(), 2026))
        assertEquals(600, maxAgeSeconds("https://api.openf1.org/v1/sessions?year=2025".toHttpUrl(), 2026))
    }

    @Test fun `past season is requested once even if the api says it expired`() {
        server.enqueue(ok("a", "max-age=0"))
        repeat(2) { assertEquals(200 to "a", get("/ergast/f1/2020/races/")) }
        assertEquals(1, server.requestCount)
    }

    @Test fun `around a race the current season keeps the lifetime sent by the api`() {
        val standings = "/ergast/f1/$thisYear/driverStandings/"
        for (day in listOf(4, 6, 9)) { // first practice, race and the last day for penalties
            today = LocalDate.of(2026, 12, day)
            client.cache!!.evictAll()
            server.enqueue(ok("old", "max-age=0"))
            server.enqueue(ok(calendar))
            server.enqueue(ok("new", "max-age=0"))
            get(standings)
            assertEquals("december $day", 200 to "new", get(standings))
        }
    }

    @Test fun `without races nearby an expired copy is good for a day`() {
        val standings = "/ergast/f1/$thisYear/driverStandings/"
        for (day in listOf(3, 10)) {
            today = LocalDate.of(2026, 12, day)
            client.cache!!.evictAll()
            server.enqueue(ok("a", "max-age=0"))
            server.enqueue(ok(calendar, "max-age=0"))
            val before = server.requestCount
            repeat(4) { assertEquals("december $day", 200 to "a", get(standings)) }
            // The calendar is only requested once, and only when there is a copy to judge
            assertEquals(before + 2, server.requestCount)
            assertEquals(standings, server.takeRequest().path)
            assertEquals("/ergast/f1/2026/races/?limit=100", server.takeRequest().path)
        }
    }

    @Test fun `a copy older than a day is requested again even without races`() {
        server.enqueue(ok("a").setHeader("Age", "${2 * 24 * 60 * 60}"))
        server.enqueue(ok("b"))
        get("/ergast/f1/current/last/results/")
        assertEquals(200 to "b", get("/ergast/f1/current/last/results/"))
    }

    @Test fun `asking for a fresh copy does not use the one of the day`() {
        fun fresh(path: String) = client.newCall(
            Request.Builder().url(server.url(path)).header("Cache-Control", "no-cache").build()
        ).execute().use { it.code to it.body!!.string() }
        val races = "/ergast/f1/$thisYear/races/?limit=100"
        server.enqueue(ok(calendar))
        server.enqueue(ok("new"))
        server.enqueue(MockResponse().setResponseCode(503))
        get(races)
        assertEquals(200 to calendar, get(races))
        assertEquals(200 to "new", fresh(races))
        assertEquals(200 to "new", fresh(races)) // the API failed
        assertEquals(3, server.requestCount)
    }

    @Test fun `a race moved to another date is noticed the next day`() {
        val standings = "/ergast/f1/$thisYear/driverStandings/"
        server.enqueue(ok("old", "max-age=0"))
        server.enqueue(ok(calendar).setHeader("Age", "${25 * 60 * 60}")) // saved yesterday
        server.enqueue(ok(calendar.replace("2026-12-06", "$today")))
        server.enqueue(ok("new"))
        repeat(2) { assertEquals(200 to "old", get(standings)) }
        assertEquals(200 to "new", get(standings))
    }

    @Test fun `without the calendar the lifetime sent by the api is kept`() {
        server.enqueue(ok("a", "max-age=0"))
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(ok("b", "max-age=0"))
        get("/ergast/f1/current/last/results/")
        assertEquals(200 to "b", get("/ergast/f1/current/last/results/"))
    }

    @Test fun `asking only for the saved copy never uses the network`() {
        fun saved(path: String) = client.newCall(
            Request.Builder().url(server.url(path)).header("Cache-Control", "only-if-cached").build()
        ).execute().use { it.code to it.body!!.string() }
        assertEquals(504, saved("/ergast/f1/2026/driverStandings/").first)
        assertEquals(0, server.requestCount)
        // An expired one does not count as saved around a race
        today = LocalDate.of(2026, 12, 6)
        server.enqueue(ok("a", "max-age=0"))
        server.enqueue(ok(calendar))
        get("/ergast/f1/2026/driverStandings/")
        assertEquals(504, saved("/ergast/f1/2026/driverStandings/").first)
    }

    @Test fun `wikipedia copy is fresh despite a high age header`() {
        server.enqueue(ok("a", "max-age=300").setHeader("Age", "1000000"))
        repeat(2) { get("/api/rest_v1/page/summary/X") }
        assertEquals(1, server.requestCount)
    }

    @Test fun `expired copy is used when the api answers with an error`() {
        server.enqueue(ok("a", "max-age=0"))
        repeat(2) { server.enqueue(MockResponse().setResponseCode(503)) } // calendar and races
        repeat(2) { assertEquals(200 to "a", get("/ergast/f1/$thisYear/races/")) }
    }

    @Test fun `expired copy is used offline, and without a copy the error arrives`() {
        server.enqueue(ok("a", "max-age=0"))
        val seen = server.url("/ergast/f1/$thisYear/races/")
        val unseen = server.url("/ergast/f1/$thisYear/1/results/")
        get("/ergast/f1/$thisYear/races/")
        server.shutdown()
        client.newCall(Request.Builder().url(seen).build()).execute().use { assertEquals("a", it.body!!.string()) }
        assertThrows(IOException::class.java) {
            client.newCall(Request.Builder().url(unseen).build()).execute()
        }
    }

    @Test fun `short retry-after is retried once and a long one is not`() {
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "1"))
        server.enqueue(ok("a"))
        assertEquals(200 to "a", get("/ergast/f1/$thisYear/races/"))
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "60"))
        val time = measureTimeMillis { assertEquals(429, get("/ergast/f1/$thisYear/1/results/").first) }
        assertTrue("waited $time ms", time < 5_000)
        assertEquals(3, server.requestCount)
    }

    @Test fun `fifth request to the f1 api waits for the next second`() {
        repeat(5) { server.enqueue(ok("a")) }
        val time = measureTimeMillis { repeat(5) { get("/ergast/f1/$thisYear/$it/results/") } }
        assertTrue("took $time ms", time >= 1_000)
    }

    @Test fun `fourth request to openf1 waits for the next second`() {
        repeat(4) { server.enqueue(ok("a")) }
        val time = measureTimeMillis { repeat(4) { get("/v1/stints?session_key=$it") } }
        assertTrue("took $time ms", time >= 1_000)
    }
}
