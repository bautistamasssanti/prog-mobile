package com.example.motorsportstats.seasonAnalysis

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.season.SeasonEntry
import com.example.motorsportstats.raceAnalysis.AnalysisCard
import com.example.motorsportstats.raceAnalysis.ColorKey
import com.example.motorsportstats.raceAnalysis.barHeight
import com.example.motorsportstats.raceAnalysis.decimals
import com.example.motorsportstats.raceAnalysis.otherColor
import com.example.motorsportstats.raceAnalysis.secondColor
import com.example.motorsportstats.raceMap.highlightColor
import com.example.motorsportstats.ui.theme.LSpacing
import com.example.motorsportstats.ui.theme.MSpacing
import com.example.motorsportstats.ui.theme.MotorsportStatsTheme
import com.example.motorsportstats.ui.theme.SPadding
import com.example.motorsportstats.ui.theme.SRadius
import com.example.motorsportstats.ui.theme.XXSLineWidth

private const val MOST_GAP = 5.0 // a slower team is drawn on the edge

internal val comparedColors @Composable get() = listOf(highlightColor, secondColor)

/** There are half points, as in Spa 2021. */
internal fun pointsText(points: Double) = decimals(points, if (points % 1 == 0.0) 0 else 1)
internal fun gapText(gap: Double?) = if (gap == null) "–" else "${decimals(gap, 2)}%"

/** The race touched in a chart. Without [round] there is none. */
internal class ChosenRace(val round: Int? = null, val name: String = "", val onChoose: (Int?) -> Unit = {})

/** The race and the [difference] in it. It is over the chart, where the hand does not cover it. */
@Composable
internal fun ChosenRaceText(chosen: ChosenRace, difference: @Composable (round: Int) -> String) {
    Text(
        text = if (chosen.round == null) stringResource(R.string.touch_the_chart)
        else "${stringResource(R.string.race_of_season, chosen.round, chosen.name)}\n${difference(chosen.round)}",
        style = MaterialTheme.typography.titleSmall,
        minLines = 2, // so the chart does not move under the finger
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun pointsDifference(shown: List<SeasonEntry>, round: Int): String {
    val (behind, ahead) = shown.sortedBy { it.points[round] }.let { it.first() to it.last() }
    val points = ahead.points[round] ?: 0.0
    val difference = points - (behind.points[round] ?: 0.0)
    return when {
        shown.size == 1 -> stringResource(R.string.points_of, ahead.name, pointsText(points))
        difference == 0.0 -> stringResource(R.string.same_points)
        else -> stringResource(R.string.ahead_by, ahead.name, pointsText(difference))
    }
}

@Composable
private fun paceDifference(shown: List<SeasonEntry>, round: Int): String {
    val without = shown.filter { round !in it.qualifyingGaps }
    if (without.isNotEmpty()) return stringResource(R.string.without_time, without.joinToString { it.name })
    val (faster, slower) = shown.sortedBy { it.qualifyingGaps[round] }.let { it.first() to it.last() }
    val difference = gapText(slower.qualifyingGaps.getValue(round) - faster.qualifyingGaps.getValue(round))
    return when {
        shown.size == 1 -> "${faster.name} ${gapText(faster.qualifyingGaps[round])}"
        difference == gapText(0.0) -> stringResource(R.string.same_pace)
        else -> stringResource(R.string.faster_by_percent, faster.name, difference)
    }
}

@Composable
internal fun ChampionshipCard(rounds: List<Int>, all: List<SeasonEntry>, shown: List<SeasonEntry>, chosen: ChosenRace = ChosenRace()) {
    val colors = comparedColors
    val others = otherColor.copy(alpha = 0.6f)
    AnalysisCard(stringResource(R.string.championship), stringResource(R.string.championship_help)) {
        val ends = shown.map { stringResource(R.string.points_of, it.name, pointsText(it.totalPoints)) }
        ChosenRaceText(chosen) { pointsDifference(shown, it) }
        SeasonChart(
            rounds = rounds,
            lines = (all - shown.toSet()).map { ChartLine(it.points, others) } +
                shown.mapIndexed { index, entry -> ChartLine(entry.points, colors[index], entry.name) }.reversed(),
            most = all.maxOf { it.totalPoints },
            mark = { pointsText(it) },
            description = "${stringResource(R.string.championship)}. ${ends.joinToString()}",
            chosen = chosen.round,
            onChoose = chosen.onChoose,
            modifier = chartSize(),
        )
        shown.forEachIndexed { index, entry ->
            val halves = entry.pointsByHalf?.let { (first, second) -> pointsText(first) to pointsText(second) }
            EntryLine(
                entry, colors[index],
                text = halves?.let { "${it.first} → ${it.second}" } ?: pointsText(entry.totalPoints),
                spoken = halves?.let { stringResource(R.string.halves_of, entry.name, it.first, it.second) } ?: ends[index],
            )
        }
        for (entry in shown) entry.differentOfficialPoints?.let {
            Text(text = stringResource(R.string.official_total, entry.name, pointsText(it)), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun QualifyingPaceCard(rounds: List<Int>, shown: List<SeasonEntry>, chosen: ChosenRace = ChosenRace()) {
    val colors = comparedColors
    AnalysisCard(stringResource(R.string.qualifying_pace), stringResource(R.string.qualifying_pace_help)) {
        ChosenRaceText(chosen) { paceDifference(shown, it) }
        SeasonChart(
            rounds = rounds,
            lines = shown.mapIndexed { index, entry -> ChartLine(entry.qualifyingGaps, colors[index], entry.name) }.reversed(),
            most = shown.flatMap { it.qualifyingGaps.values }.maxOrNull()?.coerceIn(1.0, MOST_GAP) ?: 1.0,
            mark = { "${pointsText(it)}%" },
            isZeroOnTop = true,
            description = "${stringResource(R.string.qualifying_pace)}. ${shown.joinToString { it.name }}",
            chosen = chosen.round,
            onChoose = chosen.onChoose,
            modifier = chartSize(),
        )
        shown.forEachIndexed { index, entry ->
            val halves = entry.gapByHalf?.let { (first, second) -> gapText(first) to gapText(second) } ?: return@forEachIndexed
            EntryLine(entry, colors[index], "${halves.first} → ${halves.second}", stringResource(R.string.halves_of, entry.name, halves.first, halves.second))
        }
    }
}

@Composable
internal fun MissingQualifyingCard(isLoading: Boolean, onRetry: () -> Unit) {
    AnalysisCard(stringResource(R.string.qualifying_pace)) {
        Text(text = stringResource(R.string.no_qualifying_times), style = MaterialTheme.typography.bodyMedium)
        RetryButton(isEnabled = !isLoading, onClick = onRetry)
    }
}

@Composable
internal fun RetryButton(isEnabled: Boolean = true, onClick: () -> Unit) = OutlinedButton(
    onClick = onClick,
    enabled = isEnabled,
    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
) {
    Text(text = stringResource(R.string.retry))
}

@Preview
@Composable
fun RetryButtonPreview() = CardPreview { RetryButton {} }

@Composable
internal fun <T> HighlightRow(@StringRes title: Int, shown: List<T>, isLeastBest: Boolean = false, value: (T) -> Int) {
    val best = if (isLeastBest) shown.minOf(value) else shown.maxOf(value)
    HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Text(text = stringResource(title), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
        for (entry in shown) Text(
            text = "${value(entry)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (value(entry) == best && shown.any { value(it) != best }) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun chartSize() = Modifier
    .fillMaxWidth()
    .height((200 * LocalDensity.current.fontScale).dp)

/** The name of the team or driver with its color and, to the right, its numbers. */
@Composable
internal fun EntryLine(entry: SeasonEntry, color: Color, text: String = "", spoken: String = entry.name) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
    ) {
        ColorKey(color)
        Text(text = entry.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text(text = text, style = MaterialTheme.typography.titleSmall)
    }
}

internal fun shade(color: Color, place: Int) = color.copy(alpha = listOf(1f, 0.6f, 0.35f).getOrElse(place) { 0.2f })

internal class Part(val size: Double, val text: String, val color: Color)

/** Its parts are named below, because the small ones have no place for a text. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SplitBar(parts: List<Part>) {
    Column(verticalArrangement = Arrangement.spacedBy(SPadding)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
            for (part in parts.filter { it.size > 0 }) Spacer(
                Modifier
                    .weight(part.size.toFloat())
                    .height(barHeight)
                    .background(part.color, RoundedCornerShape(SRadius))
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(LSpacing)) {
            for (part in parts) Row(verticalAlignment = Alignment.CenterVertically) {
                ColorKey(part.color)
                Text(text = part.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = SPadding))
            }
        }
    }
}

@Composable
internal fun CardPreview(content: @Composable () -> Unit) = MotorsportStatsTheme { Surface { content() } }

@Preview(widthDp = 400)
@Composable
fun ChampionshipCardPreview() = CardPreview { ChampionshipCard(previewTeams.rounds, previewTeams.teams, previewTeams.teams.take(2), ChosenRace(4, "Japanese Grand Prix")) }

@Preview(widthDp = 400)
@Composable
fun QualifyingPaceCardPreview() = CardPreview { QualifyingPaceCard(previewTeams.rounds, previewTeams.teams.take(2)) }

@Preview(widthDp = 400)
@Composable
fun MissingQualifyingCardPreview() = CardPreview { MissingQualifyingCard(isLoading = false) {} }
