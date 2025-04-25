package com.example.motorsportstats.data.f1.circuit

data class Circuit(
    val circuitId: String = "",
    val url: String = "",
    val circuitName: String = "",
    val Location: Location = Location()
)
