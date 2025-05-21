package com.example.motorsportstats.data.f1.qualifying

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver

data class QualifyingResult(
    val number: String = "",
    val position: String = "",
    val Driver: Driver = Driver(),
    val Constructor: Constructor = Constructor(),
    val Q1: String = "",
    val Q2: String? = "",
    val Q3: String? = "",
)
