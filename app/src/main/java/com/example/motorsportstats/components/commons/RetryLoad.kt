package com.example.motorsportstats.components.commons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding

import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import com.example.motorsportstats.R
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.seaShell


@Composable
fun RetryLoad(
    retryApiCall: () -> Unit
){
    Box(
        modifier = Modifier
            .fillMaxSize()
        ,
        contentAlignment = Alignment.Center
    ) {
        Column (
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MSpacing),
            modifier = Modifier
                .height(IntrinsicSize.Min)
        ){
            Text(
                text = stringResource(R.string.load_error_message),
                style = MaterialTheme.typography.bodyLarge
            )
            RetryButton(onClick = retryApiCall)
        }
    }

}

@Preview(showBackground = true)
@Composable
fun RetryLoadPreview() {
    RetryLoad(
        retryApiCall = {}
    )
}

@Composable
fun RetryButton(isEnabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        colors = ButtonDefaults.buttonColors(contentColor = seaShell),
    ) {
        Text(
            text = stringResource(R.string.retry),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = MPadding, vertical = SPadding)
        )
    }
}

@Preview
@Composable
fun RetryButtonPreview() {
    RetryButton {}
}
