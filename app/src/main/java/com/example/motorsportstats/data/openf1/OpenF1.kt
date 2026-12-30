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
)
