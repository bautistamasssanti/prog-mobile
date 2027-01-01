package com.example.motorsportstats.seasonAnalysis

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.motorsportstats.R
import com.example.motorsportstats.data.f1.Constructor
import com.example.motorsportstats.data.f1.Driver
import com.example.motorsportstats.data.f1.qualifying.QualifyingResult
import com.example.motorsportstats.data.f1.race.Result
import com.example.motorsportstats.data.f1.season.DriverSeason
import com.example.motorsportstats.data.f1.standings.DriverStanding
import com.example.motorsportstats.functions.getDriverSeasons
import com.example.motorsportstats.functions.getDuel
import com.example.motorsportstats.raceAnalysis.AnalysisCard
import com.example.motorsportstats.raceAnalysis.ColorKey
import com.example.motorsportstats.raceAnalysis.otherColor
import com.example.motorsportstats.ui.theme.MSpacing
import java.util.Locale
import kotlin.math.abs

private const val MOST_TEAMMATES = 3

@Composable
internal fun DriverHighlightsCard(shown: List<DriverSeason>) {
    val colors = comparedColors
    AnalysisCard(stringResource(R.string.highlights), stringResource(R.string.highlights_help)) {
        Row(horizontalArrangement = Arrangement.spacedBy(MSpacing)) {
            Spacer(Modifier.weight(1.4f))
            shown.forEachIndexed { index, driver ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ColorKey(colors[index])
                    Text(text = driver.name, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    Text(text = driver.teams.joinToString(), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
        }
        HighlightRow(R.string.race_wins, shown) { it.wins }
        HighlightRow(R.string.podiums, shown) { it.podiums }
        HighlightRow(R.string.first_place_starts, shown) { it.firstPlaceStarts }
        HighlightRow(R.string.races_in_points, shown) { it.racesInPoints }
        HighlightRow(R.string.retired, shown, isLeastBest = true) { it.retirements }
    }
}

@Composable
internal fun HeadToHeadCard(first: DriverSeason, second: DriverSeason, hasQualifying: Boolean) {
    AnalysisCard(stringResource(R.string.head_to_head), stringResource(R.string.head_to_head_help)) {
        DuelRows(first, second, comparedColors, hasQualifying)
    }
}

/** Two teammates without any other one already have all of this in the head to head. */
internal fun isOnlyTheirDuel(first: DriverSeason, second: DriverSeason) =
    first.teammates.map { it.id } == listOf(second.id) && second.teammates.map { it.id } == listOf(first.id)

@Composable
internal fun TeammatesCard(all: List<DriverSeason>, shown: List<DriverSeason>, hasQualifying: Boolean) {
    val colors = comparedColors
    AnalysisCard(stringResource(R.string.against_teammate), stringResource(R.string.against_teammate_help)) {
        shown.forEachIndexed { index, driver ->
            for (teammate in driver.teammates.take(MOST_TEAMMATES)) {
                val other = all.first { it.id == teammate.id }
                Text(text = stringResource(R.string.duel_of, driver.name, other.name), style = MaterialTheme.typography.titleMedium)
                DuelRows(driver, other, listOf(colors[index], otherColor), hasQualifying, teammate.rounds)
            }
            if (driver.teammates.isEmpty()) Text(text = stringResource(R.string.no_teammate, driver.name), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun DuelRows(first: DriverSeason, second: DriverSeason, colors: List<Color>, hasQualifying: Boolean, rounds: Set<Int>? = null) {
    val duel = remember(first, second, rounds) { getDuel(first, second, rounds) }
    val names = listOf(first.name, second.name)
    DuelBar(R.string.duel_races, R.string.never_finished_both, names, duel.races, colors)
    if (!hasQualifying) return
    DuelBar(R.string.duel_qualifyings, R.string.never_qualified_both, names, duel.qualifyings, colors)
    val pace = duel.pace ?: return
    val difference = gapText(abs(pace))
    Text(
        text = if (difference == gapText(0.0)) stringResource(R.string.same_pace) else stringResource(R.string.usually_faster, names[if (pace > 0) 0 else 1], difference),
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun DuelBar(@StringRes title: Int, @StringRes never: Int, names: List<String>, won: Pair<Int, Int>, colors: List<Color>) {
    Column {
        Text(text = stringResource(title), style = MaterialTheme.typography.titleSmall)
        if (won.first + won.second == 0) Text(text = stringResource(never), style = MaterialTheme.typography.bodyMedium)
        else SplitBar(won.toList().mapIndexed { index, races -> Part(races.toDouble(), "${names[index]} $races", colors[index]) })
    }
}

private val previewTeamOf = mapOf(
    "Norris" to "McLaren", "Piastri" to "McLaren", "Verstappen" to "Red Bull", "Pérez" to "Red Bull", "Lawson" to "Red Bull", "Leclerc" to "Ferrari",
)

private fun previewDriver(name: String) = Driver(driverId = name.lowercase(), familyName = name)
private fun previewTeamFor(name: String) = previewTeamOf.getValue(name).let { Constructor(constructorId = it, name = it) }

/** In the order of the finish and of the grid, which is the one of the qualifying too. */
private fun previewRace(finished: List<String>, out: List<String>, grid: List<String>) = (finished + out).mapIndexed { index, name ->
    Result(
        number = name, position = "${index + 1}", positionText = if (name in out) "R" else "${index + 1}",
        points = if (name in out) "0" else "${listOf(25, 18, 15, 12, 10)[index]}",
        Driver = previewDriver(name), Constructor = previewTeamFor(name), grid = "${grid.indexOf(name) + 1}", laps = "", status = "", Time = null, FastestLap = null,
    )
}

private val previewGrids = listOf(
    listOf("Verstappen", "Norris", "Piastri", "Leclerc", "Pérez"), listOf("Norris", "Verstappen", "Leclerc", "Piastri", "Pérez"),
    listOf("Norris", "Verstappen", "Leclerc", "Piastri", "Pérez"), listOf("Verstappen", "Norris", "Piastri", "Leclerc", "Pérez"),
    listOf("Norris", "Verstappen", "Piastri", "Leclerc", "Lawson"), listOf("Norris", "Piastri", "Verstappen", "Leclerc", "Lawson"),
)

private val previewFinishes = listOf(
    listOf("Verstappen", "Norris", "Leclerc", "Piastri", "Pérez"), listOf("Verstappen", "Leclerc", "Norris", "Pérez", "Piastri"),
    listOf("Norris", "Verstappen", "Piastri", "Leclerc"), listOf("Norris", "Piastri", "Leclerc", "Verstappen"),
    listOf("Piastri", "Norris", "Verstappen", "Leclerc", "Lawson"), listOf("Norris", "Leclerc", "Verstappen", "Lawson"),
)

val previewDrivers = getDriverSeasons(
    results = previewFinishes.withIndex().associate { (index, finished) -> index + 1 to previewRace(finished, previewGrids[index] - finished.toSet(), previewGrids[index]) },
    sprints = emptyMap(),
    qualifying = previewGrids.withIndex().associate { (index, grid) ->
        index + 1 to grid.mapIndexed { place, name ->
            QualifyingResult(
                position = "${place + 1}", Driver = previewDriver(name), Constructor = previewTeamFor(name),
                Q1 = String.format(Locale.US, "1:%06.3f", 20 + place * 0.08),
            )
        }
    },
    standings = listOf("Norris" to "126", "Verstappen" to "105", "Leclerc" to "90", "Piastri" to "80", "Pérez" to "22", "Lawson" to "22")
        .mapIndexed { index, (name, points) -> DriverStanding("${index + 1}", "${index + 1}", points, "0", previewDriver(name), listOf(previewTeamFor(name))) },
)

@Preview(widthDp = 400)
@Composable
fun DriverHighlightsCardPreview() = CardPreview { DriverHighlightsCard(previewDrivers.drivers.take(2)) }

@Preview(widthDp = 400)
@Composable
fun HeadToHeadCardPreview() = CardPreview { HeadToHeadCard(previewDrivers.drivers[0], previewDrivers.drivers[1], hasQualifying = true) }

@Preview(widthDp = 400)
@Composable
fun TeammatesCardPreview() = CardPreview { TeammatesCard(previewDrivers.drivers, previewDrivers.drivers.subList(1, 3), hasQualifying = true) }
