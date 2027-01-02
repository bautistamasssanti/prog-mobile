package com.example.motorsportstats.constructor

import com.example.motorsportstats.ui.theme.XSButtonHeight
import com.example.motorsportstats.ui.theme.TeamLogoHeight
import com.example.motorsportstats.raceWeekend.ArrowRow
import com.example.motorsportstats.functions.getFilePage
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

import androidx.hilt.navigation.compose.hiltViewModel

import coil3.compose.SubcomposeAsyncImage

import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.MPadding
import androidx.compose.foundation.background
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.motorsportstats.ui.theme.seaShell
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XLPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.red400


@Composable
fun ConstructorScreen(
    constructorId: String,
    onNavigate: (String) -> Unit
) {
    val viewModel = hiltViewModel<ConstructorViewModel>()
    LaunchedEffect (key1 = constructorId) {
        viewModel.getConstructor(constructorId)
    }
    val favoriteConstructors by viewModel.favoriteConstructors.collectAsState(listOf())
    val constructor by viewModel.constructor.collectAsState()
    val constructorImageUrl by viewModel.constructorImageUrl.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val isRetry by viewModel.showRetry.collectAsState()
    val isFavorite = favoriteConstructors.any { it.constructorId == constructorId }
    fun handleFavoriteToggle() {
        if (isFavorite) {
            viewModel.removeConstructorFromFavorites(constructorId)
        } else {
            viewModel.addConstructorToFavorites(
                constructorId = constructorId,
                constructorName = constructor.name,
                constructorNationality = constructor.nationality,
                imageUrl = constructorImageUrl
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
            ConstructorCard(
                constructor = constructor,
                imageUrl = constructorImageUrl,
                isFavorite = isFavorite,
                handleFavorite = { handleFavoriteToggle() },
                onNavigate = onNavigate
            )
        }
    }
}

@Composable
fun ConstructorCard(
    constructor: Constructor,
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
    ) {
        Column (
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = XLPadding,
                    vertical = MPadding
                )
            ,
            verticalArrangement = Arrangement.spacedBy(SSpacing),
        ){
            var isMissing by remember(imageUrl) { mutableStateOf(false) }
            val hasLogo = imageUrl.isNotEmpty() && !isMissing
            if (hasLogo) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(SSpacing),
                ) {
                    SubcomposeAsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        loading = {
                            CircularLoader()
                        },
                        onError = { isMissing = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = MPadding)
                            .height(TeamLogoHeight)
                            .clip(RoundedCornerShape(LRadius))
                            // Most of the logos have black letters, so the panel is light in dark mode too
                            .background(seaShell)
                            .padding(LPadding),
                    )
                    HorizontalDivider(
                        thickness = XSLineWidth,
                        color = red400
                    )
                }
            }
            Column {
                Text(
                    text = constructor.name,
                    style = MaterialTheme.typography.displaySmall
                )
                Text(
                    text = "${constructor.nationality} ${stringResource(R.string.f1_constructor)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            if (hasLogo) {
                val browser = LocalUriHandler.current
                ArrowRow(
                    text = stringResource(R.string.logo_credit),
                    onClick = { browser.openUri(getFilePage(imageUrl)) },
                    modifier = Modifier.heightIn(min = XSButtonHeight),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            //comented till favorite constructors component is made
//            Icon(
//                imageVector = favoriteIcon,
//                contentDescription = null,
//                modifier = Modifier
//                    .padding(bottom = SPadding)
//                    .clickable { handleFavorite() },
//                tint = favoriteIconColor
//            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ConstructorCardPreview() {
    ConstructorCard(
        constructor = Constructor(
            constructorId = "ferrari",
            url = "",
            name = "Ferrari",
            nationality = "Italian"
        ),
        imageUrl = "https://upload.wikimedia.org/wikipedia/en/thumb/d/df/Scuderia_Ferrari_HP_logo_24.svg/330px-Scuderia_Ferrari_HP_logo_24.svg.png",
        isFavorite = false,
        handleFavorite = {},
        onNavigate = {}
    )
}