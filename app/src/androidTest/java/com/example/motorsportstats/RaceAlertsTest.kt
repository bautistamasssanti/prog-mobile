package com.example.motorsportstats

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.motorsportstats.apiManager.ApiService
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.f1.response.season.raceWeekends.SeasonRaceWeekendsResponse
import com.example.motorsportstats.data.notifications.NotificationSession
import com.example.motorsportstats.data.notifications.notificationId
import com.example.motorsportstats.notification.NotificationReceiver
import com.example.motorsportstats.notification.RaceAlerts
import com.example.motorsportstats.notification.RaceAlertsButton
import com.example.motorsportstats.storage.MotorsportStatsDatabase
import com.google.gson.Gson
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import java.lang.reflect.Proxy
import java.time.Instant

class RaceAlertsTest {
    @get:Rule val rule = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    // In memory and in a far year, so the alerts of the app on this phone are not touched
    private val database = Room.inMemoryDatabaseBuilder(context, MotorsportStatsDatabase::class.java).build()
    private val now = Instant.parse("2099-01-01T00:00:00Z")
    private var calendar: String? = ""
    private lateinit var alerts: RaceAlerts

    private fun race(round: Int, name: String, time: String? = "04:00:00Z") =
        """{"season":"2099","round":"$round","raceName":"$name","Circuit":{"circuitName":"c"},"date":"2099-03-0$round"${time?.let { ""","time":"$it"""" }.orEmpty()}}"""

    private val notUsed = Proxy.newProxyInstance(ApiService::class.java.classLoader, arrayOf(ApiService::class.java)) { _, method, _ ->
        error(method.name)
    } as ApiService

    @Before fun start() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val api = object : ApiService by notUsed {
            override suspend fun getSeasonRaceWeekends(year: Int, limit: Int, cacheControl: String?): SeasonRaceWeekendsResponse {
                val races = calendar ?: throw IOException()
                return Gson().fromJson("""{"MRData":{"RaceTable":{"Races":[$races]}}}""", SeasonRaceWeekendsResponse::class.java)
            }
        }
        alerts = RaceAlerts(context, ApiServiceImpl(api), database.sessionNotificationDao())
    }

    @After fun stop() {
        runBlocking { alerts.turnOff() }
        database.close()
    }

    private fun hasAlarm(round: Int) = PendingIntent.getBroadcast(
        context, notificationId("2099", "$round", NotificationSession.RACE.name), Intent(context, NotificationReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
    ) != null

    private fun update() = runBlocking { alerts.update(now).map { it.raceName } }

    @Test fun new_races_are_told_once_and_get_their_alarm() {
        assertEquals(emptyList<String>(), update()) // the calendar is not out
        calendar = race(1, "A")
        assertEquals(listOf("A"), update())
        assertEquals(emptyList<String>(), update())
        calendar = race(1, "A") + "," + race(2, "B", time = null)
        assertEquals(listOf("B"), update())
        assertEquals(listOf(true, false), listOf(hasAlarm(1), hasAlarm(2)))
        calendar = race(1, "A") + "," + race(2, "B") // now with its time
        assertEquals(emptyList<String>(), update())
        assertEquals(listOf(true, true), listOf(hasAlarm(1), hasAlarm(2)))
    }

    @Test fun a_cancelled_race_loses_its_alarm() {
        calendar = race(1, "A") + "," + race(2, "B")
        update()
        calendar = race(1, "B")
        assertEquals(emptyList<String>(), update())
        assertEquals(listOf(true, false), listOf(hasAlarm(1), hasAlarm(2)))
    }

    @Test fun turning_them_off_leaves_nothing() = runBlocking {
        calendar = race(1, "A")
        update()
        alerts.turnOn()
        alerts.turnOn()
        assertEquals(true, alerts.isOn.first())
        assertEquals(1, WorkManager.getInstance(context).getWorkInfosForUniqueWork("race_alerts").get().size)
        alerts.turnOff()
        assertEquals(listOf(false, false), listOf(alerts.isOn.first(), hasAlarm(1)))
        assertEquals(0, database.sessionNotificationDao().getAllSessionNotifications().size)
    }

    @Test fun without_connection_they_stay_off() {
        calendar = null
        assertThrows(IOException::class.java) { runBlocking { alerts.turnOn() } }
        assertEquals(false, runBlocking { alerts.isOn.first() })
    }

    @Test fun the_button_says_if_they_are_on() {
        var taps = 0
        rule.setContent { RaceAlertsButton(isOn = true, isLoading = false, isError = false, enabled = true) { taps++ } }
        rule.onNodeWithText("Race alerts: on").performClick()
        assertEquals(1, taps)
    }

    @Test fun without_permission_the_button_is_disabled() {
        rule.setContent { RaceAlertsButton(isOn = false, isLoading = false, isError = false, enabled = false) {} }
        rule.onNodeWithText("Race alerts: off").assertIsNotEnabled()
    }
}
