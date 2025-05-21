package com.example.motorsportstats.data.f1.sprint

import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.race.Result

data class SprintResults(
    val season: String = "",
    val round: String = "",
    val url: String = "",
    val raceName: String = "",
    val Circuit: Circuit = Circuit(),
    val date: String = "",
    val time: String = "",
    val SprintResults: List<Result> = emptyList()
)
