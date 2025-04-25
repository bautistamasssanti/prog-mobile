package com.example.motorsportstats.data.f1.standings

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver

data class DriverStanding (
    val position: String,
    val positionText: String,
    val points: String,
    val wins: String,
    val Driver: Driver,
    val Constructors: List<Constructor>
)