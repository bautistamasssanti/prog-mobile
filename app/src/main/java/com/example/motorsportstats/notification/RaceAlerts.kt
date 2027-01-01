package com.example.motorsportstats.notification

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.dao.SessionNotificationDao
import com.example.motorsportstats.data.entity.SessionNotification
import com.example.motorsportstats.data.notifications.SessionNotificationData
import com.example.motorsportstats.functions.getNewRaces
import com.example.motorsportstats.functions.getSessionAlerts
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import javax.inject.Inject

private const val DAILY_CHECK = "race_alerts"
private const val CHECK_AFTER_BOOT = "race_alerts_after_boot"
private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

/** One alarm before each session, and a daily check of the calendar that keeps them up to date. */
class RaceAlerts @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: ApiServiceImpl,
    private val saved: SessionNotificationDao,
) {
    private val work = WorkManager.getInstance(context)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    /** They are on while the daily check is waiting for its turn. */
    val isOn: Flow<Boolean> = work.getWorkInfosForUniqueWorkFlow(DAILY_CHECK).map { infos -> infos.any { !it.state.isFinished } }

    /** Throws if the calendar cannot be loaded, and they stay off. */
    suspend fun turnOn(): Unit = withContext(NonCancellable) { // leaving the screen must not stop it halfway
        update()
        val check = PeriodicWorkRequestBuilder<RaceAlertsWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(1, TimeUnit.DAYS)
            .setConstraints(online)
            .build()
        work.enqueueUniquePeriodicWork(DAILY_CHECK, ExistingPeriodicWorkPolicy.KEEP, check)
    }

    suspend fun turnOff(): Unit = withContext(NonCancellable) {
        work.cancelUniqueWork(DAILY_CHECK)
        work.cancelUniqueWork(CHECK_AFTER_BOOT)
        saved.getAllSessionNotifications().forEach { cancelAlarm(it.notificationId) }
        saved.deleteAllSessionNotifications()
    }

    /** Sets the alarms of the calendar as it is now, and returns the races that were not in the last one. */
    suspend fun update(now: Instant = Instant.now()): List<SessionNotificationData> {
        val calendar = api.getFreshCalendar(now.atOffset(ZoneOffset.UTC).year)
        if (calendar.isEmpty()) return emptyList() // not published yet
        val alerts = getSessionAlerts(calendar, now)
        val known = saved.getAllSessionNotifications()
        val withAlarm = alerts.filter { it.alertAt != null && it.alertAt > now }
        (known.map { it.notificationId } - withAlarm.map { it.id }.toSet()).forEach(::cancelAlarm)
        withAlarm.forEach(::setAlarm)
        saved.replaceAllSessionNotifications(alerts.map {
            SessionNotification(
                notificationId = it.id,
                raceName = it.raceName,
                circuitName = it.circuitName,
                season = it.season,
                round = it.round,
                notificationSessionType = it.notificationSessionType,
            )
        })
        return getNewRaces(alerts, known)
    }

    /** With the same id it replaces the alarm that was there, so a session can change its time. */
    @SuppressLint("ScheduleExactAlarm")
    private fun setAlarm(alert: SessionNotificationData) {
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("race_name", alert.raceName)
            putExtra("session_type", alert.notificationSessionType.name)
            putExtra("circuit_name", alert.circuitName)
            putExtra("round", alert.round)
            putExtra("season", alert.season)
        }
        val alarm = PendingIntent.getBroadcast(
            context, alert.id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alert.alertAt!!.toEpochMilli(), alarm)
    }

    private fun cancelAlarm(id: Int) {
        val alarm = PendingIntent.getBroadcast(
            context, id, Intent(context, NotificationReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
        ) ?: return
        alarms.cancel(alarm)
        alarm.cancel()
    }

    companion object {
        /** Android forgets the alarms when the phone restarts. */
        fun checkAfterBoot(context: Context) {
            val check = OneTimeWorkRequestBuilder<RaceAlertsWorker>().setConstraints(online).build()
            WorkManager.getInstance(context).enqueueUniqueWork(CHECK_AFTER_BOOT, ExistingWorkPolicy.REPLACE, check)
        }
    }
}
