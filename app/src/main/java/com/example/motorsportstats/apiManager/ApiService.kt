package com.example.motorsportstats.apiManager

import retrofit2.http.Url
import okhttp3.ResponseBody
import com.example.motorsportstats.data.f1.response.constructor.ConstructorResponse
import com.example.motorsportstats.data.f1.response.constructorsStandings.ConstructorStandingsResponse
import com.example.motorsportstats.data.f1.response.driver.DriverResponse
import com.example.motorsportstats.data.f1.response.driversStandings.DriverStandingsResponse
import com.example.motorsportstats.data.f1.response.lastRound.LastRoundResponse
import com.example.motorsportstats.data.f1.response.qualifyingResults.QualifyingResultsResponse
import com.example.motorsportstats.data.f1.response.raceResults.RaceResultsResponse
import com.example.motorsportstats.data.f1.response.season.raceWeekends.SeasonRaceWeekendsResponse
import com.example.motorsportstats.data.f1.response.seasons.SeasonsResponse
import com.example.motorsportstats.data.f1.response.sprintResults.SprintResultsResponse
import com.example.motorsportstats.data.openf1.OpenF1Driver
import com.example.motorsportstats.data.openf1.OpenF1Lap
import com.example.motorsportstats.data.openf1.OpenF1Location
import com.example.motorsportstats.data.openf1.OpenF1Message
import com.example.motorsportstats.data.openf1.OpenF1Overtake
import com.example.motorsportstats.data.openf1.OpenF1Pit
import com.example.motorsportstats.data.openf1.OpenF1Position
import com.example.motorsportstats.data.openf1.OpenF1Result
import com.example.motorsportstats.data.openf1.OpenF1Session
import com.example.motorsportstats.data.openf1.OpenF1Stint
import com.example.motorsportstats.data.openf1.OpenF1Weather
import com.example.motorsportstats.data.wikipedia.WikipediaSummary
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

// Wikipedia answers 403 to the default okhttp user agent, both for the API and for the images
const val USER_AGENT = "MotorsportStats/1.0 (https://github.com/bautistamasssanti/prog-mobile)"

// F1 paths need the trailing slash: without it the API redirects, and each redirect counts for its rate limit (429)
interface ApiService {

    @GET("{year}/driverStandings/")
    suspend fun getSeasonDriverStandings(
        @Path("year") year: Int,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
        @Header("Cache-Control") cacheControl: String? = null
    ): DriverStandingsResponse

    @GET("{year}/{round}/driverStandings/")
    suspend fun getRoundDriverStandings(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): DriverStandingsResponse

    @GET("{year}/constructorStandings/")
    suspend fun getSeasonConstructorStandings(
        @Path("year") year: Int,
        @Query("limit") limit: Int,
        @Header("Cache-Control") cacheControl: String? = null
    ): ConstructorStandingsResponse

    @GET("{year}/{round}/constructorStandings/")
    suspend fun getRoundConstructorStandings(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): ConstructorStandingsResponse

    @GET("current/last/results/")
    suspend fun getLastRoundResults(
        @Query("limit") limit: Int,
        @Header("Cache-Control") cacheControl: String? = null
    ): LastRoundResponse

    @GET("{year}/last/results/")
    suspend fun getLastRoundResultsOf(
        @Path("year") year: Int,
        @Query("limit") limit: Int
    ): LastRoundResponse

    @GET("{year}/results/")
    suspend fun getSeasonResults(
        @Path("year") year: Int,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): RaceResultsResponse

    @GET("{year}/qualifying/")
    suspend fun getSeasonQualifying(
        @Path("year") year: Int,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): QualifyingResultsResponse

    @GET("{year}/sprint/")
    suspend fun getSeasonSprints(
        @Path("year") year: Int,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): SprintResultsResponse

    @GET("{year}/{round}/results/")
    suspend fun getRaceResults(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): RaceResultsResponse

    @GET("drivers/{driverId}/results/")
    suspend fun getDriverResults(
        @Path("driverId") driverId: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): RaceResultsResponse

    /** The races that driver won. */
    @GET("drivers/{driverId}/results/1/")
    suspend fun getDriverWins(
        @Path("driverId") driverId: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): RaceResultsResponse

    /** One result per race: [which] is "results/1" for the winners, "results/2" or "fastest/1/results". */
    @GET("circuits/{circuitId}/{which}/")
    suspend fun getCircuitResults(
        @Path("circuitId") circuitId: String,
        @Path("which", encoded = true) which: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): RaceResultsResponse

    @GET("circuits/{circuitId}/qualifying/1/")
    suspend fun getCircuitPoles(
        @Path("circuitId") circuitId: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): QualifyingResultsResponse

    @GET("{year}/{round}/qualifying/")
    suspend fun getQualifyingResults(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): QualifyingResultsResponse

    @GET("{year}/{round}/sprint/")
    suspend fun getSprintResults(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): SprintResultsResponse

    @GET("seasons/")
    suspend fun getSeasons(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): SeasonsResponse

    @GET("{year}/races/")
    suspend fun getSeasonRaceWeekends(
        @Path("year") year: Int,
        @Query("limit") limit: Int,
        @Header("Cache-Control") cacheControl: String? = null
    ): SeasonRaceWeekendsResponse

    @GET("drivers/{driverId}/")
    suspend fun getDriver(
        @Path("driverId") driverId: String
    ): DriverResponse

    @GET("constructors/{constructorId}/")
    suspend fun getConstructor(
        @Path("constructorId") constructorId: String
    ): ConstructorResponse

    // The title comes from the F1 API already encoded
    @GET("https://en.wikipedia.org/api/rest_v1/page/summary/{title}")
    suspend fun getWikipediaSummary(
        @Path("title", encoded = true) title: String
    ): WikipediaSummary

    // OpenF1 has the practices, since 2023. Without a key: 3 requests per second and 30 per minute
    /** A file as it is, asking if the saved copy is still the newest one. */
    @GET
    suspend fun getFile(@Url url: String, @Header("Cache-Control") cacheControl: String = "no-cache"): ResponseBody

    @GET("https://api.openf1.org/v1/sessions")
    suspend fun getOpenF1Sessions(
        @Query("year") year: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Session>

    @GET("https://api.openf1.org/v1/session_result")
    suspend fun getOpenF1Results(
        @Query("meeting_key") meetingKey: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Result>

    @GET("https://api.openf1.org/v1/drivers")
    suspend fun getOpenF1Drivers(
        @Query("meeting_key") meetingKey: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Driver>

    @GET("https://api.openf1.org/v1/stints")
    suspend fun getOpenF1Stints(
        @Query("session_key") sessionKey: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Stint>

    @GET("https://api.openf1.org/v1/pit")
    suspend fun getOpenF1Pits(
        @Query("session_key") sessionKey: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Pit>

    @GET("https://api.openf1.org/v1/race_control")
    suspend fun getOpenF1Messages(
        @Query("session_key") sessionKey: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Message>

    @GET("https://api.openf1.org/v1/weather")
    suspend fun getOpenF1Weather(
        @Query("session_key") sessionKey: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Weather>

    @GET("https://api.openf1.org/v1/laps")
    suspend fun getOpenF1Laps(
        @Query("session_key") sessionKey: Int,
        @Query("driver_number") driverNumber: String?, // null for everyone
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Lap>

    // One lap of every car in all the sessions between two
    @GET("https://api.openf1.org/v1/laps")
    suspend fun getOpenF1SeasonLaps(
        @Query("lap_number") lap: Int,
        @Query("session_key>") from: Int, // becomes session_key>=
        @Query("session_key<") to: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Lap>

    @GET("https://api.openf1.org/v1/race_control")
    suspend fun getOpenF1SeasonFlags(
        @Query("flag") flag: String,
        @Query("lap_number") lap: Int,
        @Query("session_key>") from: Int,
        @Query("session_key<") to: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Message>

    @GET("https://api.openf1.org/v1/position")
    suspend fun getOpenF1Positions(
        @Query("session_key") sessionKey: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Position>

    @GET("https://api.openf1.org/v1/overtakes")
    suspend fun getOpenF1Overtakes(
        @Query("session_key") sessionKey: Int,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Overtake>

    @GET("https://api.openf1.org/v1/location")
    suspend fun getOpenF1Location(
        @Query("session_key") sessionKey: Int,
        @Query("driver_number") driverNumber: Int,
        @Query("date>") from: String, // becomes date>=
        @Query("date<") to: String,
        @Header("Cache-Control") cacheControl: String
    ): List<OpenF1Location>
}