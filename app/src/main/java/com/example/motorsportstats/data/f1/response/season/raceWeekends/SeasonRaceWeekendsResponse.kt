package com.example.motorsportstats.data.f1.response.season.raceWeekends

import com.example.motorsportstats.data.f1.weekend.RaceWeekend

data class SeasonRaceWeekendsResponse(
    val MRData: MRData
)

data class MRData(
    val xmlns: String,
    val series: String,
    val url: String,
    val limit: String,
    val offset: String,
    val total: String,
    val RaceTable: RaceTable
)

data class RaceTable(
    val season: String,
    val Races: List<RaceWeekend>
)