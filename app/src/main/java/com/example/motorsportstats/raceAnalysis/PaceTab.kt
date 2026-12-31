package com.example.motorsportstats.raceAnalysis

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.AnalyzedDriver
import com.example.motorsportstats.data.f1.race.PaceComparison
import com.example.motorsportstats.data.f1.race.compare
import com.example.motorsportstats.raceMap.highlightColor
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

/** The app speaks English, so its numbers have a point. */
internal fun decimals(value: Double, amount: Int, sign: Boolean = false) = String.format(Locale.US, "%${if (sign) "+" else ""}.${amount}f", value)

@Composable
internal fun PaceTab(drivers: List<AnalyzedDriver>, compared: Compared<AnalyzedDriver>) {
    DriverSelectors(compared, drivers)
    val (first, second) = compared.first to compared.second
    val comparison = compare(first, second)
    AnalysisCard(stringResource(R.string.lap_by_lap), stringResource(R.string.lap_by_lap_help)) {
        AverageText(first)
        Histogram(comparison, compared, Modifier.fillMaxWidth().height((190 * LocalDensity.current.fontScale).dp))
        AverageText(second)
        val slower = comparison.commonLaps - comparison.fasterLaps
        Text(
            text = if (comparison.fasterLaps >= slower) stringResource(R.string.faster_laps, first.name, comparison.fasterLaps, comparison.commonLaps)
            else stringResource(R.string.faster_laps, second.name, slower, comparison.commonLaps),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    AnalysisCard(stringResource(R.string.race_pace), stringResource(R.string.race_pace_help)) {
        val best = drivers.firstNotNullOfOrNull { it.pace } ?: 0.0
        val widest = (drivers.maxOfOrNull { (it.pace ?: best) - best } ?: 0.0).coerceAtLeast(0.01)
        Column {
            for (driver in drivers) PaceRow(driver, best, widest, compared)
        }
    }
}

@Composable
private fun AverageText(driver: AnalyzedDriver) {
    val average = if (driver.lapGaps.isEmpty()) "–" else "${decimals(driver.lapGaps.values.average(), 2, sign = true)} s"
    Text(text = stringResource(R.string.average_of, driver.name, average), style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun PaceRow(driver: AnalyzedDriver, best: Double, widest: Double, compared: Compared<AnalyzedDriver>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.compare)) { compared.onSecond(driver) }
            .heightIn(min = 32.dp),
    ) {
        Text(text = driver.code, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(codeWidth))
        val pace = driver.pace
        if (pace == null) {
            Text(text = stringResource(R.string.not_enough_laps), style = MaterialTheme.typography.bodySmall)
        } else {
            BarAndText(
                part = ((pace - best) / widest).toFloat(),
                text = if (pace == best) stringResource(R.string.fastest) else "${decimals(pace - best, 2, sign = true)} s",
                color = when (driver) {
                    compared.first -> highlightColor
                    compared.second -> secondColor
                    else -> otherColor
                },
                textRoom = 56,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** One driver up and the other one down, so no bar covers another. */
@Composable
private fun Histogram(comparison: PaceComparison, compared: Compared<AnalyzedDriver>, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = ink)
    val colors = listOf(highlightColor, secondColor)
    val sides = listOf(comparison.first, comparison.second)
    val most = sides.flatten().maxOrNull() ?: 0
    val end = comparison.start + comparison.size * comparison.first.size
    val marks = (ceil(comparison.start).toInt()..floor(end).toInt()).associateWith { measurer.measure(if (it == 0) "0" else "${decimals(it.toDouble(), 0, sign = true)} s", style) }
    val tops = sides.map { side -> measurer.measure((side.maxOrNull() ?: 0).let { pluralStringResource(R.plurals.laps, it, it) }, style) }
    val averages = listOf(compared.first, compared.second).map { it.lapGaps.values.average() }
    val description = listOf(compared.first, compared.second).mapIndexed { index, driver ->
        val bar = sides[index].withIndex().maxByOrNull { it.value } ?: return@mapIndexed driver.name
        stringResource(R.string.most_laps, driver.name, bar.value, decimals(comparison.start + bar.index * comparison.size, 2, sign = true), decimals(comparison.start + (bar.index + 1) * comparison.size, 2, sign = true))
    }.joinToString()

    Canvas(modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        if (most == 0) return@Canvas
        val text = tops[0].size.height.toFloat()
        val gap = 2.dp.toPx()
        val middle = (size.height - text) / 2
        val scale = (middle - text - gap) / most
        val width = size.width / comparison.first.size
        fun x(value: Double) = ((value - comparison.start) / comparison.size * width).toFloat()
        fun centered(layout: TextLayoutResult, x: Float, y: Float) =
            drawText(layout, topLeft = Offset((x - layout.size.width / 2).coerceIn(0f, size.width - layout.size.width), y))

        sides.forEachIndexed { side, bars ->
            val isUp = side == 0
            val highest = bars.indexOf(bars.maxOrNull())
            bars.forEachIndexed { index, laps ->
                val height = laps * scale
                drawRoundRect(
                    color = colors[side],
                    topLeft = Offset(index * width + gap / 2, if (isUp) middle - height else middle),
                    size = Size(width - gap, height),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                if (index == highest && laps > 0) centered(tops[side], (index + 0.5f) * width, if (isUp) middle - height - text else middle + height)
            }
            if (!averages[side].isNaN()) {
                val x = x(averages[side])
                val longest = (bars.maxOrNull() ?: 0) * scale // without reaching the text
                val far = if (isUp) middle - longest else middle + longest
                drawLine(ink, Offset(x, middle), Offset(x, far), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
            }
        }
        drawLine(ink, Offset(0f, middle), Offset(size.width, middle), 1.dp.toPx())
        for ((value, layout) in marks) centered(layout, x(value.toDouble()), size.height - text)
    }
}

@Preview(widthDp = 400)
@Composable
fun PaceTabPreview() {
    MotorsportStatsTheme {
        Surface { Column(verticalArrangement = Arrangement.spacedBy(MSpacing)) { PaceTab(previewAnalysis.drivers, previewCompared) } }
    }
}
