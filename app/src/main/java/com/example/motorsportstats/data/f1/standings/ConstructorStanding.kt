package com.example.motorsportstats.data.f1.standings

import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.Constructor

data class ConstructorStanding(
    val position: String = R.string.not_qualified.toString(),
    val positionText: String,
    val points: String,
    val wins: String,
    val Constructor: Constructor
)
