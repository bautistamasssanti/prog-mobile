package com.example.motorsportstats.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.motorsportstats.MainActivity
import com.example.motorsportstats.R
import com.example.motorsportstats.data.notifications.SessionNotificationData
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

private const val MAX_RETRIES = 3

class RaceAlertsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun raceAlerts(): RaceAlerts
    }

    override suspend fun doWork(): Result {
        val alerts = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java).raceAlerts()
        if (!alerts.isOn.first()) return Result.success() // the phone restarted with the alerts off
        return try {
            val newRaces = alerts.update()
            if (newRaces.isNotEmpty()) showNewRaces(applicationContext, newRaces)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure() // the daily one comes back tomorrow
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) RaceAlerts.checkAfterBoot(context)
    }
}

/** Opens the season when touched. */
fun showNewRaces(context: Context, races: List<SessionNotificationData>) {
    val season = races.first().season.toInt()
    val names = races.joinToString { it.raceName }
    val (title, text) = when {
        races.any { it.round == "1" } ->
            context.getString(R.string.calendar_is_out, season) to context.getString(R.string.calendar_races, races.size, races.first().raceName)
        races.size == 1 -> context.getString(R.string.new_race, season) to names
        else -> context.getString(R.string.new_races, races.size, season) to names
    }
    val openSeason = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        putExtra(MainActivity.OPEN_SEASON, season)
    }
    val notification = NotificationCompat.Builder(context, notificationChannelID)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setSmallIcon(R.mipmap.launcher_foreground)
        .setContentIntent(
            // The alerts of the sessions use the request code 0
            PendingIntent.getActivity(context, season, openSeason, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        )
        .setAutoCancel(true)
        .build()
    context.getSystemService(NotificationManager::class.java).notify(season, notification)
}
