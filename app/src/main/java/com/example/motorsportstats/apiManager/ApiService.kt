package com.example.motorsportstats.apiManager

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
import com.example.motorsportstats.data.wikipedia.WikipediaSummary
import retrofit.Call
import retrofit.http.GET
import retrofit.http.Headers
import retrofit.http.Path
import retrofit.http.Query

// Wikipedia answers 403 to the default okhttp user agent, both for the API and for the images
const val USER_AGENT = "MotorsportStats/1.0 (https://github.com/bautistamasssanti/prog-mobile)"

// F1 paths need the trailing slash: without it the API redirects, and each redirect counts for its rate limit (429)
interface ApiService {

    @GET("{year}/driverStandings/")
    fun getSeasonDriverStandings(
        @Path("year") year: Int,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): Call<DriverStandingsResponse>

    @GET("{year}/{round}/driverStandings/")
    fun getRoundDriverStandings(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): Call<DriverStandingsResponse>

    @GET("{year}/constructorStandings/")
    fun getSeasonConstructorStandings(
        @Path("year") year: Int,
        @Query("limit") limit: Int
    ): Call<ConstructorStandingsResponse>

    @GET("{year}/{round}/constructorStandings/")
    fun getRoundConstructorStandings(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): Call<ConstructorStandingsResponse>

    @GET("current/last/results/")
    fun getLastRoundResults(
        @Query("limit") limit: Int
    ): Call<LastRoundResponse>

    @GET("{year}/{round}/results/")
    fun getRaceResults(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): Call<RaceResultsResponse>

    @GET("drivers/{driverId}/results/")
    fun getDriverResults(
        @Path("driverId") driverId: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): Call<RaceResultsResponse>

    @GET("{year}/{round}/qualifying/")
    fun getQualifyingResults(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): Call<QualifyingResultsResponse>

    @GET("{year}/{round}/sprint/")
    fun getSprintResults(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ): Call<SprintResultsResponse>

    @GET("seasons/")
    fun getSeasons(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int
    ): Call<SeasonsResponse>

    @GET("{year}/races/")
    fun getSeasonRaceWeekends(
        @Path("year") year: Int,
        @Query("limit") limit: Int,
    ): Call<SeasonRaceWeekendsResponse>

    @GET("{year}/{round}/")
    fun getRaceWeekend(
        @Path("year") year: Int,
        @Path("round") round: Int,
        @Query("limit") limit: Int
    ) : Call<SeasonRaceWeekendsResponse>

    @GET("drivers/{driverId}/")
    fun getDriver(
        @Path("driverId") driverId: String
    ): Call<DriverResponse>

    @GET("constructors/{constructorId}/")
    fun getConstructor(
        @Path("constructorId") constructorId: String
    ): Call<ConstructorResponse>

    @Headers("User-Agent: $USER_AGENT")
    @GET("{id}")
    fun getWikipediaSummary(
        @Path("id") id: String
    ): Call<WikipediaSummary>
}