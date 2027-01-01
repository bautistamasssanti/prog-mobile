package com.example.motorsportstats.functions

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

fun adjustDateTimeToDeviceTimeZoneString(date: String, time: String): String {
    val localDate = LocalDate.parse(date)
    val deviceZone = ZoneId.systemDefault()

    return try {
        if (time.isBlank()) {
            // Solo la fecha, sin hora
            val formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")
            localDate.format(formatter)
        } else {
            // Parsear hora y convertir a zona local
            val localTime = LocalTime.parse(time.removeSuffix("Z"))
            val utcDateTime = ZonedDateTime.of(localDate, localTime, ZoneOffset.UTC)
            val deviceDateTime = utcDateTime.withZoneSameInstant(deviceZone)

            val formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd hh:mm a")
            deviceDateTime.format(formatter)
        }
    } catch (e: DateTimeParseException) {
        // Si el time no se puede parsear, también devolvemos solo la fecha
        val formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd")
        localDate.format(formatter)
    }
}