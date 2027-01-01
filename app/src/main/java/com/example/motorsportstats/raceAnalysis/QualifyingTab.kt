package com.example.motorsportstats.raceAnalysis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.race.AnalyzedDriver
import com.example.motorsportstats.data.f1.race.QualifyingLap
import com.example.motorsportstats.data.f1.race.RaceAnalysis
import com.example.motorsportstats.raceMap.highlightColor
import com.example.motorsportstats.ui.theme.MPadding
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SRadius
import com.example.motorsportstats.ui.theme.SSpacing
import com.example.motorsportstats.ui.theme.purple
import com.example.motorsportstats.ui.theme.red400
import com.example.motorsportstats.ui.theme.XSLineWidth
import com.example.motorsportstats.ui.theme.XXSLineWidth
import kotlin.math.abs

@Composable
internal fun QualifyingTab(analysis: RaceAnalysis, compared: Compared<AnalyzedDriver>) {
    if (analysis.qualifying.isEmpty()) {
        Text(text = stringResource(R.string.no_qualifying), modifier = Modifier.padding(MPadding))
        return
    }
    DriverSelectors(compared, analysis.drivers)
    AnalysisCard(stringResource(R.string.where_time_won), stringResource(R.string.where_time_won_help)) {
        val (first, second) = listOf(compared.first, compared.second).map { driver -> analysis.qualifying.find { it.code == driver.code } }
        if (first != null && second != null) {
            SectorBars(compared, first, second)
        } else {
            for ((driver, lap) in listOf(compared.first to first, compared.second to second)) {
                if (lap == null) Text(text = stringResource(R.string.no_qualifying_time, driver.name), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    AnalysisCard(stringResource(R.string.sectors)) { SectorTable(analysis.qualifying) }
}

@Composable
private fun SectorBars(compared: Compared<AnalyzedDriver>, first: QualifyingLap, second: QualifyingLap) {
    // Rounded, because 28.791 - 28.847 is not exactly -0.056
    fun millis(first: Double, second: Double) = Math.round((first - second) * 1000)
    val differences = first.sectors.zip(second.sectors, ::millis)
    val most = differences.maxOf { abs(it) }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(MSpacing)) {
        differences.forEachIndexed { index, difference ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MSpacing),
                modifier = Modifier.semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = stringResource(R.string.sector, index + 1),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width((60 * LocalDensity.current.fontScale).dp),
                )
                TwoSidedBar(
                    part = difference.toFloat() / most,
                    text = "${decimals(abs(difference) / 1000.0, 3)} s",
                    color = if (difference < 0) highlightColor else secondColor,
                    textRoom = 52,
                    modifier = Modifier.weight(1f),
                    spoken = fasterText(compared, difference),
                )
            }
        }
    }
    Text(text = fasterText(compared, millis(first.seconds, second.seconds)), style = MaterialTheme.typography.bodyLarge)
    if (first.part != second.part) {
        Text(text = stringResource(R.string.different_parts, first.part, second.part), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun fasterText(compared: Compared<AnalyzedDriver>, difference: Long): String {
    val faster = if (difference < 0) compared.first else compared.second
    return if (difference == 0L) stringResource(R.string.same_time) else stringResource(R.string.faster_by, faster.name, decimals(abs(difference) / 1000.0, 3))
}

@Composable
private fun SectorTable(qualifying: List<QualifyingLap>) {
    val best = List(3) { sector -> qualifying.minOf { it.sectors[sector] } }
    Column(verticalArrangement = Arrangement.spacedBy(SSpacing)) {
        Row {
            Spacer(Modifier.width(codeWidth))
            for (title in listOf("S1", "S2", "S3", stringResource(R.string.gap))) {
                Text(text = title, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(end = SSpacing))
            }
        }
        for ((part, laps) in qualifying.groupBy { it.part }) {
            // Who ran Q3 is before the others, even if its lap was slower than one of Q2
            Column {
                Text(text = part, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                HorizontalDivider(thickness = XSLineWidth, color = red400)
            }
            laps.forEachIndexed { index, lap ->
                if (index > 0) HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
                SectorRow(lap, best, qualifying.first())
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
        ColorKey(purple)
        Text(text = stringResource(R.string.best_of_session), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SectorRow(lap: QualifyingLap, best: List<Double>, pole: QualifyingLap) {
    val style = MaterialTheme.typography.bodyMedium
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(text = lap.code, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(codeWidth))
        lap.sectors.forEachIndexed { index, seconds ->
            val isBest = seconds == best[index]
            val text = decimals(seconds, 3)
            val spoken = if (isBest) "$text, ${stringResource(R.string.best_of_session)}" else text
            Text(
                text = text,
                style = style,
                color = if (isBest) Color.White else Color.Unspecified,
                fontWeight = if (isBest) FontWeight.Bold else null,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .weight(1f)
                    .background(if (isBest) purple else Color.Transparent, RoundedCornerShape(SRadius))
                    .padding(end = SSpacing)
                    .semantics { contentDescription = spoken },
            )
        }
        val gap = lap.seconds - pole.seconds
        Text(
            text = if (lap == pole) stringResource(R.string.pole) else decimals(gap, 3, sign = true),
            style = style,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f).padding(end = SSpacing),
        )
    }
}

@Preview(widthDp = 400)
@Composable
fun QualifyingTabPreview() {
    MotorsportStatsTheme {
        Surface { Column(verticalArrangement = Arrangement.spacedBy(MSpacing)) { QualifyingTab(previewAnalysis, previewCompared) } }
    }
}

@Preview(widthDp = 400, fontScale = 1.5f)
@Composable
fun QualifyingTabLargeTextPreview() {
    MotorsportStatsTheme {
        Surface { Column(verticalArrangement = Arrangement.spacedBy(MSpacing)) { QualifyingTab(previewAnalysis, previewCompared) } }
    }
}
