package com.example.motorsportstats.functions

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

fun hasDateTimePassed(adjustedDateTime: ZonedDateTime): Boolean {
    val now = ZonedDateTime.now(ZoneId.systemDefault()) // Hora actual en la zona del dispositivo
    return adjustedDateTime.isBefore(now)
}

fun adjustDateTime(date: String, time: String, offsetHours: Int = 0): ZonedDateTime {
    val localDate = LocalDate.parse(date)
    val localTime = LocalTime.parse(time.removeSuffix("Z")) // Quita la 'Z' del final si está
    val utcDateTime = ZonedDateTime.of(localDate, localTime, ZoneOffset.UTC)
    return utcDateTime.plusHours(offsetHours.toLong()) // Aplica el corrimiento manual
}

fun adjustDateTimeToDeviceTimeZoneString(date: String, time: String): String {
    val localDate = LocalDate.parse(date)
    val localTime = LocalTime.parse(time.removeSuffix("Z"))
    val utcDateTime = ZonedDateTime.of(localDate, localTime, ZoneOffset.UTC)
    val deviceZone = ZoneId.systemDefault()
    val deviceDateTime = utcDateTime.withZoneSameInstant(deviceZone)

    val formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd hh:mm a") // hh para 12h + a para AM/PM
    return deviceDateTime.format(formatter)
}