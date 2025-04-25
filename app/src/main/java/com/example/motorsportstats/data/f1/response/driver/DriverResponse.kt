package com.example.motorsportstats.data.f1.response.driver

import com.example.motorsportstats.data.f1.Driver

data class DriverResponse(
    val MRData: MRData
)

data class MRData(
    val xmlns: String,
    val series: String,
    val url: String,
    val limit: String,
    val offset: String,
    val total: String,
    val DriverTable: DriverTable
)

data class DriverTable(
    val driverId: String,
    val Drivers: List<Driver>
)