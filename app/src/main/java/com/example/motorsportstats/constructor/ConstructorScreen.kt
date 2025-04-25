package com.example.motorsportstats.constructor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp

import androidx.hilt.navigation.compose.hiltViewModel

import coil3.compose.SubcomposeAsyncImage

import com.example.motorsportstats.R
import com.example.motorsportstats.components.commons.CircularLoader
import com.example.motorsportstats.components.commons.RetryLoad
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.ui.theme.LRadius
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.XLPadding
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.charcoal
import com.example.motorsportstats.ui.theme.grey600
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
    val constructor by viewModel.constructor.collectAsState()
    val constructorImageUrl by viewModel.constructorImageUrl.collectAsState()
    val isLoading by viewModel.loading.collectAsState()
    val isRetry by viewModel.showRetry.collectAsState()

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
                imageUrl = constructorImageUrl
            )
        }
    }
}

@Composable
fun ConstructorCard(
    constructor: Constructor,
    imageUrl: String = "",
    ) {
    Card (
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPadding),
        colors = CardDefaults.cardColors(
            containerColor = charcoal.copy(alpha = 0.2f),
        ),
    ){
        Column (
            modifier = Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SSpacing),
        ){
            if(imageUrl.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = 0.dp,
                            bottom = 0.dp,
                            start = XLPadding,
                            end = XLPadding
                        ),
                    verticalArrangement = Arrangement.spacedBy(SSpacing),
                ) {
                    SubcomposeAsyncImage(
                        model = imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        loading = {
                            CircularLoader()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(XLPadding)
                            .clip(RoundedCornerShape(topStart = LRadius, topEnd = LRadius)),
                    )
                    HorizontalDivider(
                        thickness = XSLineWidth,
                        color = red400
                    )
                }

            }
            Column (
                modifier = Modifier
                    .padding(
                        top = 0.dp,
                        bottom = XLPadding,
                        start = XLPadding,
                        end = XLPadding
                    )
            ){
                Text(
                    text = constructor.name,
                    style = MaterialTheme.typography.displaySmall
                )
                Text(
                    text = "${constructor.nationality} ${stringResource(R.string.f1_constructor)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = grey600
                )
            }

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
        imageUrl = "https://upload.wikimedia.org/wikipedia/en/thumb/d/df/Scuderia_Ferrari_HP_logo_24.svg/330px-Scuderia_Ferrari_HP_logo_24.svg.png"
    )
}