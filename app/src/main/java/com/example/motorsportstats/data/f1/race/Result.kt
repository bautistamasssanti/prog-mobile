package com.example.motorsportstats.data.f1.race

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver

data class Result(
    val number: String,
    val position: String,
    val positionText: String,
    val points: String,
    val Driver: Driver,
    val Constructor: Constructor,
    val grid: String,
    val laps: String,
    val status: String,
    val Time: Time?,
    val FastestLap: FastestLap?
)
