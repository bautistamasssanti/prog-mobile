package com.example.motorsportstats.data.f1.response.raceResults

import com.example.motorsportstats.data.f1.race.Race

data class RaceResultsResponse(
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
    val round: String,
    val Races: List<Race>
)