package com.example.motorsportstats.notification

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import com.example.motorsportstats.R
import com.example.motorsportstats.apiManager.ApiServiceImpl
import com.example.motorsportstats.data.entity.SessionNotification
import com.example.motorsportstats.data.f1.race.Race
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.data.f1.weekend.Session
import com.example.motorsportstats.data.notifications.SessionNotificationData
import com.example.motorsportstats.data.notifications.NotificationSession
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.example.motorsportstats.functions.adjustDateTimeToDeviceTimeZoneString
import com.example.motorsportstats.storage.MotorsportStatsDatabase
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@HiltViewModel
class ScheduleNotificationViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceImpl: ApiServiceImpl,
): ViewModel() {

    private val database = MotorsportStatsDatabase.getDatabase(context)
    val savedNotifications = database.sessionNotificationDao().getAllSessionNotifications().asFlow()

    private var _lastRace = MutableStateFlow(Race())

    private var _seasonRaceWeekends = MutableStateFlow(listOf<RaceWeekend>())

    private var _isLoadingSessionNotifications = MutableStateFlow(false)
    val isLoadingSessionNotifications = _isLoadingSessionNotifications

    private var _showLoadingSessionNotificationsRetry = MutableStateFlow(false)
    val showLoadingSessionNotificationsRetry = _showLoadingSessionNotificationsRetry

    private var _notificationSchedulingStatus = MutableStateFlow("")
    val notificationSchedulingStatus = _notificationSchedulingStatus

    private var _scheduledNotificationsCount = MutableStateFlow(0)
    val scheduledNotificationsCount = _scheduledNotificationsCount

    @SuppressLint("ScheduleExactAlarm")
    fun scheduleSessionNotifications() {
//        scheduleTestNotification()
        viewModelScope.launch {
            _isLoadingSessionNotifications.emit(true)
            _showLoadingSessionNotificationsRetry.emit(false)
            _notificationSchedulingStatus.emit(context.getString(R.string.fetching_data))
            try {
                val lastRaceDeferred = async { getLastRace() }
                lastRaceDeferred.await()
                val lastRace = _lastRace.first { it.season.isNotEmpty() }
                val seasonsRaceWeekendsDeferred = async { getSeasonRaceWeekends(lastRace.season.toInt()) }
                seasonsRaceWeekendsDeferred.await()
                val seasonRaceWeekends = _seasonRaceWeekends.first { it.isNotEmpty() }
                val notificationsToSchedule = getUpcomingNotifications(
                    raceWeekends = seasonRaceWeekends,
                    lastRoundNumber = lastRace.round.toIntOrNull() ?: 0
                )
                if (notificationsToSchedule.isNotEmpty()) {
                    _notificationSchedulingStatus.emit(context.getString(R.string.saving_notifications))
                    scheduleSessionsNotifications(notificationsToSchedule)
                    _notificationSchedulingStatus.emit(context.getString(R.string.notifications_saved))
                } else {
                    _notificationSchedulingStatus.emit(context.getString(R.string.no_notifications))
                }
            } catch (e: Exception) {
                _showLoadingSessionNotificationsRetry.emit(true)
                _notificationSchedulingStatus.emit(context.getString(R.string.load_error_message))
            } finally {
                _isLoadingSessionNotifications.emit(false)
            }
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleSessionsNotifications(notifications: List<SessionNotificationData>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        notifications.forEachIndexed { index, notificationData ->
            // Crear Intent específico para cada notificación
            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("race_name", notificationData.raceName)
                putExtra("session_type", notificationData.notificationSessionType.name)
                putExtra("circuit_name", notificationData.circuitName)
                putExtra("round", notificationData.round)
                putExtra("season", notificationData.season)
            }

            val notificationId = generateNotificationId(notificationData)
            // PendingIntent único para cada notificación
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            // Calcular el tiempo de la notificación (15 minutos antes de la sesión)
            val sessionTime = parseSessionDateTime(notificationData.sessionDate)
            val notificationTime = sessionTime - (15 * 60 * 1000)

            // OInly program if notification is in the future(covering cases where is triggered during a race weekend)
            if (notificationTime > System.currentTimeMillis()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    notificationTime,
                    pendingIntent
                )
                viewModelScope.launch {
                    try {
                        val exists = PendingIntent.getBroadcast(
                            context,
                            notificationId,
                            intent,
                            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                        ) != null
                        if (exists) {
                            database.sessionNotificationDao().addSessionNotification(
                                SessionNotification(
                                    notificationId = notificationId,
                                    raceName = notificationData.raceName,
                                    circuitName = notificationData.circuitName,
                                    season = notificationData.season,
                                    round = notificationData.round,
                                    notificationSessionType = notificationData.notificationSessionType
                                )
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun generateNotificationId(sessionNotificationData: SessionNotificationData): Int {
        return "${sessionNotificationData.season}_${sessionNotificationData.round}_${sessionNotificationData.notificationSessionType.name}".hashCode()
    }

    private fun parseSessionDateTime(session: Session): Long {
        return try {
            val timeToUse = session.time ?: "00:00:00Z"

            val formattedDateTime = adjustDateTimeToDeviceTimeZoneString(session.date, timeToUse)

            val formatter = if (timeToUse == "00:00:00Z") {
                DateTimeFormatter.ofPattern("yyyy/MM/dd")
            } else {
                DateTimeFormatter.ofPattern("yyyy/MM/dd hh:mm a")
            }

            val parsedDateTime = if (timeToUse == "00:00:00Z") {
                LocalDate.parse(formattedDateTime, formatter).atStartOfDay(ZoneId.systemDefault())
            } else {
                LocalDateTime.parse(formattedDateTime, formatter).atZone(ZoneId.systemDefault())
            }

            parsedDateTime.toInstant().toEpochMilli()

        } catch (e: Exception) {
            // En caso de error, devolver timestamp actual + 1 hora como fallback
            System.currentTimeMillis() + (60 * 60 * 1000)
        }
    }

    private fun getLastRace() {
        viewModelScope.launch {
            _lastRace.emit(Race())// Reset last race
        }
        apiServiceImpl.getLastRoundResponse(
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _lastRace.emit(it)
                }
            },
            onFail = {
                _showLoadingSessionNotificationsRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getSeasonRaceWeekends(year: Int) {
        viewModelScope.launch {
            _seasonRaceWeekends.emit(listOf()) // Reset race weekends
        }
        apiServiceImpl.getSeasonRaceWeekends(
            year = year,
            context = context,
            onSuccess = {
                viewModelScope.launch {
                    _seasonRaceWeekends.emit(it)
                }
            },
            onFail = {
                _showLoadingSessionNotificationsRetry.value = true
            },
            loadingFinished = {
            }
        )
    }

    private fun getUpcomingNotifications(
        raceWeekends: List<RaceWeekend>,
        lastRoundNumber: Int
    ): List<SessionNotificationData> {
        return raceWeekends
            .filter { it.round.toIntOrNull()?.let { round -> round > lastRoundNumber } == true }
            .flatMap { weekend ->
                val sessions = mutableListOf<SessionNotificationData>()

                if (weekend.date.isNotEmpty() && weekend.time != null) {
                    sessions.add(
                        SessionNotificationData(
                            raceName = weekend.raceName,
                            season = weekend.season,
                            round = weekend.round,
                            circuitName = weekend.Circuit.circuitName,
                            notificationSessionType = NotificationSession.RACE,
                            sessionDate = Session(date = weekend.date, time = weekend.time)
                        )
                    )
                }

                weekend.FirstPractice?.let {
                    sessions.add(
                        SessionNotificationData(
                            raceName = weekend.raceName,
                            season = weekend.season,
                            round = weekend.round,
                            circuitName = weekend.Circuit.circuitName,
                            notificationSessionType = NotificationSession.FREE_PRACTICE1,
                            sessionDate = it
                        )
                    )
                }

                weekend.SecondPractice?.let {
                    sessions.add(
                        SessionNotificationData(
                            raceName = weekend.raceName,
                            season = weekend.season,
                            round = weekend.round,
                            circuitName = weekend.Circuit.circuitName,
                            notificationSessionType = NotificationSession.FREE_PRACTICE2,
                            sessionDate = it
                        )
                    )
                }

                weekend.ThirdPractice?.let {
                    sessions.add(
                        SessionNotificationData(
                            raceName = weekend.raceName,
                            season = weekend.season,
                            round = weekend.round,
                            circuitName = weekend.Circuit.circuitName,
                            notificationSessionType = NotificationSession.FREE_PRACTICE3,
                            sessionDate = it
                        )
                    )
                }

                weekend.Qualifying?.let {
                    sessions.add(
                        SessionNotificationData(
                            raceName = weekend.raceName,
                            season = weekend.season,
                            round = weekend.round,
                            circuitName = weekend.Circuit.circuitName,
                            notificationSessionType = NotificationSession.QUALIFYING,
                            sessionDate = it
                        )
                    )
                }

                weekend.Sprint?.let {
                    sessions.add(
                        SessionNotificationData(
                            raceName = weekend.raceName,
                            season = weekend.season,
                            round = weekend.round,
                            circuitName = weekend.Circuit.circuitName,
                            notificationSessionType = NotificationSession.SPRINT,
                            sessionDate = it
                        )
                    )
                }

                weekend.SprintQualifying?.let {
                    sessions.add(
                        SessionNotificationData(
                            raceName = weekend.raceName,
                            season = weekend.season,
                            round = weekend.round,
                            circuitName = weekend.Circuit.circuitName,
                            notificationSessionType = NotificationSession.SPRINT_QUALIFYING,
                            sessionDate = it
                        )
                    )
                }
                sessions
            }
    }

//    fun scheduleTestNotification() {
//        viewModelScope.launch {
//            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
//            val notificationData = SessionNotificationData(
//                raceName = "Test Race",
//                season = "2024",
//                round = "0",
//                circuitName = "Test Circuit",
//                notificationSessionType = NotificationSession.RACE,
//                sessionDate = Session(date = "2024/01/01", time = "00:00:00Z")
//            )
//            val intent = Intent(context, NotificationReceiver::class.java).apply {
//                putExtra("race_name", notificationData.raceName)
//                putExtra("session_type", notificationData.notificationSessionType.name)
//                putExtra("circuit_name", notificationData.circuitName)
//                putExtra("round", notificationData.round)
//                putExtra("season", notificationData.season)
//            }
//            val notificationId = generateNotificationId(notificationData)
//            val pendingIntent = PendingIntent.getBroadcast(
//                context,
//                notificationId,
//                intent,
//                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
//            )
//            val triggerTime = System.currentTimeMillis() + 5000 // 5 segundos
//            alarmManager.setExactAndAllowWhileIdle(
//                AlarmManager.RTC_WAKEUP,
//                triggerTime,
//                pendingIntent
//            )
//            try {
//                database.sessionNotificationDao().addSessionNotification(
//                    SessionNotification(
//                        notificationId = notificationId,
//                        raceName = notificationData.raceName,
//                        circuitName = notificationData.circuitName,
//                        season = notificationData.season,
//                        round = notificationData.round,
//                        notificationSessionType = notificationData.notificationSessionType
//                    )
//                )
//            } catch (_: Exception) {}
//        }
//    }

}