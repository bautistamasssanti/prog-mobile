package com.example.motorsportstats.data.f1.response.seasons

import com.example.motorsportstats.data.f1.Season

data class SeasonsResponse(
    val MRData: MRData
)

data class MRData(
    val xmlns: String,
    val series: String,
    val url: String,
    val limit: String,
    val offset: String,
    val total: String,
    val SeasonTable: SeasonTable
)

data class SeasonTable(
    val Seasons: List<Season>
)