package com.example.motorsportstats.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.motorsportstats.MainActivity
import com.example.motorsportstats.R
import com.example.motorsportstats.data.notifications.NotificationSession

const val notificationChannelID = "f1_session_notification_channel"

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // Extraer datos del Intent
        val raceName = intent.getStringExtra("race_name") ?: "F1 Race"
        val sessionTypeString = intent.getStringExtra("session_type") ?: "RACE"
        val circuitName = intent.getStringExtra("circuit_name") ?: "Circuit"
        val round = intent.getStringExtra("round") ?: "1"
        val season = intent.getStringExtra("season") ?: "1950"

        // Convertir string a enum
        val sessionType = try {
            NotificationSession.valueOf(sessionTypeString)
        } catch (e: Exception) {
            NotificationSession.RACE
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notificationContent = buildNotificationContent(
            context = context,
            sessionType = sessionType,
            raceName = raceName,
            circuitName = circuitName,
            round = round
        )

        val notification = NotificationCompat.Builder(context, notificationChannelID)
            .setContentTitle(notificationContent.title)
            .setContentText(notificationContent.text)
            .setSmallIcon(R.mipmap.launcher_round)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val notificationId = generateNotificationId(season, round, sessionTypeString)
        notificationManager.notify(notificationId, notification)
    }

    private fun buildNotificationContent(
        context: Context,
        sessionType: NotificationSession,
        raceName: String,
        circuitName: String,
        round: String
    ): NotificationContent {
        return when (sessionType) {
            NotificationSession.RACE -> NotificationContent(
                title = "${context.getString(R.string.round)} $round ${context.getString(R.string.starting_soon).lowercase()}",
                text = "$raceName ${context.getString(R.string.starts_in).lowercase()}",
            )
            NotificationSession.QUALIFYING -> NotificationContent(
                title = "$raceName ${context.getString(R.string.qualifying).lowercase()} ${context.getString(R.string.starting_soon).lowercase()}",
                text = "${context.getString(R.string.qualifying)} ${context.getString(R.string.at).lowercase()} $circuitName ${context.getString(R.string.starts_in).lowercase()}",
            )
            NotificationSession.SPRINT -> NotificationContent(
                title = "${context.getString(R.string.sprint_race)} ${context.getString(R.string.starting_soon).lowercase()}",
                text = "$raceName ${context.getString(R.string.sprint_race).lowercase()} ${context.getString(R.string.starts_in).lowercase()}",
            )
            NotificationSession.SPRINT_QUALIFYING -> NotificationContent(
                title = "${context.getString(R.string.sprint_qualifying)} ${context.getString(R.string.starting_soon).lowercase()}",
                text = "${context.getString(R.string.sprint_qualifying)} ${context.getString(R.string.at).lowercase()} $circuitName ${context.getString(R.string.starts_in).lowercase()}",
            )
            NotificationSession.FREE_PRACTICE1 -> NotificationContent(
                title = "$raceName ${context.getString(R.string.race_weekend).lowercase()} ${context.getString(R.string.starting_soon).lowercase()}",
                text = "${context.getString(R.string.FP1_shortened)} ${context.getString(R.string.starts_in).lowercase()}",
            )
            NotificationSession.FREE_PRACTICE2 -> NotificationContent(
                title = "$raceName ${context.getString(R.string.session).lowercase()} ${context.getString(R.string.starting_soon).lowercase()}",
                text = "${context.getString(R.string.FP2_shortened)} ${context.getString(R.string.starts_in).lowercase()}",
            )
            NotificationSession.FREE_PRACTICE3 -> NotificationContent(
                title = "$raceName ${context.getString(R.string.session).lowercase()} ${context.getString(R.string.starting_soon).lowercase()}",
                text = "${context.getString(R.string.FP3_shortened)} ${context.getString(R.string.starts_in).lowercase()}",
            )
        }
    }

    private fun generateNotificationId(season: String, round: String, sessionType: String): Int {
        return "${season}_${round}_${sessionType}".hashCode()
    }

    private data class NotificationContent(
        val title: String,
        val text: String,
    )
}