package com.example.motorsportstats

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import androidx.navigation.compose.rememberNavController
import androidx.fragment.app.FragmentActivity
import com.example.motorsportstats.navigation.BottomBar
import com.example.motorsportstats.navigation.MotorsportStatsScreen
import com.example.motorsportstats.navigation.NavHostComposable
import com.example.motorsportstats.notification.notificationChannelID
import com.google.firebase.FirebaseApp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        createNotificationChannel()
        enableEdgeToEdge()
        // Only the first time: after turning the phone the same intent is still there
        val seasonToOpen = if (savedInstanceState == null) intent.getIntExtra(OPEN_SEASON, 0) else 0
        setContent {
            val navController = rememberNavController()
            MotorsportStatsTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        BottomBar(navController)
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                ) { innerPadding ->
                    NavHostComposable(innerPadding, navController)
                    LaunchedEffect(Unit) { // here the routes already exist
                        if (seasonToOpen > 0) navController.navigate("${MotorsportStatsScreen.Season.name}/$seasonToOpen")
                    }
                }
            }
        }
    }

    companion object {
        const val OPEN_SEASON = "open_season"
    }

    private fun createNotificationChannel() {
        val notificationChannel = NotificationChannel(
            notificationChannelID,
            "Motorsport Stats Notification",
            NotificationManager.IMPORTANCE_HIGH
        )
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        notificationManager.createNotificationChannel(notificationChannel)
    }
}