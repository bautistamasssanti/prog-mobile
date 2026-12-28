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
