package com.example.motorsportstats.raceAnalysis

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.data.f1.race.RaceStart
import com.example.motorsportstats.ui.theme.LSpacing
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.flagRed
import com.example.motorsportstats.ui.theme.tyreIntermediate
import kotlin.math.abs

@Composable
internal fun RaceTab(analysis: RaceAnalysis) {
    LapsLed(analysis)
    val moved = analysis.starts.filter { it.change != 0 || it.grid == null || it.place == null }
    if (moved.isNotEmpty()) AnalysisCard(stringResource(R.string.first_lap), stringResource(R.string.first_lap_help)) {
        val most = moved.maxOf { abs(it.change) }.coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(SSpacing)) {
            for (start in moved) StartRow(start, most)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LapsLed(analysis: RaceAnalysis) {
    val missing = analysis.firstLap - 1
    AnalysisCard(stringResource(R.string.laps_led), if (missing > 0) stringResource(R.string.missing_laps, missing) else null) {
        Column {
            // Two of the same team have the same color, so the stretches with enough room also have the name
            val measurer = rememberTextMeasurer()
            val style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            Canvas(modifier = Modifier.fillMaxWidth().height((28 * LocalDensity.current.fontScale).dp).clearAndSetSemantics {}) {
                val width = size.width / (analysis.laps - missing)
                val gap = 1.dp.toPx() // so two of the same team do not look like one
                for ((driver, laps) in analysis.leaders) {
                    val left = (laps.first - analysis.firstLap) * width + gap
                    val stretch = Size((laps.count() * width - gap * 2).coerceAtLeast(gap), size.height)
                    drawRoundRect(driver.color, Offset(left, 0f), stretch, CornerRadius(2.dp.toPx()))
                    val name = measurer.measure(driver.code, style.copy(color = if (driver.color.luminance() > 0.18f) Color.Black else Color.White))
                    if (name.size.width + gap * 4 < stretch.width) {
                        drawText(name, topLeft = Offset(left + (stretch.width - name.size.width) / 2, (size.height - name.size.height) / 2))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                for (lap in listOf(analysis.firstLap, analysis.laps)) {
                    Text(text = stringResource(R.string.lap_number, lap), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        val totals = analysis.leaders.groupBy({ it.first }, { it.second.count() }).mapValues { it.value.sum() }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(LSpacing), verticalArrangement = Arrangement.spacedBy(SSpacing)) {
            for ((driver, laps) in totals.entries.sortedByDescending { it.value }) {
                val spoken = "${driver.name}, ${pluralStringResource(R.plurals.laps, laps, laps)}"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SSpacing),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
                ) {
                    ColorKey(driver.color)
                    Text(text = driver.name, style = MaterialTheme.typography.bodyMedium)
                    Text(text = "$laps", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StartRow(start: RaceStart, most: Int) {
    val change = start.change
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Text(text = start.driver.code, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(codeWidth))
        val from = start.grid?.toString() ?: stringResource(R.string.pit_lane)
        val to = start.place?.toString() ?: stringResource(R.string.out_first_lap)
        if (start.grid == null || start.place == null) {
            Text(text = "$from → $to", style = MaterialTheme.typography.bodySmall)
        } else {
            Text(
                text = "$from → $to",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.width((52 * LocalDensity.current.fontScale).dp),
            )
            TwoSidedBar(
                part = change.toFloat() / most,
                text = "${if (change > 0) "▲" else "▼"} ${abs(change)}",
                color = if (change > 0) tyreIntermediate else flagRed,
                textRoom = 36,
                modifier = Modifier.weight(1f),
                spoken = if (change > 0) pluralStringResource(R.plurals.places_gained, change, change) else pluralStringResource(R.plurals.places_lost, -change, -change),
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
fun RaceTabPreview() {
    MotorsportStatsTheme {
        Surface { Column(verticalArrangement = Arrangement.spacedBy(MSpacing)) { RaceTab(previewAnalysis) } }
    }
}
