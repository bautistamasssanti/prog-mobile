package com.example.motorsportstats.data.f1.weekend

import com.example.motorsportstats.data.f1.circuit.Circuit

data class RaceWeekend(
    val season: String = "",
    val round: String = "",
    val url: String = "",
    val raceName: String = "",
    val Circuit: Circuit = Circuit(),
    val date: String = "",
    val time: String? = "",
    val FirstPractice: Session? = null, //always happens, though it does not always return
    val SecondPractice: Session? = null, //only happens in non sprints weekends
    val ThirdPractice: Session? = null, //only happens in non sprints weekends
    val Qualifying: Session? = null, //always happens, though it does not always return
    val Sprint: Session? = null, //only happens in sprints weekends
    val SprintQualifying: Session? = null //only happens in sprints weekends
)
