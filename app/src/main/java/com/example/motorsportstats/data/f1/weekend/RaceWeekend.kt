package com.example.motorsportstats.data.f1.weekend

import com.example.motorsportstats.data.f1.circuit.Circuit

data class RaceWeekend(
    val season: String,
    val round: String,
    val url: String,
    val raceName: String,
    val Circuit: Circuit,
    val date: String,
    val time: String,
    val FirstPractice: Session, //always happens
    val SecondPractice: Session?, //only happens in non sprints weekends
    val ThirdPractice: Session?, //only happens in non sprints weekends
    val Qualifying: Session, //always happens
    val Sprint: Session?, //only happens in sprints weekends
    val SprintQualifying: Session? //only happens in sprints weekends
)
