package com.example.motorsportstats.notification

import android.Manifest
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.motorsportstats.R
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.MButtonHeight
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XLRadius
import com.example.motorsportstats.ui.theme.XXSLineWidth
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SessionNotifications() {
    val postNotificationPermission = rememberPermissionState(permission = Manifest.permission.POST_NOTIFICATIONS)
    val viewModel = hiltViewModel<ScheduleNotificationViewModel>()
    val notificationSchedulingStatus by viewModel.notificationSchedulingStatus.collectAsState()

    LaunchedEffect(key1 = true) {
        if (!postNotificationPermission.status.isGranted) {
            postNotificationPermission.launchPermissionRequest()
        }
    }

    Button(
        onClick = { viewModel.scheduleSessionNotifications() },
        enabled = (
                postNotificationPermission.status.isGranted &&
                        notificationSchedulingStatus != stringResource(R.string.notifications_saved)
                ),
        modifier = Modifier.fillMaxWidth().height(MButtonHeight),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.tertiary,
            disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            disabledContentColor = MaterialTheme.colorScheme.tertiary
        ),
        shape = RoundedCornerShape(XLRadius)
        ) {
        Column (
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                SSpacing, alignment = Alignment.CenterVertically
            )
        ) {
            Text(
                text = stringResource(R.string.save_session_dates),
                style = MaterialTheme.typography.titleMedium
            )
            if (notificationSchedulingStatus.isNotEmpty()) {
                HorizontalDivider(
                    thickness = XXSLineWidth,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = notificationSchedulingStatus,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}