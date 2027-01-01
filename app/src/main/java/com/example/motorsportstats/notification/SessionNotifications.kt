package com.example.motorsportstats.notification

import android.Manifest
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.motorsportstats.R
import com.example.motorsportstats.ui.theme.MButtonHeight
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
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
    val isOn by viewModel.isOn.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isError by viewModel.isError.collectAsState()

    LaunchedEffect(key1 = true) {
        if (!postNotificationPermission.status.isGranted) {
            postNotificationPermission.launchPermissionRequest()
        }
    }

    RaceAlertsButton(
        isOn = isOn,
        isLoading = isLoading,
        isError = isError,
        enabled = isOn || postNotificationPermission.status.isGranted,
        onClick = viewModel::toggle,
    )
}

@Composable
fun RaceAlertsButton(isOn: Boolean, isLoading: Boolean, isError: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = MButtonHeight),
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
                text = stringResource(if (isOn) R.string.race_alerts_on else R.string.race_alerts_off),
                style = MaterialTheme.typography.titleMedium
            )
            HorizontalDivider(
                thickness = XXSLineWidth,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = stringResource(
                    when {
                        isLoading -> R.string.fetching_data
                        isError -> R.string.load_error_message
                        isOn -> R.string.race_alerts_on_detail
                        else -> R.string.race_alerts_off_detail
                    }
                ),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview
@Composable
private fun RaceAlertsButtonPreview() {
    MotorsportStatsTheme {
        Column(modifier = Modifier.width(240.dp), verticalArrangement = Arrangement.spacedBy(SSpacing)) {
            RaceAlertsButton(isOn = false, isLoading = false, isError = false, enabled = true) {}
            RaceAlertsButton(isOn = false, isLoading = true, isError = false, enabled = true) {}
            RaceAlertsButton(isOn = false, isLoading = false, isError = true, enabled = true) {}
            RaceAlertsButton(isOn = true, isLoading = false, isError = false, enabled = true) {}
        }
    }
}
