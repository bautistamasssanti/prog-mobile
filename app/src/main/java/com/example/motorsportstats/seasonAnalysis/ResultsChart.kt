package com.example.motorsportstats.seasonAnalysis

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.season.DriverSeason

private const val FEWEST_PLACES = 10
private const val PLACES_PER_MARK = 5

/** One bar per place and, apart, the races without one. The first driver goes up and the second one down. */
@Composable
internal fun ResultsChart(shown: List<DriverSeason>, description: String, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val colors = comparedColors
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = ink)
    val places = maxOf(FEWEST_PLACES, shown.maxOf { it.finishes.values.maxOrNull() ?: 0 })
    val sides = shown.map { driver -> (1..places).map { place -> driver.finishes.values.count { it == place } } }
    val most = maxOf(1, sides.flatten().max(), shown.maxOf { it.outs })
    val marks = (1..places).filter { it == 1 || it % PLACES_PER_MARK == 0 }.associateWith { measurer.measure("$it", style) }
    val out = measurer.measure(stringResource(R.string.out), style)
    val numbers = (0..most).associateWith { measurer.measure("$it", style) }

    Canvas(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        val text = out.size.height.toFloat()
        val gap = 2.dp.toPx()
        val middle = if (shown.size == 1) size.height - 2 * text else (size.height - text) / 2
        val scale = (middle - text - gap) / most
        val width = size.width / (places + 2) // the last one is for the races without a place, after a hole
        fun bar(side: Int, column: Int, races: Int, hasNumber: Boolean) {
            if (races == 0) return
            val height = races * scale
            val top = if (side == 0) middle - height else middle
            drawRoundRect(colors[side], Offset(column * width + gap / 2, top), Size(width - gap, height), CornerRadius(3.dp.toPx()))
            if (!hasNumber) return
            val number = numbers.getValue(races)
            drawText(number, topLeft = Offset((column + 0.5f) * width - number.size.width / 2, if (side == 0) top - text else top + height))
        }
        sides.forEachIndexed { side, races ->
            val highest = races.indexOf(races.max())
            races.forEachIndexed { index, times -> bar(side, index, times, hasNumber = index == highest) }
            bar(side, places + 1, shown[side].outs, hasNumber = true)
        }
        drawLine(ink, Offset(0f, middle), Offset(size.width, middle), 1.dp.toPx())
        for ((place, mark) in marks) drawText(mark, topLeft = Offset((place - 0.5f) * width - mark.size.width / 2, size.height - text))
        drawText(out, topLeft = Offset(((places + 1.5f) * width - out.size.width / 2).coerceAtMost(size.width - out.size.width), size.height - text))
    }
}

@Preview(widthDp = 400, heightDp = 200)
@Composable
fun ResultsChartPreview() = CardPreview { ResultsChart(previewDrivers.drivers.take(2), "", chartSize()) }
