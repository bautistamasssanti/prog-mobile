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
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

private const val CACHE_BYTES = 10L * 1024 * 1024
private const val DAY = 24 * 60 * 60
private const val MAX_RETRY_AFTER_SECONDS = 5L
private val sessionDate = Regex("\"date\":\\s*\"(\\d{4}-\\d{2}-\\d{2})\"")

fun createHttpClient(
    cacheDir: File,
    today: () -> LocalDate = { LocalDate.now(ZoneOffset.UTC) }, // the API dates are UTC
): OkHttpClient = OkHttpClient.Builder()
    .cache(Cache(File(cacheDir, "http"), CACHE_BYTES))
    .addInterceptor { chain ->
        chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
    }
    .addInterceptor { relaxWithoutRaces(it, today()) }
    .addInterceptor(::savedCopyOnFailure)
    // Network interceptors only see what is not answered by the cache
    .addNetworkInterceptor(RateLimit(perSecond = 4, ::isF1))
    .addNetworkInterceptor(RateLimit(perSecond = 3, ::isOpenF1))
    .addNetworkInterceptor { overrideLifetime(it, today()) }
    .build()

private fun isF1(url: HttpUrl) = url.pathSegments.first() == "ergast"
private fun isOpenF1(url: HttpUrl) = url.pathSegments.first() == "v1"

/** How long a response is good for, or null to respect what the API says. */
fun maxAgeSeconds(url: HttpUrl, currentYear: Int): Int? {
    if (isOpenF1(url)) return 10 * 60 // the results of a weekend keep arriving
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

private fun overrideLifetime(chain: Interceptor.Chain, today: LocalDate): Response {
    val response = chain.proceed(chain.request())
    // OkHttp saves a 404 too, and an old race would use that copy for a month
    if (!response.isSuccessful && response.code != 304) return response.newBuilder().header("Cache-Control", "no-store").build()
    // A 304 also replaces the headers of the saved copy
    val maxAge = maxAgeSeconds(chain.request().url, today.year) ?: return response
    return response.newBuilder()
        .removeHeader("Age") // Wikipedia sends hours here, the copy would start expired
        .removeHeader("Expires")
        .header("Cache-Control", "public, max-age=$maxAge")
        .build()
}

/**
 * The API gives the current season 10 minutes, but it only changes around a race.
 * The rest of the time a copy is good for one more day.
 */
private fun relaxWithoutRaces(chain: Interceptor.Chain, today: LocalDate): Response {
    val request = chain.request()
    if (!isF1(request.url) || request.cacheControl.noCache || maxAgeSeconds(request.url, today.year) != null) return chain.proceed(request)

    val savedToday = request.newBuilder()
        .cacheControl(CacheControl.Builder().onlyIfCached().maxStale(1, TimeUnit.DAYS).build())
        .build()
    val copy = chain.proceed(savedToday)
    val expired = copy.header("Warning") != null // OkHttp adds it to expired copies
    if (copy.isSuccessful && !expired) return copy
    // OkHttp does not allow another request while this body is open
    copy.close()
    val useCopy = copy.isSuccessful && !isAroundRace(chain, today)
    return chain.proceed(if (useCopy) savedToday else request)
}

/** From the first session until three days after the race, when penalties can still change it. */
private fun isAroundRace(chain: Interceptor.Chain, today: LocalDate): Boolean {
    // Same address as ApiService.getSeasonRaceWeekends, so both share the copy
    val calendar = chain.request().newBuilder()
        .url(chain.request().url.resolve("/ergast/f1/${today.year}/races/?limit=100")!!)
        .cacheControl(CacheControl.Builder().maxStale(1, TimeUnit.DAYS).build())
        .build()
    return try {
        chain.proceed(calendar).use { response ->
            !response.isSuccessful || sessionDate.findAll(response.body!!.string())
                .map { LocalDate.parse(it.groupValues[1]) }
                .any { today in it..it.plusDays(3) }
        }
    } catch (e: IOException) {
        true
    }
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
        if (request.cacheControl.onlyIfCached) return response // 504: there is no valid copy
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

/** Each API allows a number of requests per second. */
private class RateLimit(private val perSecond: Int, private val applies: (HttpUrl) -> Boolean) : Interceptor {
    private val sent = ArrayDeque<Long>()

    override fun intercept(chain: Interceptor.Chain): Response {
        if (applies(chain.request().url)) waitTurn()
        return chain.proceed(chain.request())
    }

    @Synchronized
    private fun waitTurn() {
        if (sent.size == perSecond) {
            val wait = sent.removeFirst() + 1_000 - now()
            if (wait > 0) Thread.sleep(wait)
        }
        sent.addLast(now())
    }

    private fun now() = System.nanoTime() / 1_000_000
}
