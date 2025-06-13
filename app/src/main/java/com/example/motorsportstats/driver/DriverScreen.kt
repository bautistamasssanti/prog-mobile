package com.example.motorsportstats.driver

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import androidx.hilt.navigation.compose.hiltViewModel

import coil3.compose.SubcomposeAsyncImage

import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.ui.theme.ImageSize
import com.example.motorsportstats.ui.theme.MLPadding
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MRadius
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XSSpacing
import com.example.motorsportstats.ui.theme.red200
import com.example.motorsportstats.ui.theme.red400


@Composable
fun DriverScreen(
    driverId: String,
    onNavigate: (String) -> Unit
) {
    val viewModel = hiltViewModel<DriverScreenViewModel>()
    LaunchedEffect (key1 = driverId) {
        viewModel.getDriver(driverId)
    }
    val favoriteDrivers by viewModel.favoriteDrivers.collectAsState(listOf())
    val driver by viewModel.driver.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val isRetry by viewModel.showRetry.collectAsState()
    val imageUrl by viewModel.driverImageUrl.collectAsState()
    val isFavorite = favoriteDrivers.any { it.driverId == driverId }
    val context = LocalContext.current

    fun handleFavoriteToggle() {
        if (isFavorite) {
            viewModel.removeDriverFromFavorites(
                driverId = driverId,
                context = context
            )
        } else {
            viewModel.addDriverToFavorites(
                driverId = driverId,
                driverName = driver.givenName,
                driverSurname = driver.familyName,
                driverNationality = driver.nationality,
                driverNumber = driver.permanentNumber,
                driverUrl = driver.url,
                context = context
            )
        }
    }
    Column {
        if (isLoading) {
            CircularLoader()
        } else if (isRetry) {
            RetryLoad {
                viewModel.retryApiCall()
            }
        } else {
            DriverCard(
                driver = driver,
                imageUrl = imageUrl,
                isFavorite = isFavorite,
                handleFavorite = { handleFavoriteToggle() },
                onNavigate = onNavigate
            )
        }
    }
}

@Composable
fun DriverCard(
    driver: Driver,
    imageUrl: String = "",
    isFavorite: Boolean = false,
    handleFavorite: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val favoriteIcon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder
    val favoriteIconColor = if (isFavorite) red400 else MaterialTheme.colorScheme.secondary

    Card (
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPadding),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ){
        Row (
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ){
            Column (
                horizontalAlignment = Alignment.End,
                modifier = Modifier.width(IntrinsicSize.Max)
            ){
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    loading = {
                        CircularLoader()
                    },
                    modifier = Modifier
                        .width(ImageSize)
                        .height(ImageSize * 1.5f)
                        .clip(RoundedCornerShape(topStart = MRadius)),
                )
                Row(
                    modifier = Modifier
                        .padding(top = SPadding)
                        .width(ImageSize)//mantain size compared to image
                    ,
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = favoriteIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(horizontal = SPadding, vertical = MLPadding)
                            .clickable { handleFavorite() },
                        tint = favoriteIconColor
                    )
                    if (driver.permanentNumber.isNotEmpty()) {
                        Text(
                            text = driver.permanentNumber,
                            style = MaterialTheme.typography.displayLarge,
                            color = red200.copy(alpha = 0.4f),
                        )
                    }
                }
            }
            Row {
                VerticalDivider(
                    thickness = XSLineWidth,
                    color = red400
                )
                Column (
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(
                            start = MPadding,
                            end = SPadding,
                            bottom = SPadding,
                            top = SPadding
                        ),
                    verticalArrangement = Arrangement.spacedBy(SSpacing),
                ) {
                    Column (
                        verticalArrangement = Arrangement.spacedBy(XSSpacing)
                    ) {
                        Text(
                            text = driver.givenName + " " + driver.familyName,
                            style = MaterialTheme.typography.displaySmall
                        )
                        Text(
                            text = "${driver.nationality} ${stringResource(R.string.f1_driver)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Text(
                        text = stringResource(R.string.date_of_birth) + " " + driver.dateOfBirth,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DriverCardPreview() {
    DriverCard(
        driver = Driver(
            driverId = "leclerc",
            givenName = "Charles",
            familyName = "Leclerc",
            permanentNumber = "16"
        ),
        imageUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/7b/2024-08-25_Motorsport%2C_Formel_1%2C_Gro%C3%9Fer_Preis_der_Niederlande_2024_STP_3978_by_Stepro_%28cropped2%29.jpg/330px-2024-08-25_Motorsport%2C_Formel_1%2C_Gro%C3%9Fer_Preis_der_Niederlande_2024_STP_3978_by_Stepro_%28cropped2%29.jpg",
        isFavorite = false,
        handleFavorite = {},
        onNavigate = {}
    )
}