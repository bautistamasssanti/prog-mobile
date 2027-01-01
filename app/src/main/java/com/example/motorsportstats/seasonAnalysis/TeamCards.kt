package com.example.motorsportstats.seasonAnalysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.season.DriverPoints
import com.example.motorsportstats.data.f1.season.SeasonTeams
import com.example.motorsportstats.data.f1.season.TeamSeason
import com.example.motorsportstats.raceAnalysis.AnalysisCard
import com.example.motorsportstats.raceAnalysis.ColorKey
import com.example.motorsportstats.raceAnalysis.otherColor
import com.example.motorsportstats.ui.theme.MSpacing
import kotlin.math.roundToInt

@Composable
internal fun DriversCard(shown: List<TeamSeason>) {
    val colors = comparedColors
    AnalysisCard(stringResource(R.string.points_by_driver)) {
        shown.forEachIndexed { index, team ->
            EntryLine(team, colors[index], pointsText(team.totalPoints), stringResource(R.string.points_of, team.name, pointsText(team.totalPoints)))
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
    val colors = comparedColors
    AnalysisCard(stringResource(R.string.race_days), stringResource(R.string.race_days_help)) {
        shown.forEachIndexed { index, team ->
            EntryLine(team, colors[index])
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
    val colors = comparedColors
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

@Preview(widthDp = 400)
@Composable
fun DriversCardPreview() = CardPreview { DriversCard(previewTeams.teams.drop(1).take(1) + previewTeams.teams.last()) }

@Preview(widthDp = 400)
@Composable
fun RaceDaysCardPreview() = CardPreview { RaceDaysCard(previewTeams.teams.take(2)) }

@Preview(widthDp = 400, fontScale = 1.5f)
@Composable
fun HighlightsCardPreview() = CardPreview { HighlightsCard(previewTeams.teams.take(2)) }
