package com.example.motorsportstats

import com.example.motorsportstats.data.f1.circuit.TitleRounds
import com.example.motorsportstats.apiManager.createApiService
import com.example.motorsportstats.apiManager.createHttpClient
import com.example.motorsportstats.storage.Tracks
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** The app comes with the race of 2026 of a circuit, and then there is one in 2027. */
class TracksTest {
    @get:Rule val temporary = TemporaryFolder()
    private val server = MockWebServer()
    private val folder by lazy { File(temporary.root, "circuits") }
    private var online = files(2026)
    private var bundled = files(2026)

    private fun files(last: Int, path: String = "M 0 0", lastLayout: Int = last, km: String = "5.0") = mapOf(
        "tracks.json" to """{"oval":[{"years":[[2026,$lastLayout]],"isCurrent":true,"path":"$path"}]}""",
        "laps.json" to """{"oval":{"name":"Oval","url":"x","country":"Italy","races":[${(2026..last).joinToString { """{"season":$it,"round":1,"km":$km,"pole":{"millis":80000,"driver":"Ann","team":"Red"}}""" }}]}}""",
    )

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) =
                online[request.path!!.substringAfterLast("/")]?.let { MockResponse().setBody(it) } ?: MockResponse().setResponseCode(404)
        }
        server.start()
    }

    @After fun stop() = server.shutdown()

    /** As if the app was opened again. */
    private fun open(): Tracks {
        val client = createHttpClient(temporary.root).newBuilder().addInterceptor { chain ->
            val url = chain.request().url.newBuilder().scheme("http").host(server.hostName).port(server.port).build()
            chain.proceed(chain.request().newBuilder().url(url).build())
        }.build()
        return Tracks(folder, createApiService(client, server.url("/").toString()), { require(it != "broken") }, { bundled.getValue(it) })
    }

    private fun Tracks.seasons() = runBlocking { historyOf("oval")!!.races.map { it.season } }

    @Test fun `the new races are there at once, and when it is opened again`() = runBlocking {
        online = files(2027)
        val tracks = open()
        assertEquals(listOf(2026), tracks.seasons())
        tracks.update()
        assertEquals(listOf(2026, 2027), tracks.seasons())
        assertEquals(listOf(2026, 2027), open().seasons())
        assertEquals(listOf(listOf(2026, 2027)), open().layoutsOf("oval").single().years)
    }

    @Test fun `broken files change nothing`() = runBlocking {
        online = files(2027)
        open().update()
        val broken = listOf(
            emptyMap(), files(2026), files(2028, path = "broken"), files(2028, lastLayout = 2027), files(2028, km = "0"),
            files(2028) - "laps.json", files(2028) + ("laps.json" to "{\"oval\":"),
        )
        for (files in broken) {
            online = files
            val tracks = open()
            assertTrue("$files", runCatching { tracks.update() }.isFailure)
            assertEquals(listOf(2026, 2027), tracks.seasons())
            assertEquals(listOf(2026, 2027), open().seasons())
        }
    }

    @Test fun `a new version of the app can know more than the saved files`() = runBlocking {
        online = files(2027)
        open().update()
        bundled = files(2029)
        assertEquals((2026..2029).toList(), open().seasons())
    }

    @Test fun `if the saved files are damaged, the ones of the app are used`() = runBlocking {
        folder.mkdirs()
        File(folder, "laps.json").writeText("{")
        assertEquals(listOf(2026), open().seasons())
    }

    @Test fun `every season has one race for each title`() = runBlocking {
        val tracks = Tracks(folder, createApiService(createHttpClient(temporary.root), "https://localhost/"), {}, { File("src/main/assets/$it").readText() })
        val rounds = (1950..2026).associateWith { tracks.titleRoundsOf(it) }
        assertTrue(rounds.values.all { it.drivers != null })
        assertEquals((1958..2026).toList(), rounds.filterValues { it.teams != null }.keys.toList()) // the teams began in 1958
        assertEquals(listOf(TitleRounds(15, 11), TitleRounds(22, 24), TitleRounds(19, 20)), listOf(1988, 2024, 2026).map(rounds::getValue))
        assertEquals(TitleRounds(), tracks.titleRoundsOf(2050))
    }
}
