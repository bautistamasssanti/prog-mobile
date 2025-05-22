package com.example.motorsportstats.data.f1.race

import com.example.motorsportstats.data.f1.Constructor

data class ConstructorResult(
    val constructor: Constructor = Constructor(),
    val points: String = "",
    val driverResults : List<Result> = emptyList()
)
