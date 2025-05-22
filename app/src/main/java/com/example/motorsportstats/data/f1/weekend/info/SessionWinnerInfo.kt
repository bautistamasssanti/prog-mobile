package com.example.motorsportstats.data.f1.weekend.info

import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver

data class SessionWinnerInfo(
    val sessionName: String,
    val driver: Driver? = null,
    val constructor: Constructor? = null
)
