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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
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
import com.example.motorsportstats.data.f1.season.DriverPoints
import com.example.motorsportstats.data.f1.season.SeasonTeams
import com.example.motorsportstats.data.f1.season.TeamSeason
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
import kotlin.math.roundToInt

private const val MOST_GAP = 5.0 // a slower team is drawn on the edge

private val teamColors @Composable get() = listOf(highlightColor, secondColor)

/** There are half points, as in Spa 2021. */
internal fun pointsText(points: Double) = decimals(points, if (points % 1 == 0.0) 0 else 1)
private fun gapText(gap: Double?) = if (gap == null) "–" else "${decimals(gap, 2)}%"

/** The race touched in a chart. Without [round] there is none. */
internal class ChosenRace(val round: Int? = null, val name: String = "", val onChoose: (Int?) -> Unit = {})

/** The race and the [difference] in it. It is over the chart, where the hand does not cover it. */
@Composable
private fun ChosenRaceText(chosen: ChosenRace, difference: @Composable (round: Int) -> String) {
    Text(
        text = if (chosen.round == null) stringResource(R.string.touch_the_chart)
        else "${stringResource(R.string.race_of_season, chosen.round, chosen.name)}\n${difference(chosen.round)}",
        style = MaterialTheme.typography.titleSmall,
        minLines = 2, // so the chart does not move under the finger
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun pointsDifference(shown: List<TeamSeason>, round: Int): String {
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
private fun paceDifference(shown: List<TeamSeason>, round: Int): String {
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
internal fun ChampionshipCard(season: SeasonTeams, shown: List<TeamSeason>, chosen: ChosenRace = ChosenRace()) {
    val colors = teamColors
    val others = otherColor.copy(alpha = 0.6f)
    AnalysisCard(stringResource(R.string.championship), stringResource(R.string.championship_help)) {
        val ends = shown.map { stringResource(R.string.points_of, it.name, pointsText(it.totalPoints)) }
        ChosenRaceText(chosen) { pointsDifference(shown, it) }
        SeasonChart(
            rounds = season.rounds,
            lines = (season.teams - shown.toSet()).map { ChartLine(it.points, others) } +
                shown.mapIndexed { index, team -> ChartLine(team.points, colors[index], team.name) }.reversed(),
            most = season.teams.maxOf { it.totalPoints },
            mark = { pointsText(it) },
            description = "${stringResource(R.string.championship)}. ${ends.joinToString()}",
            chosen = chosen.round,
            onChoose = chosen.onChoose,
            modifier = chartSize(),
        )
        shown.forEachIndexed { index, team ->
            val halves = team.pointsByHalf?.let { (first, second) -> pointsText(first) to pointsText(second) }
            TeamLine(
                team, colors[index],
                text = halves?.let { "${it.first} → ${it.second}" } ?: pointsText(team.totalPoints),
                spoken = halves?.let { stringResource(R.string.halves_of, team.name, it.first, it.second) } ?: ends[index],
            )
        }
        for (team in shown) team.differentOfficialPoints?.let {
            Text(text = stringResource(R.string.official_total, team.name, pointsText(it)), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun QualifyingPaceCard(season: SeasonTeams, shown: List<TeamSeason>, chosen: ChosenRace = ChosenRace()) {
    val colors = teamColors
    AnalysisCard(stringResource(R.string.qualifying_pace), stringResource(R.string.qualifying_pace_help)) {
        ChosenRaceText(chosen) { paceDifference(shown, it) }
        SeasonChart(
            rounds = season.rounds,
            lines = shown.mapIndexed { index, team -> ChartLine(team.qualifyingGaps, colors[index], team.name) }.reversed(),
            most = shown.flatMap { it.qualifyingGaps.values }.maxOrNull()?.coerceIn(1.0, MOST_GAP) ?: 1.0,
            mark = { "${pointsText(it)}%" },
            isZeroOnTop = true,
            description = "${stringResource(R.string.qualifying_pace)}. ${shown.joinToString { it.name }}",
            chosen = chosen.round,
            onChoose = chosen.onChoose,
            modifier = chartSize(),
        )
        shown.forEachIndexed { index, team ->
            val halves = team.gapByHalf?.let { (first, second) -> gapText(first) to gapText(second) } ?: return@forEachIndexed
            TeamLine(team, colors[index], "${halves.first} → ${halves.second}", stringResource(R.string.halves_of, team.name, halves.first, halves.second))
        }
    }
}

@Composable
internal fun MissingQualifyingCard(isLoading: Boolean, onRetry: () -> Unit) {
    AnalysisCard(stringResource(R.string.qualifying_pace)) {
        Text(text = stringResource(R.string.no_qualifying_times), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(
            onClick = onRetry,
            enabled = !isLoading,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            Text(text = stringResource(R.string.retry))
        }
    }
}

@Composable
internal fun DriversCard(shown: List<TeamSeason>) {
    val colors = teamColors
    AnalysisCard(stringResource(R.string.points_by_driver)) {
        shown.forEachIndexed { index, team ->
            TeamLine(team, colors[index], pointsText(team.totalPoints), stringResource(R.string.points_of, team.name, pointsText(team.totalPoints)))
            if (team.totalPoints == 0.0) {
                Text(text = stringResource(R.string.no_points), style = MaterialTheme.typography.bodyMedium)
            } else {
                SplitBar(team.drivers.mapIndexed { place, driver ->
                    val part = driver.points * 100 / team.totalPoints
                    val percent = if (part > 0 && part < 0.5) "<1" else "${part.roundToInt()}"
                    Part(driver.points, "${driver.name} $percent%", shade(colors[index], place))
                })
            }
        }
    }
}

@Composable
internal fun RaceDaysCard(shown: List<TeamSeason>) {
    val colors = teamColors
    AnalysisCard(stringResource(R.string.race_days), stringResource(R.string.race_days_help)) {
        shown.forEachIndexed { index, team ->
            TeamLine(team, colors[index])
            SplitBar(
                listOf(
                    Part(team.racesWithTwoInPoints.toDouble(), stringResource(R.string.two_in_points, team.racesWithTwoInPoints), colors[index]),
                    Part(team.racesWithOneInPoints.toDouble(), stringResource(R.string.one_in_points, team.racesWithOneInPoints), shade(colors[index], 1)),
                    Part(team.racesWithoutPoints.toDouble(), stringResource(R.string.none_in_points, team.racesWithoutPoints), otherColor.copy(alpha = 0.5f)),
                )
            )
            Text(text = stringResource(R.string.retirements, team.retirements, team.starts), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun HighlightsCard(shown: List<TeamSeason>) {
    val colors = teamColors
    AnalysisCard(stringResource(R.string.highlights), stringResource(R.string.highlights_help)) {
        Row(horizontalArrangement = Arrangement.spacedBy(MSpacing), verticalAlignment = Alignment.Bottom) {
            Spacer(Modifier.weight(1.4f))
            shown.forEachIndexed { index, team ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ColorKey(colors[index])
                    Text(text = team.name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                }
            }
        }
        HighlightRow(R.string.race_wins, shown) { it.wins }
        HighlightRow(R.string.podiums, shown) { it.podiums }
        HighlightRow(R.string.one_twos, shown) { it.oneTwos }
        HighlightRow(R.string.first_place_starts, shown) { it.firstPlaceStarts }
    }
}

@Composable
private fun HighlightRow(@StringRes title: Int, shown: List<TeamSeason>, value: (TeamSeason) -> Int) {
    val most = shown.maxOf(value)
    HorizontalDivider(thickness = XXSLineWidth, color = MaterialTheme.colorScheme.secondary)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Text(text = stringResource(title), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
        for (team in shown) Text(
            text = "${value(team)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (value(team) == most && shown.any { value(it) < most }) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun chartSize() = Modifier
    .fillMaxWidth()
    .height((200 * LocalDensity.current.fontScale).dp)

/** The name of the team with its color and, to the right, its numbers. */
@Composable
private fun TeamLine(team: TeamSeason, color: Color, text: String = "", spoken: String = team.name) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MSpacing),
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
    ) {
        ColorKey(color)
        Text(text = team.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text(text = text, style = MaterialTheme.typography.titleSmall)
    }
}

private fun shade(color: Color, place: Int) = color.copy(alpha = listOf(1f, 0.6f, 0.35f).getOrElse(place) { 0.2f })

private class Part(val size: Double, val text: String, val color: Color)

/** Its parts are named below, because the small ones have no place for a text. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SplitBar(parts: List<Part>) {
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

private fun previewTeam(name: String, points: List<Int>, gaps: List<Double>, drivers: List<Pair<String, Double>>, official: Double? = null) = TeamSeason(
    id = name.lowercase(),
    name = name,
    points = points.runningReduce(Int::plus).withIndex().associate { (index, total) -> index + 1 to total.toDouble() },
    officialPoints = official ?: points.sum().toDouble(),
    qualifyingGaps = gaps.withIndex().associate { (index, gap) -> index + 1 to gap },
    drivers = drivers.map { (driver, part) -> DriverPoints(driver, part * points.sum()) },
    pointsByHalf = points.take(3).sum().toDouble() to points.drop(3).sum().toDouble(),
    gapByHalf = gaps.take(3).sorted()[1] to gaps.drop(3).sorted()[1],
    racesWithTwoInPoints = 4, racesWithOneInPoints = 2, racesWithoutPoints = 0, retirements = 1, starts = 12,
    wins = drivers.size, podiums = 5, oneTwos = 1, firstPlaceStarts = 3,
)

val previewTeams = SeasonTeams(
    rounds = (1..6).toList(),
    teams = listOf(
        previewTeam("McLaren", listOf(28, 12, 27, 38, 30, 44), listOf(0.4, 0.5, 0.3, 0.0, 0.1, 0.0), listOf("Norris" to 0.56, "Piastri" to 0.44)),
        previewTeam("Red Bull", listOf(44, 43, 27, 18, 20, 15), listOf(0.0, 0.0, 0.0, 0.3, 0.6, 0.4), listOf("Verstappen" to 0.73, "Pérez" to 0.267, "Lawson" to 0.003), official = 152.0),
        previewTeam("Ferrari", listOf(22, 27, 44, 12, 25, 30), listOf(0.3, 0.4, 0.2, 0.3, 0.3, 0.2), listOf("Leclerc" to 0.55, "Sainz" to 0.45)),
        previewTeam("Sauber", listOf(0, 0, 0, 0, 0, 0), listOf(1.1, 1.2, 6.0, 1.1, 1.2, 1.3), listOf("Zhou" to 0.0, "Bottas" to 0.0)),
    ),
    hasQualifying = true,
)

@Composable
private fun CardPreview(content: @Composable () -> Unit) = MotorsportStatsTheme { Surface { content() } }

@Preview(widthDp = 400)
@Composable
fun ChampionshipCardPreview() = CardPreview { ChampionshipCard(previewTeams, previewTeams.teams.take(2), ChosenRace(4, "Japanese Grand Prix")) }

@Preview(widthDp = 400)
@Composable
fun QualifyingPaceCardPreview() = CardPreview { QualifyingPaceCard(previewTeams, previewTeams.teams.take(2)) }

@Preview(widthDp = 400)
@Composable
fun MissingQualifyingCardPreview() = CardPreview { MissingQualifyingCard(isLoading = false) {} }

@Preview(widthDp = 400)
@Composable
fun DriversCardPreview() = CardPreview { DriversCard(previewTeams.teams.drop(1).take(1) + previewTeams.teams.last()) }

@Preview(widthDp = 400)
@Composable
fun RaceDaysCardPreview() = CardPreview { RaceDaysCard(previewTeams.teams.take(2)) }

@Preview(widthDp = 400, fontScale = 1.5f)
@Composable
fun HighlightsCardPreview() = CardPreview { HighlightsCard(previewTeams.teams.take(2)) }
