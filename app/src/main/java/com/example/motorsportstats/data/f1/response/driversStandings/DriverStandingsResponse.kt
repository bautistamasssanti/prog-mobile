package com.example.motorsportstats.data.f1.response.driversStandings

import com.example.motorsportstats.data.f1.standings.DriverStanding

data class DriverStandingsResponse(
    val MRData: MRData
)

data class MRData(
    val xmlns: String,
    val series: String,
    val url: String,
    val limit: Int,
    val offset: Int,
    val total: Int,
    val StandingsTable: StandingsTable
)

data class StandingsTable(
    val season: String,
    val round: String,
    val StandingsLists: List<StandingsList>
)

data class StandingsList(
    val season: String,
    val round: String,
    val DriverStandings: List<DriverStanding>
)