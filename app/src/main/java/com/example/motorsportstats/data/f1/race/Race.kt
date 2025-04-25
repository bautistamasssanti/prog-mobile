package com.example.motorsportstats.data.f1.race

import com.example.motorsportstats.data.f1.circuit.Circuit

data class Race(
    val season: String = "",
    val round: String = "",
    val url: String = "",
    val raceName: String = "",
    val Circuit: Circuit = Circuit(),
    val date: String = "",
    val time: String = "",
    val Results: List<Result> = emptyList()
)
