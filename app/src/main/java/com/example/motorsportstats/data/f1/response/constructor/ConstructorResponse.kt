package com.example.motorsportstats.data.f1.response.constructor

import com.example.motorsportstats.data.f1.Constructor

data class ConstructorResponse(
    val MRData: MRData
)

data class MRData(
    val xmlns: String,
    val series: String,
    val url: String,
    val limit: String,
    val offset: String,
    val total: String,
    val ConstructorTable: ConstructorTable
)

data class ConstructorTable(
    val constructorId: String,
    val Constructors: List<Constructor>
)