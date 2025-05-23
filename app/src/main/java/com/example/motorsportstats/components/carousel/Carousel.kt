package com.example.motorsportstats.components.carousel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.SPadding
import kotlin.math.absoluteValue

@Composable
fun Carousel(
    items : List<@Composable () -> Unit>,
    modifier:Modifier = Modifier,
    pageSize: Dp = 200.dp
) {
    val pagerState = rememberPagerState(pageCount = { items.size })

    Box(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(pageSize)
        ) { page ->
            Card (
                modifier = Modifier
                    .size(pageSize)
                    .graphicsLayer {
                        val pageOffset = (
                                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                ).absoluteValue

                        alpha = lerp(
                            start = 0.5f,
                            stop = 1f,
                            fraction = 1f - pageOffset.coerceIn(0f, 1f)
                        )
                    }
            ) {
                LazyColumn (
                    modifier = modifier.fillMaxWidth()
                ){
                    item {
                        items[page]()
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(pagerState.pageCount) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = SPadding)
                        .size(MPadding)
                        .clip(CircleShape)
                        .background(if (isSelected) Color.White else Color.DarkGray)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CarouselPreview() {
    Carousel(
        items = listOf(
            {
                Card {
                    Text(text = "Maxi autoriza, tiene marca muy registrada")
                }
            },
            {
                Card {
                    Text(text = "Información real de autorizaciones, dada por el Formula 1 AWS Gran Premio del Made in Italy e dell'Emilia-Romagna 2025")
                }
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPadding),
        pageSize = 400.dp
    )
}