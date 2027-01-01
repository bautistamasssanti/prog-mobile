package com.example.motorsportstats.data.openf1

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class OpenF1Session(
    @SerializedName("session_key") val sessionKey: Int,
    @SerializedName("meeting_key") val meetingKey: Int,
    @SerializedName("session_name") val name: String,
    @SerializedName("date_start") val start: String,
    @SerializedName("is_cancelled") val isCancelled: Boolean?,
)

data class OpenF1Result(
    @SerializedName("session_key") val sessionKey: Int,
    @SerializedName("driver_number") val driverNumber: Int,
    val position: Int?,
    val duration: JsonElement?, // seconds: one number, or a list of three in a qualifying
)

data class OpenF1Driver(
    @SerializedName("session_key") val sessionKey: Int,
    @SerializedName("driver_number") val driverNumber: Int,
    @SerializedName("name_acronym") val code: String?,
    @SerializedName("last_name") val lastName: String?,
    @SerializedName("team_name") val teamName: String?,
    @SerializedName("team_colour") val teamColor: String? = null, // like "27F4D2"
) {
    val argb get() = teamColor?.toLongOrNull(16)?.or(0xFF000000)
}

data class OpenF1Stint(
    @SerializedName("driver_number") val driverNumber: Int,
    @SerializedName("stint_number") val number: Int,
    @SerializedName("lap_start") val lapStart: Int,
    @SerializedName("lap_end") val lapEnd: Int,
    val compound: String?,
)

data class OpenF1Pit(
    val date: String?, // when the car leaves the pit lane
    @SerializedName("driver_number") val driverNumber: Int,
    @SerializedName("lap_number") val lap: Int,
    @SerializedName("lane_duration") val laneSeconds: Double?, // from the entry to the exit of the pit lane
    @SerializedName("stop_duration") val stopSeconds: Double?, // only since October 2024, and not for every stop
)

/** Messages from race control: flags, safety cars, start and finish. */
data class OpenF1Message(
    val date: String,
    @SerializedName("lap_number") val lap: Int?,
    val category: String?,
    val flag: String?,
    val message: String,
    @SerializedName("session_key") val sessionKey: Int = 0,
)

data class OpenF1Weather(
    val date: String,
    @SerializedName("track_temperature") val trackTemperature: Double,
    @SerializedName("air_temperature") val airTemperature: Double,
    val rainfall: Double, // 0 or 1
)

data class OpenF1Lap(
    @SerializedName("lap_number") val number: Int,
    @SerializedName("date_start") val start: String?,
    @SerializedName("driver_number") val driverNumber: Int = 0,
    @SerializedName("lap_duration") val duration: Double? = null,
    @SerializedName("duration_sector_1") val sector1: Double? = null,
    @SerializedName("duration_sector_2") val sector2: Double? = null,
    @SerializedName("duration_sector_3") val sector3: Double? = null,
    @SerializedName("is_pit_out_lap") val isPitOut: Boolean? = null,
    @SerializedName("session_key") val sessionKey: Int = 0,
)

/** A new entry each time a driver changes position. */
data class OpenF1Position(
    val date: String,
    @SerializedName("driver_number") val driverNumber: Int,
    val position: Int,
)

data class OpenF1Overtake(
    val date: String,
    @SerializedName("overtaking_driver_number") val driverNumber: Int,
    @SerializedName("overtaken_driver_number") val passedNumber: Int,
    val position: Int,
)

/** Where a car is, about four times per second. */
data class OpenF1Location(val date: String, val x: Double, val y: Double)
