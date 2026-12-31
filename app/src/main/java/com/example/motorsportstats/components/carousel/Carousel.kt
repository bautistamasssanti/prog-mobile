package com.example.motorsportstats.components.carousel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import com.example.motorsportstats.ui.theme.LPadding
import com.example.motorsportstats.ui.theme.MCardHeight
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.SPadding
import kotlin.math.absoluteValue

private val TWO_CARDS_WIDTH = 600.dp

@Composable
fun Carousel(
    items: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    pageSize: Dp = MCardHeight,
    color: Color = Color.Transparent
) {
    BoxWithConstraints(modifier = modifier) {
        // On its side there is place for two cards, and a last one alone takes all of it
        val pages = items.chunked(if (maxWidth >= TWO_CARDS_WIDTH) 2 else 1)
        val pagerState = rememberPagerState(pageCount = { pages.size })

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pageSize)
            ) { page ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MSpacing),
                    modifier = Modifier
                        .fillMaxSize()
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
                    for (item in pages[page]) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            colors = CardDefaults.cardColors(
                                containerColor = color,
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(LPadding)
                            ) {
                                item()
                            }
                        }
                    }
                }
            }

            // Indicadores por fuera, debajo del carrusel
            PagerDots(pagerState)
        }
    }
}

@Composable
fun PagerDots(pagerState: PagerState) {
    Row(
        modifier = Modifier
            .padding(top = MPadding),
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(pagerState.pageCount) { index ->
            val isSelected = pagerState.currentPage == index
            Box(
                modifier = Modifier
                    .padding(horizontal = SPadding)
                    .size(MPadding)
                    .clip(CircleShape)
                    .background(if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
            )
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, widthDp = 850)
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
        pageSize = MCardHeight,
        color = MaterialTheme.colorScheme.surface
    )
}