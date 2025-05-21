package com.example.motorsportstats.data.f1.qualifying

import com.example.motorsportstats.data.f1.circuit.Circuit

data class QualifyingResults(
    val season: String = "",
    val round: String = "",
    val url: String = "",
    val raceName: String = "",
    val Circuit: Circuit = Circuit(),
    val date: String = "",
    val time: String = "",
    val QualifyingResults: List<QualifyingResult> = emptyList()
)
