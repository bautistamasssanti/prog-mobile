# Menos pedidos y caché: plan de implementación

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Que la app no repita pedidos, funcione con lo último guardado y nunca quede cargando para siempre.

**Architecture:** Un solo `OkHttpClient` con caché en disco y tres interceptores (vigencia, límite, copia guardada ante fallos). `ApiServiceImpl` expone funciones `suspend`; los ViewModels esperan la respuesta y capturan errores.

**Tech Stack:** Kotlin 2.0.21, Compose, Hilt, Retrofit 3.0.0, OkHttp 4.12.0, MockWebServer 4.12.0 (pruebas).

**Spec:** `docs/superpowers/specs/2026-12-28-requests-cache-design.md`

## Global Constraints

- Retrofit 3.0.0 y OkHttp 4.12.0. No se actualizan Kotlin, el plugin de Android ni otras librerías.
- Única dependencia nueva: `mockwebserver`, solo para pruebas.
- No se toca la base de Room ni su versión (hoy 6): subirla borra los favoritos.
- Vigencias: temporadas pasadas 30 días, `/seasons/` 1 día, piloto y constructora 7 días, Wikipedia 7 días, el resto la que manda la API.
- Jolpica: 4 pedidos por segundo como máximo. Las rutas de F1 terminan en `/`.
- No commitear `.idea/`, `app/google-services.json` ni `tokens.xml`. Agregar archivos por nombre, nunca `git add -A`.
- Compilar con Java 21: `export JAVA_HOME=C:/Users/jbmas/.jdks/jbr-21.0.13.1`.
- Rama `perf/requests-cache`. No subir a GitHub sin el OK de Juan.

En lo que sigue, `$SRC` es `app/src/main/java/com/example/motorsportstats` y `$TEST` es `app/src/test/java/com/example/motorsportstats`.

---

### Task 1: Cliente HTTP con caché, límite y copia guardada

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`
- Create: `$SRC/apiManager/HttpClient.kt`
- Test: `$TEST/HttpClientTest.kt`

**Interfaces:**
- Produces: `createHttpClient(cacheDir: File): OkHttpClient`, `maxAgeSeconds(url: HttpUrl, currentYear: Int): Int?`

El Retrofit viejo (`retrofit.*`) y el nuevo (`retrofit2.*`) usan paquetes distintos, así que conviven hasta la Task 2 y la app sigue compilando.

- [x] **Step 1: Dependencias**

En `gradle/libs.versions.toml`: `retrofit = "3.0.0"`, agregar `okhttp = "4.12.0"` en `[versions]` y en `[libraries]`:

```toml
retrofit-converter-gson = { module = "com.squareup.retrofit2:converter-gson", version.ref = "retrofit" }
okhttp-mockwebserver = { module = "com.squareup.okhttp3:mockwebserver", version.ref = "okhttp" }
```

En `app/build.gradle.kts`, después de `implementation(libs.converter.gson)` y de `testImplementation(libs.junit)`:

```kotlin
    implementation(libs.retrofit.converter.gson)
    testImplementation(libs.okhttp.mockwebserver)
```

- [x] **Step 2: Comprobar que compila y qué OkHttp queda**

Run: `./gradlew assembleDebug` y `./gradlew app:dependencies --configuration debugRuntimeClasspath | grep "okhttp3:okhttp"`
Expected: BUILD SUCCESSFUL y `4.12.0`. Si Kotlin 2.0.21 rechaza Retrofit 3, frenar y avisar: es una decisión de la spec.

- [x] **Step 3: Escribir las pruebas**

`$TEST/HttpClientTest.kt`:

```kotlin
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
    private val client by lazy { createHttpClient(folder.root) }
    private val thisYear = LocalDate.now().year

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
    }

    @Test fun `past season is requested once even if the api says it expired`() {
        server.enqueue(ok("a", "max-age=0"))
        repeat(2) { assertEquals(200 to "a", get("/ergast/f1/2020/races/")) }
        assertEquals(1, server.requestCount)
    }

    @Test fun `current season keeps the lifetime sent by the api`() {
        server.enqueue(ok("a", "max-age=0"))
        server.enqueue(ok("b", "max-age=0"))
        get("/ergast/f1/$thisYear/races/")
        assertEquals(200 to "b", get("/ergast/f1/$thisYear/races/"))
    }

    @Test fun `wikipedia copy is fresh despite a high age header`() {
        server.enqueue(ok("a", "max-age=300").setHeader("Age", "1000000"))
        repeat(2) { get("/api/rest_v1/page/summary/X") }
        assertEquals(1, server.requestCount)
    }

    @Test fun `expired copy is used when the api answers with an error`() {
        server.enqueue(ok("a", "max-age=0"))
        server.enqueue(MockResponse().setResponseCode(503))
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
}
```

- [x] **Step 4: Verlas fallar**

Run: `./gradlew testDebugUnitTest --tests "*HttpClientTest"`
Expected: FAIL al compilar, `Unresolved reference: createHttpClient`.

- [x] **Step 5: Implementar**

`$SRC/apiManager/HttpClient.kt`:

```kotlin
package com.example.motorsportstats.apiManager

import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.File
import java.io.IOException
import java.time.LocalDate

private const val CACHE_BYTES = 10L * 1024 * 1024
private const val DAY = 24 * 60 * 60
private const val MAX_RETRY_AFTER_SECONDS = 5L

fun createHttpClient(cacheDir: File): OkHttpClient = OkHttpClient.Builder()
    .cache(Cache(File(cacheDir, "http"), CACHE_BYTES))
    .addInterceptor { chain ->
        chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
    }
    .addInterceptor(::savedCopyOnFailure)
    // Network interceptors only see what is not answered by the cache
    .addNetworkInterceptor(F1RateLimit())
    .addNetworkInterceptor(::overrideLifetime)
    .build()

private fun isF1(url: HttpUrl) = url.pathSegments.first() == "ergast"

/** How long a response is good for, or null to respect what the API says. */
fun maxAgeSeconds(url: HttpUrl, currentYear: Int): Int? {
    if (!isF1(url)) return 7 * DAY
    val path = url.pathSegments.drop(2).filter { it.isNotEmpty() } // drops "ergast/f1"
    val year = path.firstOrNull()?.toIntOrNull()
    return when {
        year != null && year < currentYear -> 30 * DAY
        path.firstOrNull() == "seasons" -> DAY
        path.size == 2 && path[0] in setOf("drivers", "constructors") -> 7 * DAY
        else -> null
    }
}

private fun overrideLifetime(chain: Interceptor.Chain): Response {
    val response = chain.proceed(chain.request())
    val maxAge = maxAgeSeconds(chain.request().url, LocalDate.now().year)
    // A 304 also replaces the headers of the saved copy
    if (maxAge == null || !(response.isSuccessful || response.code == 304)) return response
    return response.newBuilder()
        .removeHeader("Age") // Wikipedia sends hours here, the copy would start expired
        .removeHeader("Expires")
        .header("Cache-Control", "public, max-age=$maxAge")
        .build()
}

/** Without connection, or if the API fails, answers with the saved copy even if it expired. */
private fun savedCopyOnFailure(chain: Interceptor.Chain): Response {
    val request = chain.request()
    var error: IOException? = null
    var failed: Response? = null
    try {
        var response = chain.proceed(request)
        if (response.code == 429) {
            val wait = response.header("Retry-After")?.toLongOrNull() ?: 1
            if (wait <= MAX_RETRY_AFTER_SECONDS) {
                response.close()
                Thread.sleep(wait * 1000)
                response = chain.proceed(request)
            }
        }
        if (response.code != 429 && response.code < 500) return response
        // OkHttp does not allow another request while this body is open
        response.close()
        failed = response.newBuilder().body("".toResponseBody()).build()
    } catch (e: IOException) {
        if (chain.call().isCanceled()) throw e
        error = e
    }
    val saved = chain.proceed(request.newBuilder().cacheControl(CacheControl.FORCE_CACHE).build())
    if (saved.isSuccessful) return saved
    saved.close()
    return failed ?: throw error!!
}

/** The F1 API allows 4 requests per second. */
private class F1RateLimit : Interceptor {
    private val sent = ArrayDeque<Long>()

    override fun intercept(chain: Interceptor.Chain): Response {
        if (isF1(chain.request().url)) waitTurn()
        return chain.proceed(chain.request())
    }

    @Synchronized
    private fun waitTurn() {
        if (sent.size == 4) {
            val wait = sent.removeFirst() + 1_000 - now()
            if (wait > 0) Thread.sleep(wait)
        }
        sent.addLast(now())
    }

    private fun now() = System.nanoTime() / 1_000_000
}
```

- [x] **Step 6: Verlas pasar**

Run: `./gradlew testDebugUnitTest --tests "*HttpClientTest"`
Expected: PASS, 8 pruebas.

- [x] **Step 7: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/src/main/java/com/example/motorsportstats/apiManager/HttpClient.kt app/src/test/java/com/example/motorsportstats/HttpClientTest.kt
git commit -m "feat: http client with disk cache, rate limit and offline fallback"
```

---

### Task 2: API con corrutinas y ViewModels que esperan la respuesta

**Files:**
- Modify: `$SRC/apiManager/ApiService.kt`, `$SRC/apiManager/ApiServiceImpl.kt` (se reescribe), los 8 ViewModels, `$SRC/home/HomeScreen.kt`, `$SRC/user/UserScreen.kt`
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts` (se saca el Retrofit viejo), `app/src/main/res/values/urls.xml`
- Create: `$SRC/apiManager/NetworkModule.kt`
- Test: `$TEST/ApiServiceImplTest.kt` (reemplaza a `ExampleUnitTest.kt`)

**Interfaces:**
- Consumes: `createHttpClient(cacheDir: File): OkHttpClient`
- Produces: `createApiService(client: OkHttpClient, f1BaseUrl: String): ApiService`; las funciones `suspend` de `ApiServiceImpl` del Step 4; en `RaceWeekendScreenViewModel`, `loadingResults: StateFlow<Boolean>` y `showResultsRetry: StateFlow<Boolean>`

- [x] **Step 1: Reproducir el error anterior a 1958**

Instalar la versión actual en el emulador y abrir Temporadas → 1955. Anotar qué pasa (se cierra o queda cargando). Es la referencia para la Task 5.

- [x] **Step 2: Escribir las pruebas**

`$TEST/ApiServiceImplTest.kt`, y borrar `ExampleUnitTest.kt`:

```kotlin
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
```

- [x] **Step 3: Verlas fallar**

Run: `./gradlew testDebugUnitTest --tests "*ApiServiceImplTest"`
Expected: FAIL al compilar, `Unresolved reference: createApiService`.

- [x] **Step 4: Reescribir la capa de API**

En `ApiService.kt`: cambiar los imports `retrofit.http.*` por `retrofit2.http.*`, borrar `retrofit.Call` y `Headers`, borrar `getRaceWeekend`, y en cada función pasar de `fun x(...): Call<T>` a `suspend fun x(...): T`. El resumen de Wikipedia queda:

```kotlin
    // The title comes from the F1 API already encoded
    @GET("https://en.wikipedia.org/api/rest_v1/page/summary/{title}")
    suspend fun getWikipediaSummary(
        @Path("title", encoded = true) title: String
    ): WikipediaSummary
```

`NetworkModule.kt`:

```kotlin
package com.example.motorsportstats.apiManager

import android.content.Context
import com.example.motorsportstats.R
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.create
import javax.inject.Singleton

fun createApiService(client: OkHttpClient, f1BaseUrl: String): ApiService = Retrofit.Builder()
    .baseUrl(f1BaseUrl)
    .client(client)
    .addConverterFactory(GsonConverterFactory.create())
    .build()
    .create()

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    // One instance: two clients cannot share the same cache folder
    @Provides
    @Singleton
    fun apiService(@ApplicationContext context: Context): ApiService =
        createApiService(createHttpClient(context.cacheDir), context.getString(R.string.base_f1_url))
}
```

`ApiServiceImpl.kt` completo:

```kotlin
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
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

private const val LIMIT = 100 // max page size of the API
private const val FIRST_CONSTRUCTORS_SEASON = 1958

/** Every function throws if the request fails. An empty list means the API has no data yet. */
class ApiServiceImpl @Inject constructor(private val api: ApiService) {

    suspend fun getDriverStandings(year: Int): List<DriverStanding> = allPages { offset ->
        val data = api.getSeasonDriverStandings(year, LIMIT, offset).MRData
        data.total to data.StandingsTable.StandingsLists.flatMap { it.DriverStandings }
    }

    suspend fun getRoundDriverStandings(year: Int, round: Int): List<DriverStanding> =
        api.getRoundDriverStandings(year, round, LIMIT)
            .MRData.StandingsTable.StandingsLists.flatMap { it.DriverStandings }

    suspend fun getConstructorStandings(year: Int): List<ConstructorStanding> =
        if (year < FIRST_CONSTRUCTORS_SEASON) emptyList()
        else api.getSeasonConstructorStandings(year, LIMIT)
            .MRData.StandingsTable.StandingsLists.flatMap { it.ConstructorStandings }

    suspend fun getRoundConstructorStandings(year: Int, round: Int): List<ConstructorStanding> =
        if (year < FIRST_CONSTRUCTORS_SEASON) emptyList()
        else api.getRoundConstructorStandings(year, round, LIMIT)
            .MRData.StandingsTable.StandingsLists.flatMap { it.ConstructorStandings }

    suspend fun getLastRound(): Race = api.getLastRoundResults(LIMIT).MRData.RaceTable.Races.first()

    suspend fun getSeasons(): List<Season> = allPages { offset ->
        val data = api.getSeasons(LIMIT, offset).MRData
        data.total.toInt() to data.SeasonTable.Seasons
    }

    suspend fun getSeasonRaceWeekends(year: Int): List<RaceWeekend> =
        api.getSeasonRaceWeekends(year, LIMIT).MRData.RaceTable.Races

    suspend fun getRaceResults(year: Int, round: Int): List<Result> =
        api.getRaceResults(year, round, LIMIT).MRData.RaceTable.Races.flatMap { it.Results }

    suspend fun getQualifyingResults(year: Int, round: Int): List<QualifyingResult> =
        api.getQualifyingResults(year, round, LIMIT).MRData.RaceTable.Races.flatMap { it.QualifyingResults }

    suspend fun getSprintResults(year: Int, round: Int): List<Result> =
        api.getSprintResults(year, round, LIMIT).MRData.RaceTable.Races.flatMap { it.SprintResults }

    // The API only sorts from oldest to newest, so the total is needed to ask for the last ones
    suspend fun getDriverLastRaces(driverId: String, amount: Int): List<Race> {
        val total = api.getDriverResults(driverId, 1, 0).MRData.total.toInt()
        return api.getDriverResults(driverId, amount, (total - amount).coerceAtLeast(0)).MRData.RaceTable.Races
    }

    suspend fun getDriver(driverId: String): Driver =
        api.getDriver(driverId).MRData.DriverTable.Drivers.first()

    suspend fun getConstructor(constructorId: String): Constructor =
        api.getConstructor(constructorId).MRData.ConstructorTable.Constructors.first()

    /** A missing photo never blocks a screen, so failures are null. */
    suspend fun getWikipediaThumbnailUrl(title: String): String? = try {
        if (title.isEmpty()) null else api.getWikipediaSummary(title).thumbnail?.source
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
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
```

Borrar `converter-gson` y la versión `converterGson` del catálogo, `implementation(libs.converter.gson)` de `app/build.gradle.kts` y `wikipedia_summary_url` de `urls.xml`.

- [x] **Step 5: Migrar los ViewModels**

En todos: borrar las funciones privadas que envolvían los callbacks, los imports que queden sin uso, y el parámetro `context` donde ya no se use (Home, Season y Seasons). Los `MutableStateFlow` públicos no cambian salvo lo indicado. `_loading` arranca en `true` en Season, Seasons, Driver y Constructor, para no mostrar un instante la pantalla vacía.

`HomeScreenViewModel`: borrar el `init`; `getStandings` pasa a ser pública y se llama `load`. `retryApiCall()` queda `fun retryApiCall() = load()`.

```kotlin
    fun load() {
        viewModelScope.launch {
            _showRetry.value = false
            _loading.value = _lastRace.value.season.isEmpty()
            try {
                val race = apiServiceImpl.getLastRound()
                val year = race.season.toInt()
                coroutineScope {
                    val drivers = async { apiServiceImpl.getDriverStandings(year) }
                    val constructors = async { apiServiceImpl.getConstructorStandings(year) }
                    _driverStandings.value = drivers.await()
                    _constructorStandings.value = constructors.await()
                }
                _lastRace.value = race
            } catch (e: Exception) {
                _showRetry.value = _lastRace.value.season.isEmpty()
            } finally {
                _loading.value = false
            }
            val winner = _lastRace.value.Results.firstOrNull()?.Driver ?: return@launch
            apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(winner.url))?.let { _driverImageUrl.value = it }
        }
    }
```

`HomeScreen.kt`, después de crear el ViewModel (con el import de `LaunchedEffect`):

```kotlin
    LaunchedEffect(Unit) { viewModel.load() }
```

`SeasonsScreenViewModel` (conserva el `init`):

```kotlin
    fun retryApiCall() = getSeasons()

    private fun getSeasons() {
        viewModelScope.launch {
            _showRetry.value = false
            _loading.value = true
            try {
                _seasons.value = apiServiceImpl.getSeasons()
            } catch (e: Exception) {
                _showRetry.value = true
            } finally {
                _loading.value = false
            }
        }
    }
```

`SeasonScreenViewModel`:

```kotlin
    fun getSeasonStandings(season: Int) {
        viewModelScope.launch {
            _season.value = season
            _showRetry.value = false
            _loading.value = _seasonRaceWeekends.value.isEmpty()
            try {
                coroutineScope {
                    val weekends = async { apiServiceImpl.getSeasonRaceWeekends(season) }
                    val drivers = async { apiServiceImpl.getDriverStandings(season) }
                    val constructors = async { apiServiceImpl.getConstructorStandings(season) }
                    _driverStandings.value = drivers.await()
                    _constructorStandings.value = constructors.await()
                    _seasonRaceWeekends.value = weekends.await()
                }
            } catch (e: Exception) {
                _showRetry.value = _seasonRaceWeekends.value.isEmpty()
            } finally {
                _loading.value = false
            }
        }
    }

    fun retryApiCall() = getSeasonStandings(_season.value)
```

`DriverScreenViewModel`:

```kotlin
    fun getDriver(driverId: String) {
        viewModelScope.launch {
            _driverId.value = driverId
            _showRetry.value = false
            _loading.value = _driver.value.driverId.isEmpty()
            try {
                _driver.value = apiServiceImpl.getDriver(driverId)
            } catch (e: Exception) {
                _showRetry.value = _driver.value.driverId.isEmpty()
            } finally {
                _loading.value = false
            }
            apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(_driver.value.url))?.let { _driverImageUrl.value = it }
        }
    }
```

`ConstructorViewModel`:

```kotlin
    fun getConstructor(constructorId: String) {
        viewModelScope.launch {
            _constructorId.value = constructorId
            _showRetry.value = false
            _loading.value = _constructor.value.constructorId.isEmpty()
            try {
                _constructor.value = apiServiceImpl.getConstructor(constructorId)
            } catch (e: Exception) {
                _showRetry.value = _constructor.value.constructorId.isEmpty()
            } finally {
                _loading.value = false
            }
            apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(_constructor.value.url))?.let { _constructorImageUrl.value = it }
        }
    }

    fun retryApiCall() = getConstructor(constructorId.value)
```

`UserScreenViewModel`: borrar el `init` y `getDriverImage`. La foto pasa a ser la del piloto elegido; hoy es siempre la del primer favorito. Cancelar la carga anterior evita que, al tocar dos pilotos seguidos, quede el resultado del primero.

```kotlin
    private var loadJob: Job? = null
    private var loadedDriverId = ""

    fun loadFavoriteDriverLastResults(driverId: String, amountOfRounds: Int = 5) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isFavoriteDriverRacesError.value = false
            _isFavoriteDriverRacesLoading.value = driverId != loadedDriverId
            try {
                val url = favoriteDrivers.first().firstOrNull { it.driverId == driverId }?.driverUrl.orEmpty()
                coroutineScope {
                    val races = async { apiServiceImpl.getDriverLastRaces(driverId, amountOfRounds) }
                    val image = async { apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(url)) }
                    _favoriteDriverRaces.value = races.await()
                    _favoriteDriverImageUrl.value = image.await().orEmpty()
                }
                loadedDriverId = driverId
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isFavoriteDriverRacesError.value = driverId != loadedDriverId
            }
            _isFavoriteDriverRacesLoading.value = false
        }
    }
```

`UserScreen.kt`: reemplazar el `LaunchedEffect` del log (y su import de `Log`) por:

```kotlin
    val firstDriverId = favoriteDrivers.firstOrNull()?.driverId
    LaunchedEffect(firstDriverId) {
        firstDriverId?.let { viewModel.loadFavoriteDriverLastResults(it) }
    }
```

`ScheduleNotificationViewModel`: borrar `_lastRace`, `_seasonRaceWeekends`, `getLastRace` y `getSeasonRaceWeekends`. En `scheduleSessionNotifications`, las seis líneas desde `val lastRaceDeferred` hasta `val seasonRaceWeekends` quedan:

```kotlin
                val lastRace = apiServiceImpl.getLastRound()
                val seasonRaceWeekends = apiServiceImpl.getSeasonRaceWeekends(lastRace.season.toInt())
```

`RaceWeekendScreenViewModel`: borrar `getRaceWeekend`, `getRaceResults`, `getQualifyingResults`, `getSprintResults`, `getConstructorsRaceResults`, `getConstructorStandings`, `getDriverStandings`, `getRaceWeekendImage` y `getSeasonLastRound`. Agregar los dos estados y reemplazar `getRaceData`:

```kotlin
    private var _loadingResults = MutableStateFlow(false)
    val loadingResults = _loadingResults.asStateFlow()

    private var _showResultsRetry = MutableStateFlow(false)
    val showResultsRetry = _showResultsRetry.asStateFlow()

    fun getRaceData(year: Int, round: Int) {
        viewModelScope.launch {
            _year.value = year
            _round.value = round
            _showRetry.value = false
            _showResultsRetry.value = false
            _loading.value = _raceWeekend.value.raceName.isEmpty()
            try {
                // The season calendar already has every race, and it is usually cached
                val calendar = apiServiceImpl.getSeasonRaceWeekends(year)
                val raceWeekend = calendar.first { it.round == round.toString() }
                _lastRoundOfSeason.value = calendar.size
                setShows(raceWeekend)
                setTimeStates(raceWeekend)
                _raceWeekend.value = raceWeekend
            } catch (e: Exception) {
                _showRetry.value = _raceWeekend.value.raceName.isEmpty()
                return@launch
            } finally {
                _loading.value = false
            }
            launch {
                apiServiceImpl.getWikipediaThumbnailUrl(getUrlEnd(_raceWeekend.value.url))?.let { _imageUrl.value = it }
            }
            loadResults(year, round)
        }
    }

    // The offsets in setTimeStates are the shortest each session can last, so data may still be missing
    private suspend fun loadResults(year: Int, round: Int) = coroutineScope {
        val raceFinished = _sessionStates[SessionState.RACE_FINISHED]?.value == true
        val qualifyingFinished = _sessionStates[SessionState.QUALIFYING_FINISHED]?.value == true
        val sprintFinished = _sessionStates[SessionState.SPRINT_FINISHED]?.value == true

        _loadingResults.value = (raceFinished && (_raceResults.value.isEmpty() || _driverStandings.value.isEmpty())) ||
            (qualifyingFinished && _qualifyingResults.value.isEmpty()) ||
            (sprintFinished && _sprintResults.value.isEmpty())

        val race = async { !raceFinished || load(_raceResults) { apiServiceImpl.getRaceResults(year, round) } }
        val sprint = async { !sprintFinished || load(_sprintResults) { apiServiceImpl.getSprintResults(year, round) } }
        val others = listOf(
            launch { if (qualifyingFinished) load(_qualifyingResults) { apiServiceImpl.getQualifyingResults(year, round) } },
            launch { if (raceFinished) load(_driverStandings) { apiServiceImpl.getRoundDriverStandings(year, round) } },
            launch { if (raceFinished) load(_constructorStandings) { apiServiceImpl.getRoundConstructorStandings(year, round) } },
        )
        // Both are needed, otherwise the points per constructor would be incomplete
        if (race.await() && sprint.await()) {
            _constructorsRaceResults.value = getConstructorRaceResults(_raceResults.value, _sprintResults.value, year)
        }
        others.joinAll()
        _loadingResults.value = false
    }

    /** Returns false if it failed. Data already on screen stays there. */
    private suspend fun <T> load(target: MutableStateFlow<List<T>>, fetch: suspend () -> List<T>): Boolean = try {
        target.value = fetch()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (target.value.isEmpty()) _showResultsRetry.value = true
        false
    }
```

`SPRINT_FINISHED` y `QUALIFYING_FINISHED` solo pasan a verdadero si la sesión existe (`setTimeStates`), por eso alcanza con mirarlos.

- [x] **Step 6: Verlas pasar y buscar restos**

Run: `./gradlew testDebugUnitTest assembleDebug` y `grep -rnE "import retrofit\.|\.await\(\)$|loadingFinished|onFail = \{\s*$" app/src/main/java`
Expected: 14 pruebas PASS, BUILD SUCCESSFUL. El `grep` solo puede mostrar los `onFail` de la autenticación biométrica y los `.await()` nuevos.

- [x] **Step 7: Commit**

```bash
git add app/src gradle/libs.versions.toml app/build.gradle.kts
git status --short   # no tiene que aparecer .idea ni google-services.json en verde
git commit -m "refactor: coroutine api calls, fix endless loading and retry"
```

---

### Task 3: Carrera por partes y temporadas sin constructoras

**Files:**
- Modify: `$SRC/raceWeekend/RaceWeekendScreen.kt`, `$SRC/season/SeasonScreen.kt`, `$SRC/components/standings/f1/Standings.kt`

**Interfaces:**
- Consumes: `loadingResults` y `showResultsRetry` de `RaceWeekendScreenViewModel`

- [x] **Step 1: Pantalla de carrera**

Junto a los demás `collectAsState`:

```kotlin
    val isLoadingResults by viewModel.loadingResults.collectAsState()
    val isResultsRetry by viewModel.showResultsRetry.collectAsState()
```

Cambiar `if (!(driverStandings.isEmpty() || constructorStandings.isEmpty()))` por `if (driverStandings.isNotEmpty())`, y después de ese bloque, todavía dentro del `LazyColumn`:

```kotlin
                if (isLoadingResults) {
                    item { CircularLoader() }
                } else if (isResultsRetry) {
                    item { RetryLoad { viewModel.retryApiCall() } }
                }
```

- [x] **Step 2: Temporada**

En `SeasonScreen.kt`, la condición de `SeasonCard` pasa a `if (seasonRaceWeekends.isNotEmpty())`.

- [x] **Step 3: Posiciones**

En `Standings.kt`, envolver el `Row` de los dos `StandingsTabButton`:

```kotlin
        // There was no constructors championship before 1958
        if (constructorStandings.isNotEmpty()) {
            Row (
                modifier = Modifier.fillMaxWidth()
            ){
                StandingsTabButton(
                    isActive = showDriversOrConstructors == StandingEnum.Driver,
                    onClick = {
                        showDrivers()
                    },
                    R.string.driver_standings,
                    modifier = Modifier.weight(1f)
                )
                StandingsTabButton(
                    isActive = showDriversOrConstructors == StandingEnum.Constructor,
                    onClick = {
                        showConstructors()
                    },
                    R.string.constructor_standings,
                    modifier = Modifier.weight(1f)
                )
            }
        }
```

- [x] **Step 4: Compilar y mirar en el emulador**

Run: `./gradlew installDebug`
Expected: 1955 muestra la tarjeta y las posiciones de pilotos, sin botones. Una carrera reciente muestra primero la tarjeta y después los resultados.

- [x] **Step 5: Commit**

```bash
git add app/src/main
git commit -m "feat: show the race as its data arrives, support seasons before 1958"
```

---

### Task 4: Barra de abajo que conserva cada pestaña

**Files:**
- Modify: `$SRC/navigation/BottomBar.kt`, `$SRC/MainActivity.kt`
- Test: `app/src/androidTest/java/com/example/motorsportstats/BottomBarTest.kt` (reemplaza a `ExampleInstrumentedTest.kt`)

**Interfaces:**
- Produces: `BottomBar(navController: NavHostController)`

- [x] **Step 1: Escribir la prueba**

```kotlin
package com.example.motorsportstats

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.motorsportstats.navigation.BottomBar
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class BottomBarTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var nav: NavHostController

    @Before fun setUp() = rule.setContent {
        nav = rememberNavController()
        Column {
            BottomBar(nav)
            NavHost(nav, startDestination = "Home") {
                listOf("Home", "Seasons", "User", "Driver", "Season").forEach { route ->
                    composable(route) { Text("screen $route") }
                }
            }
        }
    }

    private fun tab(name: String) = rule.onNode(hasText(name) and hasClickAction())
    private fun open(route: String) = rule.runOnUiThread { nav.navigate(route) }
    private fun back() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    private fun assertScreen(route: String) = rule.onNodeWithText("screen $route").assertExists()

    @Test fun anotherTabIsShownAsItWasLeft() {
        tab("Seasons").performClick()
        open("Season")
        tab("User").performClick()
        tab("Seasons").performClick()
        assertScreen("Season")
    }

    @Test fun homeIsShownAsItWasLeft() {
        tab("Seasons").performClick()
        tab("Home").performClick()
        assertScreen("Home")
        open("Driver")
        tab("Seasons").performClick()
        assertScreen("Seasons")
        tab("Home").performClick()
        assertScreen("Driver")
    }

    @Test fun currentTabGoesToItsMainScreen() {
        open("Driver")
        tab("Home").performClick()
        assertScreen("Home")
        tab("Seasons").performClick()
        open("Season")
        tab("Seasons").performClick()
        assertScreen("Seasons")
    }

    @Test fun backGoesToHomeAndSelectsIt() {
        tab("Seasons").performClick()
        tab("User").performClick()
        back()
        assertScreen("Home")
        tab("Home").assertIsSelected()
    }
}
```

- [x] **Step 2: Verla fallar**

Run: `./gradlew connectedDebugAndroidTest`
Expected: FAIL al compilar: `BottomBar` todavía recibe `onNavigate`.

- [x] **Step 3: Implementar**

En `MainActivity.kt`: `BottomBar(navController)`. En `BottomBar.kt`, `BottomBar` recibe `navController: NavHostController` en lugar de `onNavigate` y termina con `TabView(tabBarItems, navController)`. `TabView` queda:

```kotlin
@Composable
fun TabView(tabBarItems: List<TabBarItem>, navController: NavHostController) {
    var selectedTab by rememberSaveable { mutableStateOf(tabBarItems.first().title) }
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    // Follows the back button. Inner screens keep the tab they were opened from
    LaunchedEffect(route) {
        if (route != null && tabBarItems.any { it.title == route }) selectedTab = route
    }

    NavigationBar (
        containerColor = MaterialTheme.colorScheme.surface,
    ){
        tabBarItems.forEach { tabBarItem ->
            val isSelected = selectedTab == tabBarItem.title
            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    if (isSelected) {
                        navController.popBackStack(tabBarItem.title, inclusive = false)
                    } else {
                        selectedTab = tabBarItem.title
                        navController.navigate(tabBarItem.title) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = {
                    TabBarIconView(
                        isSelected = isSelected,
                        selectedIcon = tabBarItem.selectedIcon,
                        unselectedIcon = tabBarItem.unselectedIcon,
                        title = tabBarItem.title,
                        badgeAmount = tabBarItem.badgeAmount
                    )
                },
                label = { Text(tabBarItem.title) },
                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedTextColor = MaterialTheme.colorScheme.tertiary,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.tertiary
                )
            )
        }
    }
}
```

- [x] **Step 4: Verla pasar**

Run: `./gradlew connectedDebugAndroidTest`
Expected: 4 pruebas PASS. El caso con más riesgo es `homeIsShownAsItWasLeft`: Inicio es el destino inicial del grafo, y Navigation podría restaurar ahí el estado de otra pestaña. Si falla, no seguir probando variantes: pasar cada pestaña a su propio grafo anidado (`navigation(route = "HomeTab", startDestination = "Home")`) es el arreglo de fondo, y se avisa a Juan antes porque cambia `NavHost.kt`.

- [x] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/motorsportstats/navigation/BottomBar.kt app/src/main/java/com/example/motorsportstats/MainActivity.kt app/src/androidTest
git commit -m "fix: keep each bottom tab as it was left"
```

---

### Task 5: Verificación en el emulador

**Files:** ninguno, salvo arreglos que salgan de la revisión.

- [x] **Step 1: Favoritos.** Antes de instalar la versión nueva, cargar dos pilotos favoritos directo en la base (los botones de equipo y carrera favoritos están comentados, y el de piloto pide huella). Instalar encima con `./gradlew installDebug`, sin desinstalar. Expected: siguen ahí.
- [x] **Step 2: Carreras.** Abrir la última carrera, una con sprint de 2025 y una de 1955. Expected: tarjeta primero, datos después; con sprint se ven sus resultados; en 1955 no hay botón de equipos. Comparar 1955 con lo anotado en la Task 2.
- [x] **Step 3: Sin conexión.** `adb shell cmd connectivity airplane-mode enable`. Volver a las pantallas ya vistas y abrir una nueva. Expected: las vistas cargan; la nueva muestra "Reintentar". Con `disable`, "Reintentar" la carga.
- [x] **Step 4: Pestañas.** Repetir a mano las cuatro reglas de la spec.
- [x] **Step 5: Todo junto.** `./gradlew testDebugUnitTest connectedDebugAndroidTest assembleDebug` (las del emulador se corrieron con `adb shell am instrument`: la tarea de Gradle desinstala la app y borra los datos). Expected: 14 y 4 pruebas PASS.
- [x] **Step 6: Cierre.** Marcar los pasos del plan, commit, y mostrarle el resultado a Juan. Subir la rama solo con su OK.
