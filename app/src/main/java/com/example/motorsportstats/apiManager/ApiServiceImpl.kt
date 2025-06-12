package com.example.motorsportstats.apiManager

import android.content.Context
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.standings.DriverStanding
import retrofit.Call
import retrofit.Callback
import retrofit.GsonConverterFactory
import retrofit.Retrofit
import javax.inject.Inject
import android.widget.Toast
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.Season
import com.example.motorsportstats.data.f1.qualifying.QualifyingResults
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.response.constructor.ConstructorResponse
import com.example.motorsportstats.data.f1.standings.ConstructorStanding
import com.example.motorsportstats.data.f1.response.constructorsStandings.ConstructorStandingsResponse
import com.example.motorsportstats.data.f1.response.driver.DriverResponse
import com.example.motorsportstats.data.f1.response.driversStandings.DriverStandingsResponse
import com.example.motorsportstats.data.f1.response.lastRound.LastRoundResponse
import com.example.motorsportstats.data.f1.response.qualifyingResults.QualifyingResultsResponse
import com.example.motorsportstats.data.f1.response.raceResults.RaceResultsResponse
import com.example.motorsportstats.data.f1.response.season.raceWeekends.SeasonRaceWeekendsResponse
import com.example.motorsportstats.data.f1.response.seasons.SeasonsResponse
import com.example.motorsportstats.data.f1.response.sprintResults.SprintResultsResponse
import com.example.motorsportstats.data.f1.sprint.SprintResults
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.wikipedia.WikipediaSummary

class ApiServiceImpl @Inject constructor(){

    // API limit
    private val limit = 100

    fun getDriverStandings(
        year: Int,
        context: Context,
        onSuccess: (List<DriverStanding>) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val allDriverStandings = mutableListOf<DriverStanding>()

        fun fetchPage(offset: Int) {
            val call: Call<DriverStandingsResponse> = service.getSeasonDriverStandings(year, limit, offset)

            call.enqueue(object : Callback<DriverStandingsResponse> {
                override fun onResponse(
                    response: retrofit.Response<DriverStandingsResponse>,
                    retrofit: Retrofit?
                ) {
                    if (response.isSuccess) {
                        val responseBody: DriverStandingsResponse = response.body()
                        val driverStandings = responseBody
                            .MRData
                            .StandingsTable
                            .StandingsLists[0].DriverStandings

                        if (driverStandings.isNotEmpty()) {
                            allDriverStandings.addAll(driverStandings)

                            // Verificar si hay más datos para traer
                            val total = response.body().MRData.total
                            if (allDriverStandings.size < total) {
                                fetchPage(allDriverStandings.size) // Llamar a la siguiente página
                            } else {
                                loadingFinished()
                                onSuccess(allDriverStandings) // Devolver todos los datos
                            }
                        } else {
                            loadingFinished()
                            onFail()
                        }
                    } else {
                        loadingFinished()
                        onFail()
                    }
                }

                override fun onFailure(t: Throwable) {
                    Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                    loadingFinished()
                    onFail()
                }
            })
        }

        // Iniciar la primera llamada con offset 0
        fetchPage(0)
    }

    fun getRoundDriverStandings(
        year: Int,
        round: Int,
        context: Context,
        onSuccess: (List<DriverStanding>) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<DriverStandingsResponse> = service.getRoundDriverStandings(year, round, limit)

        call.enqueue(object : Callback<DriverStandingsResponse> {
            override fun onResponse(
                response: retrofit.Response<DriverStandingsResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody: DriverStandingsResponse = response.body()
                    val driverStandings = responseBody.MRData.StandingsTable.StandingsLists[0].DriverStandings

                    if (driverStandings.isNotEmpty()) {
                        onSuccess(driverStandings)
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getConstructorStandings(
        year: Int,
        context: Context,
        onSuccess: (List<ConstructorStanding>) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<ConstructorStandingsResponse> = service.getSeasonConstructorStandings(year, limit)

        call.enqueue(object : Callback<ConstructorStandingsResponse> {
            override fun onResponse(
                response: retrofit.Response<ConstructorStandingsResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody: ConstructorStandingsResponse = response.body()
                    val constructorStandings = responseBody.MRData.StandingsTable.StandingsLists[0].ConstructorStandings

                    if (constructorStandings.isNotEmpty()) {
                        onSuccess(constructorStandings)
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getRoundConstructorStandings(
        year: Int,
        round: Int,
        context: Context,
        onSuccess: (List<ConstructorStanding>) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<ConstructorStandingsResponse> = service.getRoundConstructorStandings(year, round, limit)

        call.enqueue(object : Callback<ConstructorStandingsResponse> {
            override fun onResponse(
                response: retrofit.Response<ConstructorStandingsResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody: ConstructorStandingsResponse = response.body()
                    val constructorStandings = responseBody.MRData.StandingsTable.StandingsLists[0].ConstructorStandings

                    if (constructorStandings.isNotEmpty()) {
                        onSuccess(constructorStandings)
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getLastRoundResponse(
        context: Context,
        onSuccess: (Race) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<LastRoundResponse> = service.getLastRoundResults(limit)

        call.enqueue(object : Callback<LastRoundResponse> {
            override fun onResponse(
                response: retrofit.Response<LastRoundResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody: LastRoundResponse = response.body()
                    if(responseBody.MRData.RaceTable.Races.isNotEmpty()){
                        onSuccess(responseBody.MRData.RaceTable.Races[0])
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getSeasons(
        context: Context,
        onSuccess: (List<Season>) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val allSeasons = mutableListOf<Season>()

        fun fetchPage(offset: Int) {
            val call: Call<SeasonsResponse> = service.getSeasons(limit, offset)

            call.enqueue(object : Callback<SeasonsResponse> {
                override fun onResponse(
                    response: retrofit.Response<SeasonsResponse>,
                    retrofit: Retrofit?
                ) {
                    if (response.isSuccess) {
                        val responseBody: SeasonsResponse = response.body()
                        val seasons = responseBody.MRData.SeasonTable.Seasons

                        if (seasons.isNotEmpty()) {
                            allSeasons.addAll(seasons)

                            // Verificar si hay más datos para traer
                            val total = response.body().MRData.total.toInt()
                            if (allSeasons.size < total) {
                                fetchPage(allSeasons.size) // Llamar a la siguiente página
                            } else {
                                loadingFinished()
                                onSuccess(allSeasons) // Devolver todos los datos
                            }
                        } else {
                            loadingFinished()
                            onFail()
                        }
                    } else {
                        loadingFinished()
                        onFail()
                    }
                }

                override fun onFailure(t: Throwable) {
                    Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                    loadingFinished()
                    onFail()
                }
            })
        }

        fetchPage(0)
    }

    fun getSeasonRaceWeekends(
        year: Int,
        context: Context,
        onSuccess: (List<RaceWeekend>) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<SeasonRaceWeekendsResponse> = service.getSeasonRaceWeekends(year, limit)

        call.enqueue(object : Callback<SeasonRaceWeekendsResponse> {
            override fun onResponse(
                response: retrofit.Response<SeasonRaceWeekendsResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody = response.body()
                    if (responseBody != null) {
                        val raceWeekends = responseBody.MRData.RaceTable.Races
                        onSuccess(raceWeekends)
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getRaceWeekend(
        year: Int,
        round: Int,
        context: Context,
        onSuccess: (RaceWeekend) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<SeasonRaceWeekendsResponse> = service.getRaceWeekend(year, round, limit)

        call.enqueue(object : Callback<SeasonRaceWeekendsResponse> {
            override fun onResponse(
                response: retrofit.Response<SeasonRaceWeekendsResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody = response.body()
                    if (responseBody != null) {
                        val raceWeekends = responseBody.MRData.RaceTable.Races.first()
                        onSuccess(raceWeekends)
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getRaceResults(
        year: Int,
        round: Int,
        context: Context,
        onSuccess: (Race) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<RaceResultsResponse> = service.getRaceResults(year, round, limit)

        call.enqueue(object : Callback<RaceResultsResponse> {
            override fun onResponse(
                response: retrofit.Response<RaceResultsResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody: RaceResultsResponse = response.body()
                    if(responseBody.MRData.RaceTable.Races.isNotEmpty()){
                        onSuccess(responseBody.MRData.RaceTable.Races[0])
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getQualifyingResults(
        year: Int,
        round: Int,
        context: Context,
        onSuccess: (QualifyingResults) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<QualifyingResultsResponse> = service.getQualifyingResults(year, round, limit)

        call.enqueue(object : Callback<QualifyingResultsResponse> {
            override fun onResponse(
                response: retrofit.Response<QualifyingResultsResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody: QualifyingResultsResponse = response.body()
                    if (responseBody.MRData.RaceTable.Races.isNotEmpty()) {
                        onSuccess(responseBody.MRData.RaceTable.Races[0])
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getSprintResults(
        year: Int,
        round: Int,
        context: Context,
        onSuccess: (SprintResults) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<SprintResultsResponse> = service.getSprintResults(year, round, limit)

        call.enqueue(object : Callback<SprintResultsResponse> {
            override fun onResponse(
                response: retrofit.Response<SprintResultsResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody: SprintResultsResponse = response.body()
                    if (responseBody.MRData.RaceTable.Races.isNotEmpty()) {
                        onSuccess(responseBody.MRData.RaceTable.Races[0])
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getDriverLastRaces(
        driverId: String,
        amountOfRounds: Int,
        context: Context,
        onSuccess: (List<Race>) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit,
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        // fisrt request to obtain the amount of races the driver has participated in
        val firstCall: Call<RaceResultsResponse> = service.getDriverResults(driverId, 1, 0)
        firstCall.enqueue(object : Callback<RaceResultsResponse> {
            override fun onResponse(
                response: retrofit.Response<RaceResultsResponse>,
                retrofit: Retrofit?
            ) {
                if (response.isSuccess) {
                    val total = response.body().MRData.total
                    val offset = (total.toInt() - amountOfRounds).coerceAtLeast(0)
                    // second request to obtain the last races he participated in
                    val lastResultsCall = service.getDriverResults(driverId, amountOfRounds, offset)
                    lastResultsCall.enqueue(object : Callback<RaceResultsResponse> {
                        override fun onResponse(
                            response: retrofit.Response<RaceResultsResponse>,
                            retrofit: Retrofit?
                        ) {
                            loadingFinished()
                            if (response.isSuccess && response.body().MRData.RaceTable.Races.isNotEmpty()) {
                                onSuccess(response.body().MRData.RaceTable.Races)
                            } else {
                                onFail()
                            }
                        }
                        override fun onFailure(t: Throwable) {
                            Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                            loadingFinished()
                            onFail()
                        }
                    })
                } else {
                    loadingFinished()
                    onFail()
                }
            }
            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getDriver(
        driverId: String,
        context: Context,
        onSuccess: (Driver) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<DriverResponse> = service.getDriver(driverId)

        call.enqueue(object : Callback<DriverResponse> {
            override fun onResponse(
                response: retrofit.Response<DriverResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody = response.body()
                    if (responseBody != null) {
                        val driver = responseBody.MRData.DriverTable.Drivers[0]
                        onSuccess(driver)
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getConstructor(
        constructorId: String,
        context: Context,
        onSuccess: (Constructor) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.base_f1_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<ConstructorResponse> = service.getConstructor(constructorId)

        call.enqueue(object : Callback<ConstructorResponse> {
            override fun onResponse(
                response: retrofit.Response<ConstructorResponse>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody = response.body()
                    if (responseBody != null) {
                        val constructor = responseBody.MRData.ConstructorTable.Constructors.firstOrNull()
                        if (constructor != null) {
                            onSuccess(constructor)
                        } else {
                            onFail()
                        }
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }

    fun getWikipediaThumbnailUrl(
        id: String,
        context: Context,
        onSuccess: (String) -> Unit,
        onFail: () -> Unit,
        loadingFinished: () -> Unit
    ) {
        val retrofit = Retrofit.Builder()
            .baseUrl(context.getString(R.string.wikipedia_summary_url))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val service: ApiService = retrofit.create(ApiService::class.java)

        val call: Call<WikipediaSummary> = service.getWikipediaSummary(id)

        call.enqueue(object : Callback<WikipediaSummary> {
            override fun onResponse(
                response: retrofit.Response<WikipediaSummary>,
                retrofit: Retrofit?
            ) {
                loadingFinished()
                if (response.isSuccess) {
                    val responseBody = response.body()
                    if (responseBody != null) {
                        val thumbnailUrl = responseBody.thumbnail?.source
                        if (thumbnailUrl != null) {
                            onSuccess(thumbnailUrl)
                        } else {
                            onFail()
                        }
                    } else {
                        onFail()
                    }
                } else {
                    onFail()
                }
            }

            override fun onFailure(t: Throwable) {
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_LONG).show()
                loadingFinished()
                onFail()
            }
        })
    }
}